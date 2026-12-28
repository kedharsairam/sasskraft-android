#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
# Copyright (c) 2026 Kedhar Sairam
"""Render the bundled sass clips offline with Kokoro-82M (kokoro-onnx).

Reads app/src/main/assets/sass_library.json, speaks every line in one female
Kokoro voice (`af_heart`), and writes app/src/main/assets/clips/<pack>/<line
id>.ogg (Ogg Opus, 24 kHz mono). One voice renders all 912 lines so the timbre
stays consistent; each line's Tone is directed at render time (pitch, rate and
a clause gap taken from domain/Tone.kt), so playback needs no pitch or rate
tuning. The phone never touches the network; clips are played straight from
assets.

Tone direction:
    DEADPAN  pitch 1.00  rate 1.00  gap 0.30 s
    CHEEKY   pitch 1.12  rate 1.06  gap 0.18 s
    WARM     pitch 0.94  rate 0.92  gap 0.26 s
    BLUNT    pitch 0.88  rate 1.08  gap 0.20 s

Kokoro's speed is set to rate / pitch so that after the pitch resample the
spoken tempo lands on `rate`. Silence is trimmed, a 4 ms fade is applied at
both ends, and every clip is peak-normalised to 0.95 so lines stay comparable
in loudness. Opus at compression_level 0.95 lands near 7 KiB (~21 kbps) per
line.

Rendering is CPU-bound, so `--jobs N` runs N worker processes (each loads the
model once; ~300 MB RAM each). 6 workers is comfortable on a 12-core laptop.

Requirements:
    pip install --target /tmp/opencode/kokoro-py kokoro-onnx
    pip install --target /tmp/opencode/clip-py soundfile scipy numpy
    curl -L -o kokoro-v1.0.fp16.onnx \\
        https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.1/kokoro-v1.0.fp16.onnx
    curl -L -o voices-v1.0.bin \\
        https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.1/voices-v1.0.bin

Usage:
    PYTHONPATH=/tmp/opencode/kokoro-py:/tmp/opencode/clip-py python3 tools/render_clips.py \\
        --model /tmp/opencode/kokoro/kokoro-v1.0.fp16.onnx \\
        --voices /tmp/opencode/kokoro/voices-v1.0.bin --jobs 6
"""
from __future__ import annotations

import argparse
import concurrent.futures
import fractions
import json
import pathlib
import re
import sys

import numpy as np
import soundfile as sf
from scipy.signal import resample_poly

# Same pitch and rate multipliers as domain/Tone.kt, plus the silence between
# sentences (a short beat for brisk tones, a longer one for deadpan/warm).
TONE = {
    "DEADPAN": (1.00, 1.00, 0.30),
    "CHEEKY": (1.12, 1.06, 0.18),
    "WARM": (0.94, 0.92, 0.26),
    "BLUNT": (0.88, 1.08, 0.20),
}

SAMPLE_RATE = 24000  # Opus accepts 8/12/16/24/48 kHz; Kokoro outputs 24 kHz
TARGET_PEAK = 0.95
FADE_SECONDS = 0.004
TRIM_FLOOR = 0.01
TRIM_PAD_SECONDS = 0.012
OPUS_COMPRESSION = 0.95  # libsndfile quality knob; lands near 7 KiB per line

_VOICE = None


def _init_worker(model_path: str, voices_path: str) -> None:
    """Load the Kokoro model once per worker process."""
    global _VOICE
    import onnxruntime
    from kokoro_onnx import Kokoro

    onnxruntime.set_default_logger_severity(3)
    _VOICE = Kokoro(model_path, voices_path)


def _trim(audio: np.ndarray) -> np.ndarray:
    idx = np.flatnonzero(np.abs(audio) > TRIM_FLOOR)
    if idx.size == 0:
        return audio
    start = max(0, idx[0] - int(TRIM_PAD_SECONDS * SAMPLE_RATE))
    end = min(len(audio), idx[-1] + int(TRIM_PAD_SECONDS * SAMPLE_RATE))
    return audio[start:end]


