#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
# Copyright (c) 2026 Kedhar Sairam
"""Rebuild the 48-step loudness envelopes for every bundled voice pack.

Reads app/src/main/assets/clips/<pack>/<line id>.ogg, splits each clip into
48 equal segments, and writes app/src/main/assets/envelopes/<pack>.txt with
one row per line: `<line id>,<base64 of 48 bytes>`. Each byte is the segment's
RMS level relative to the loudest segment of the same clip, square-rooted and
scaled to 0..255 (so quiet speech stays visible on the Now tab's voice bars),
exactly what `ClipEnvelopes` expects.

Rows are emitted in library order, sorted by pool id and then line order as
they appear in sass_library.json. Re-run this after re-rendering clips or
editing the library.

Requirements:
    pip install --target /tmp/opencode/clip-py soundfile numpy

Usage:
    PYTHONPATH=/tmp/opencode/clip-py python3 tools/make_envelopes.py
"""
from __future__ import annotations

import base64
import json
import pathlib

import numpy as np
import soundfile as sf

STEPS = 48


def envelope(path: pathlib.Path) -> bytes:
    """Return 48 loudness bytes for one clip."""
    audio, _ = sf.read(str(path), dtype="float32")
    if audio.ndim > 1:
        audio = audio[:, 0]
    segments = np.array_split(audio, STEPS)
    rms = np.array([np.sqrt(np.mean(s.astype(np.float64) ** 2)) for s in segments])
    peak = rms.max()
    if peak <= 0:
        return bytes(STEPS)
    return np.clip(np.sqrt(rms / peak) * 255, 0, 255).astype(np.uint8).tobytes()


def main() -> int:
    repo = pathlib.Path(__file__).resolve().parent.parent
    library = json.loads((repo / "app/src/main/assets/sass_library.json").read_text())
    clips_root = repo / "app/src/main/assets/clips"
    envelopes_root = repo / "app/src/main/assets/envelopes"
    envelopes_root.mkdir(parents=True, exist_ok=True)

    ordered = sorted(library["pools"], key=lambda p: p["id"])
    packs = sorted(p.name for p in clips_root.iterdir() if p.is_dir())
    for pack in packs:
        clips = clips_root / pack
        rows = []
        for pool in ordered:
            for line in pool["lines"]:
                line_id = line["id"]
                clip = clips / f"{line_id}.ogg"
                if not clip.is_file():
                    raise SystemExit(f"{pack}: missing clip for {line_id}")
                encoded = base64.b64encode(envelope(clip)).decode()
                rows.append(f"{line_id},{encoded}")
        (envelopes_root / f"{pack}.txt").write_text("\n".join(rows) + "\n")
        print(f"{pack}: {len(rows)} rows")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
