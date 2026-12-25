"""Measure the camera quality hints (too dark, blurry) on the real corpus photos and on darkened and blurred copies.

    python tools/fetch_mendeley.py --out /data/lipi-real --count 120
    python tools/quality_thresholds.py /data/lipi-real

Prints, for the area around the labelled page (cut out and averaged to a 160 x 160 grid, as the app does):
the mean brightness and the variance of the Laplacian, for the photos as they are, with a Gaussian blur of 1.5 and 3
pixels, and darkened to half and a third. The last tables show what share of each set a threshold would flag.
The numbers in android/.../scan/FrameQuality.kt (QualityThresholds) were chosen from this output.
"""
import json
import sys

import numpy as np
from PIL import Image, ImageFilter

GRID = 160


def load(root):
    rows = []
    for name in ("val.jsonl", "test.jsonl"):
        with open(f"{root}/{name}") as f:
            rows += [json.loads(line) for line in f]
    return rows


def region(img, quad, pad=0.04):
    w, h = img.size
    xs = [p[0] for p in quad]
    ys = [p[1] for p in quad]
    box = (max(0, min(xs) - pad * w), max(0, min(ys) - pad * h), min(w, max(xs) + pad * w), min(h, max(ys) + pad * h))
    return img.crop(tuple(int(v) for v in box)).convert("L").resize((GRID, GRID), Image.BOX)


def measures(gray):
    a = np.asarray(gray, dtype=np.float32)
    lap = a[1:-1, 1:-1] * 4 - a[:-2, 1:-1] - a[2:, 1:-1] - a[1:-1, :-2] - a[1:-1, 2:]
    return float(a.mean()), float(lap.var())


def main():
    root = sys.argv[1]
    sets = {"real": [], "blur1.5": [], "blur3": [], "dark50%": [], "dark30%": []}
    for r in load(root):
        img = Image.open(f"{root}/{r['image']}").convert("RGB")
        q = r["quad"]
        sets["real"].append(measures(region(img, q)))
        for name, sigma in (("blur1.5", 1.5), ("blur3", 3.0)):
            sets[name].append(measures(region(img.filter(ImageFilter.GaussianBlur(sigma)), q)))
        for name, k in (("dark50%", 0.5), ("dark30%", 0.3)):
            sets[name].append(measures(region(Image.eval(img, lambda v, k=k: int(v * k)), q)))
    print("percentiles", "set  p1  p5  p10  median  p90")
    for idx, label in ((0, "mean brightness"), (1, "Laplacian variance")):
        print(label)
        for k, v in sets.items():
            a = np.array([m[idx] for m in v])
            print(f"  {k:8s} n={len(a)} " + "  ".join(f"{np.percentile(a, p):8.1f}" for p in (1, 5, 10, 50, 90)))
    print("\nshare flagged as too dark (brightness < threshold)")
    for t in (50, 60, 70, 80):
        print(f"  <{t}: " + "  ".join(f"{k} {100 * np.mean([m[0] < t for m in v]):5.1f}%" for k, v in sets.items() if k in ("real", "dark50%", "dark30%")))
    print("\nshare flagged as blurry (Laplacian variance < threshold), among images with brightness >= 70")
    for t in (60, 80, 100, 130, 160):
        parts = []
        for k, v in sets.items():
            if k in ("real", "blur1.5", "blur3"):
                kept = [m for m in v if m[0] >= 70]
                parts.append(f"{k} {100 * np.mean([m[1] < t for m in kept]):5.1f}%")
        print(f"  <{t}: " + "  ".join(parts))


if __name__ == "__main__":
    main()
