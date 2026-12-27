#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
# Copyright (c) 2026 Kedhar Sairam
"""Render the bundled sass clips offline with piper-tts.

Reads app/src/main/assets/sass_library.json, speaks every line with a local
piper voice, and writes app/src/main/assets/clips/<pack>/<line id>.ogg (Ogg
Opus, 48 kHz mono). Each line's Tone is baked in as a length_scale offset
(rate), so playback needs no pitch or rate tuning. The phone never touches
the network; clips are played straight from assets.

Opus only accepts 8/12/16/24/48 kHz, so the voice's native 22.05 kHz output
is resampled to 48 kHz before encoding. At compression_level 0.95 the clips
land near 20 kbps, roughly a third of the old Vorbis size per line.

Requirements:
    pip install --target /tmp/opencode/clip-py piper-tts soundfile scipy
    a piper voice model, e.g. en_US-amy-medium.onnx (+ .onnx.json) from
    huggingface.co/rhasspy/piper-voices

Usage:
    PYTHONPATH=/tmp/opencode/clip-py python3 tools/render_clips.py \
        --pack amy --model /tmp/opencode/piper-voices/en_US-amy-medium.onnx
    PYTHONPATH=/tmp/opencode/clip-py python3 tools/render_clips.py \
        --pack ryan --model /tmp/opencode/piper-voices/en_US-ryan-medium.onnx
"""
from __future__ import annotations

import argparse
import json
import pathlib
import sys

import numpy as np
import soundfile as sf
from piper_tts import PiperVoice, SynthesisConfig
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


def main() -> int:
    repo = pathlib.Path(__file__).resolve().parent.parent
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--pack", default="amy", help="voice pack directory under assets/clips/")
    parser.add_argument("--model", required=True, help="path to piper .onnx voice model")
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
    voice = PiperVoice.load(args.model)
    native_rate = voice.config.sample_rate

    rendered = 0
    skipped = 0
    total_bytes = 0
    for pool in library["pools"]:
        for line in pool["lines"]:
            target = out_dir / f"{line['id']}.ogg"
            if target.exists() and not args.force:
                skipped += 1
                total_bytes += target.stat().st_size
                continue
            rate = TONE_RATE.get(line["tone"], 1.0)
            config = SynthesisConfig(
                length_scale=1.0 / rate,
                noise_scale=NOISE_SCALE,
                noise_w_scale=NOISE_W_SCALE,
                sentence_silence=SENTENCE_SILENCE,
            )
            chunks = list(voice.synthesize(line["text"], config))
            if not chunks:
                print(f"no audio for {line['id']}", file=sys.stderr)
                return 1
            audio = np.concatenate([c.audio_float_array for c in chunks])
            if native_rate != OPUS_RATE:
                audio = resample_poly(audio, OPUS_RATE, native_rate)
            sf.write(
                str(target),
                audio,
                OPUS_RATE,
                format="OGG",
                subtype="OPUS",
                compression_level=OPUS_COMPRESSION,
            )
            rendered += 1
            total_bytes += target.stat().st_size
            print(
                f"{line['id']}  {line['tone']:<7}  {len(audio) / OPUS_RATE:.2f}s  "
                f"{target.stat().st_size} B"
            )

    print(
        f"\npack {args.pack}: rendered {rendered}, skipped {skipped}, "
        f"total {total_bytes / 1024:.0f} KiB in {out_dir}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
