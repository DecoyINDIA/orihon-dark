#!/usr/bin/env python3
"""Reject stale, reference-only, or incomplete clock proof before production packaging."""
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
VARIANT = "dark"
REPORT = ROOT / "build/reports/clock/production-clock.json"
CONTENT = ROOT / "content/production"


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def verify():
    if not REPORT.is_file():
        raise ValueError("Missing production clock proof. Run testDebugUnitTest with -Porihon.validateProductionArt=true.")
    report = json.loads(REPORT.read_text())
    required_assets = {"meta.json", f"subject_{VARIANT}.webp"}
    plate_assets = {f"backdrop_{VARIANT}.webp"}
    folders = sorted({p.parent.relative_to(CONTENT).as_posix()
                      for p in CONTENT.rglob("*") if p.name in required_assets | plate_assets})
    if not folders or report.get("fold_paths") != folders:
        raise ValueError("Clock proof does not cover every shipped Edition and Prelude fold.")
    expected = {"scope": "production", "passed": True, "minutes_per_fold": 1440,
                "variants": [VARIANT], "width": 1080, "height": 2400,
                "frames": len(folders) * 1440, "hour_format": "24", "layout": "inline",
                "findings": {}, "sdk": 35, "graphics": "Robolectric native Android/Skia"}
    for key, value in expected.items():
        if report.get(key) != value:
            raise ValueError(f"Invalid clock proof field: {key}")
    assets = {f"{folder}/{name}" for folder in folders for name in required_assets}
    for folder in folders:
        meta = json.loads((CONTENT / folder / "meta.json").read_text(encoding="utf-8"))
        if "backdrop" in meta or any((CONTENT / folder / name).exists() for name in plate_assets):
            assets.update(f"{folder}/{name}" for name in plate_assets)
    sources = {"app/src/main/java/com/orihon/app/data/OrihonRepository.kt",
               "app/src/main/java/com/orihon/app/platform/WallpaperRenderer.kt",
               "app/src/main/java/com/orihon/app/platform/SubjectArt.kt",
               "app/src/main/java/com/orihon/app/platform/WallpaperScene.kt",
               "app/src/main/res/drawable-nodpi/paper_grain.png",
               "core/src/main/kotlin/com/orihon/core/Clock.kt",
               "app/src/test/java/com/orihon/app/platform/WallpaperRendererTest.kt"}
    sources |= {p.relative_to(ROOT).as_posix() for p in (ROOT / "app/src/main/res/font").iterdir() if p.is_file()}
    for key, paths, base in (("asset_sha256", assets, CONTENT), ("source_sha256", sources, ROOT)):
        recorded = report.get(key, {})
        if not isinstance(recorded, dict) or set(recorded) != paths:
            raise ValueError(f"Incomplete proof hashes: {key}")
        for path in paths:
            if not (base / path).is_file() or digest(base / path) != recorded[path]:
                raise ValueError(f"Stale clock proof: {path}")
    print(f"Clock proof verified: {len(folders)} production folds, {len(folders) * 1440} native frames.")


if __name__ == "__main__":
    try:
        verify()
    except (ValueError, OSError, json.JSONDecodeError) as error:
        raise SystemExit(f"RELEASE BLOCKED: {error}")
