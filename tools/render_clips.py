#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
# Copyright (c) 2026 Kedhar Sairam
"""Render the bundled sass clips offline with piper-tts.

Reads app/src/main/assets/sass_library.json, speaks every line with a local
piper voice, and writes app/src/main/assets/clips/<pack>/<line id>.ogg (Ogg
Opus, 48 kHz mono). Each line's Tone is baked in as a length_scale offset
(rate), so playback needs no pitch or rate tuning. The phone never touches
the network; clips are played straight from assets.

English packs read `text`; Telugu packs (`--lang te`) read `text_te`. Opus
only accepts 8/12/16/24/48 kHz, so the voice's native 22.05 kHz output is
resampled to 48 kHz before encoding. At compression_level 0.95 the clips land
near 20 kbps, roughly a third of the old Vorbis size per line.

Rendering is CPU-bound, so `--jobs N` runs N worker processes (each loads the
model once). Keep it at 4 or below on a 4 GB machine.

Requirements:
    pip install --target /tmp/opencode/clip-py piper-tts soundfile scipy
    a piper voice model, e.g. en_US-amy-medium.onnx (+ .onnx.json) from
    huggingface.co/rhasspy/piper-voices

Usage:
    PYTHONPATH=/tmp/opencode/clip-py python3 tools/render_clips.py \
        --pack amy --model /tmp/opencode/piper-voices/en_US-amy-medium.onnx \
        --jobs 4
    PYTHONPATH=/tmp/opencode/clip-py python3 tools/render_clips.py \
        --pack te_maya --lang te \
        --model /tmp/opencode/piper-voices/te_IN-maya-medium.onnx --jobs 4
"""
from __future__ import annotations

import argparse
import concurrent.futures
import json
import pathlib
import sys

import numpy as np
import soundfile as sf
from scipy.signal import resample_poly

# Same table as domain/Tone.kt: rate multiplies speech rate, so piper's
# length_scale (duration multiplier) is 1 / rate.
TONE_RATE = {
    "DEADPAN": 1.00,
    "CHEEKY": 1.06,
    "WARM": 0.92,
    "BLUNT": 1.08,
}

# Kept fixed so re-renders are reproducible and takes stay comparable.
NOISE_SCALE = 0.5
NOISE_W_SCALE = 0.7
SENTENCE_SILENCE = 0.25
OPUS_RATE = 48000  # Opus only accepts 8/12/16/24/48 kHz
OPUS_COMPRESSION = 0.95  # libsndfile quality knob; lands near 20 kbps mono

_VOICE = None
_NATIVE_RATE = OPUS_RATE


def _init_worker(model_path: str) -> None:
    """Load the piper model once per worker process."""
    global _VOICE, _NATIVE_RATE
    from piper_tts import PiperVoice

    _VOICE = PiperVoice.load(model_path)
    _NATIVE_RATE = _VOICE.config.sample_rate


def _render_line(task: tuple[str, str, str, str]) -> tuple[str, str, float, int]:
    """Synthesize one line and write it to disk. Runs inside a worker."""
    from piper_tts import SynthesisConfig

    line_id, tone, text, target_str = task
    rate = TONE_RATE.get(tone, 1.0)
    config = SynthesisConfig(
        length_scale=1.0 / rate,
        noise_scale=NOISE_SCALE,
        noise_w_scale=NOISE_W_SCALE,
        sentence_silence=SENTENCE_SILENCE,
    )
    chunks = list(_VOICE.synthesize(text, config))
    if not chunks:
        raise RuntimeError(f"no audio for {line_id}")
    audio = np.concatenate([c.audio_float_array for c in chunks])
    if _NATIVE_RATE != OPUS_RATE:
        audio = resample_poly(audio, OPUS_RATE, _NATIVE_RATE)
    target = pathlib.Path(target_str)
    sf.write(
        str(target),
        audio,
        OPUS_RATE,
        format="OGG",
        subtype="OPUS",
        compression_level=OPUS_COMPRESSION,
    )
    return line_id, tone, len(audio) / OPUS_RATE, target.stat().st_size


def main() -> int:
    repo = pathlib.Path(__file__).resolve().parent.parent
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--pack", default="amy", help="voice pack directory under assets/clips/")
    parser.add_argument("--model", required=True, help="path to piper .onnx voice model")
    parser.add_argument(
        "--lang",
        choices=("en", "te"),
        default="en",
        help="which text to speak: en uses `text`, te uses `text_te`",
    )
    parser.add_argument(
        "--jobs",
        type=int,
        default=1,
        help="parallel worker processes (default 1; keep <= 4 on 4 GB RAM)",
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

    text_field = "text" if args.lang == "en" else "text_te"
    tasks: list[tuple[str, str, str, str]] = []
    skipped = 0
    skipped_bytes = 0
    for pool in library["pools"]:
        for line in pool["lines"]:
            target = out_dir / f"{line['id']}.ogg"
            if target.exists() and not args.force:
                skipped += 1
                skipped_bytes += target.stat().st_size
                continue
            text = (line.get(text_field) or "").strip()
            if not text:
                print(f"line {line['id']} has no {text_field}", file=sys.stderr)
                return 1
            tasks.append((line["id"], line["tone"], text, str(target)))

    jobs = max(1, args.jobs)
    rendered = 0
    rendered_bytes = 0
    if jobs == 1:
        _init_worker(args.model)
        for task in tasks:
            line_id, tone, seconds, size = _render_line(task)
            rendered += 1
            rendered_bytes += size
            print(f"{line_id}  {tone:<7}  {seconds:.2f}s  {size} B")
    elif tasks:
        with concurrent.futures.ProcessPoolExecutor(
            max_workers=jobs,
            initializer=_init_worker,
            initargs=(args.model,),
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