def _render_line(task: tuple[str, str, str, str, str]) -> tuple[str, str, float, int]:
    """Synthesize one line with its tone and write it to disk. Runs inside a worker."""
    line_id, tone, text, voice, target_str = task
    pitch, rate, gap = TONE.get(tone, TONE["DEADPAN"])
    # After resampling by `pitch` the speed becomes speed * pitch; pick the
    # Kokoro speed so the final tempo is `rate`.
    speed = rate / pitch
    sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+", text) if s.strip()]
    if not sentences:
        sentences = [text]
    parts: list[np.ndarray] = []
    for index, sentence in enumerate(sentences):
        samples, sample_rate = _VOICE.create(sentence, voice=voice, speed=speed, lang="en-us")
        if sample_rate != SAMPLE_RATE:
            raise RuntimeError(f"unexpected sample rate {sample_rate} for {line_id}")
        audio = np.asarray(samples, dtype=np.float32)
        if pitch != 1.0:
            # resample_poly(x, up, down) scales pitch by down / up, so to raise
            # pitch by p (Fraction(num, den)) resample up=den, down=num.
            frac = fractions.Fraction(pitch).limit_denominator(1000)
            audio = resample_poly(audio, frac.denominator, frac.numerator).astype(np.float32)
        parts.append(_trim(audio))
        if index != len(sentences) - 1:
            parts.append(np.zeros(int(gap * SAMPLE_RATE), dtype=np.float32))
    audio = np.concatenate(parts)
    fade = int(FADE_SECONDS * SAMPLE_RATE)
    if fade > 0 and len(audio) > 2 * fade:
        audio[:fade] *= np.linspace(0, 1, fade, dtype=np.float32)
        audio[-fade:] *= np.linspace(1, 0, fade, dtype=np.float32)
    peak = float(np.max(np.abs(audio)))
    if peak > 0:
        audio = audio * (TARGET_PEAK / peak)
    target = pathlib.Path(target_str)
    sf.write(
        str(target),
        audio,
        SAMPLE_RATE,
        format="OGG",
        subtype="OPUS",
        compression_level=OPUS_COMPRESSION,
    )
    return line_id, tone, len(audio) / SAMPLE_RATE, target.stat().st_size


def main() -> int:
    repo = pathlib.Path(__file__).resolve().parent.parent
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--pack", default="female", help="voice pack directory under assets/clips/")
    parser.add_argument("--model", required=True, help="path to kokoro .onnx model")
    parser.add_argument("--voices", required=True, help="path to voices .bin file")
    parser.add_argument("--voice", default="af_heart", help="Kokoro voice id (default af_heart)")
    parser.add_argument(
        "--jobs",
        type=int,
        default=1,
        help="parallel worker processes (default 1)",
    )
    parser.add_argument(
        "--out",
        default=None,
        help="output directory (default: app/src/main/assets/clips/<pack>)",
    )
    parser.add_argument("--library", default=str(repo / "app/src/main/assets/sass_library.json"))
    parser.add_argument("--force", action="store_true", help="re-render clips that already exist")
    args = parser.parse_args()

    library = json.loads(pathlib.Path(args.library).read_text())
    out_dir = pathlib.Path(args.out) if args.out else repo / "app/src/main/assets/clips" / args.pack
    out_dir.mkdir(parents=True, exist_ok=True)

    tasks: list[tuple[str, str, str, str, str]] = []
    skipped = 0
    skipped_bytes = 0
    for pool in library["pools"]:
        for line in pool["lines"]:
            target = out_dir / f"{line['id']}.ogg"
            if target.exists() and not args.force:
                skipped += 1
                skipped_bytes += target.stat().st_size
                continue
            text = (line.get("text") or "").strip()
            if not text:
                print(f"line {line['id']} has no text", file=sys.stderr)
                return 1
            tasks.append((line["id"], line["tone"], text, args.voice, str(target)))

    jobs = max(1, args.jobs)
    rendered = 0
    rendered_bytes = 0
    if jobs == 1:
        _init_worker(args.model, args.voices)
        for task in tasks:
            line_id, tone, seconds, size = _render_line(task)
            rendered += 1
            rendered_bytes += size
            print(f"{line_id}  {tone:<7}  {seconds:.2f}s  {size} B")
    elif tasks:
        with concurrent.futures.ProcessPoolExecutor(
            max_workers=jobs,
            initializer=_init_worker,
            initargs=(args.model, args.voices),
        ) as pool:
            done = 0
            for line_id, tone, seconds, size in pool.map(_render_line, tasks, chunksize=4):
                rendered += 1
                rendered_bytes += size
                done += 1
                print(
                    f"[{done}/{len(tasks)}] {line_id}  {tone:<7}  {seconds:.2f}s  {size} B",
                    flush=True,
                )

    total_bytes = rendered_bytes + skipped_bytes
    print(
        f"\npack {args.pack}: rendered {rendered}, skipped {skipped}, "
        f"total {total_bytes / 1024:.0f} KiB in {out_dir}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
