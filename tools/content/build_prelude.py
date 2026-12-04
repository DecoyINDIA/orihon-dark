#!/usr/bin/env python3
"""Prepare the explicit, unapproved 31-day global December 2027 Prelude map."""
import argparse
import hashlib
from pathlib import Path
import json
import shutil

from build_content import write_json

from paper_variant import DEFAULT_VARIANT

ROOT = Path(__file__).resolve().parents[2]


def manifest(rows):
    december = sorted((r for r in rows if r["north_month_day"].startswith("12-")),
                      key=lambda r: r["north_month_day"])
    if len(december) != 31:
        raise ValueError("Canonical northern December must have 31 distinct dates")
    fields = ("fold_no", "fold_id", "name", "family", "field_note", "field_note_source")
    return {
        "schema_version": 1,
        "id": "prelude-2027",
        "year": 2027,
        "catalogue_edition": 2028,
        "hemisphere_policy": "shared",
        "release_approved": False,
        "notice": "Unapproved schedule only. No Prelude artwork is supplied or approved. "
                  "Both hemispheres share these 31 gift pages; seasonal mapping starts on 1 January 2028.",
        "folds": [dict(date="2027-" + row["north_month_day"],
                       **{field: row.get(field, "") for field in fields}) for row in december],
    }


def digest(path):
    with path.open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def unapproved(meta):
    return (meta.get("art_status") == "candidate" and meta.get("release_approved") is False
            and not meta.get("approval") and not meta.get("provenance", {}).get("rights_status"))


def export_candidates(source, data):
    output = ROOT / "build/prelude-candidates/prelude-2027"
    target = output / "manifest.json"
    if target.is_file() and json.loads(target.read_text(encoding="utf-8")).get("release_approved"):
        raise ValueError("Refusing to replace an approved Prelude manifest")
    data["notice"] = "Unapproved Prelude candidate artwork, derived from Edition 2028 study cutouts."
    records = data["candidate_folds"] = {}
    missing = data["missing_candidates"] = []
    for entry in data["folds"]:
        number = f'{entry["fold_no"]:03}'
        origin = source / number
        metadata = origin / "meta.json"
        if not metadata.is_file():
            missing.append(number)
            continue
        meta = json.loads(metadata.read_text(encoding="utf-8"))
        if not unapproved(meta) or meta.get("id") != entry["fold_no"] or meta.get("edition") != 2028:
            raise ValueError(f"{origin}: expected the matching unapproved Edition 2028 candidate")
        destination = output / number
        existing = destination / "meta.json"
        if existing.is_file() and not unapproved(json.loads(existing.read_text(encoding="utf-8"))):
            raise ValueError(f"{destination}: refusing to replace reviewed content")
        assets = {}
        for prefix, key in (("subject", "variants"), ("backdrop", "backdrop")):
            for variant in (DEFAULT_VARIANT,):
                name = f"{prefix}_{variant}.webp"
                record = meta[key][variant]
                if digest(origin / name) != record["sha256"]:
                    raise ValueError(f"{origin / name}: candidate checksum mismatch")
                assets[name] = {"sha256": record["sha256"], "bytes": (origin / name).stat().st_size}
        destination.mkdir(parents=True, exist_ok=True)
        for name in assets:
            shutil.copyfile(origin / name, destination / name)
        parent_hash = digest(metadata)
        meta["edition"] = 2027
        meta["provenance"]["derived_from"] = {"edition": 2028, "id": meta["id"], "metadata_sha256": parent_hash}
        meta.pop("build_signature", None)
        write_json(existing, meta)
        records[number] = {"edition_metadata_sha256": parent_hash, "metadata_sha256": digest(existing), "assets": assets}
    write_json(target, data)
    print(f"Prepared {len(records)}/31 unapproved Prelude candidates in {output}.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cutout-candidates", type=Path, help="Export available cutouts to the ignored Prelude candidate tree")
    args = parser.parse_args()
    rows = json.loads((ROOT / "content/catalogue.json").read_text(encoding="utf-8"))
    data = manifest(rows)
    if args.cutout_candidates is not None:
        export_candidates(args.cutout_candidates, data)
        return
    target = ROOT / "content/production/prelude-2027/manifest.json"
    if target.exists() and json.loads(target.read_text()).get("release_approved"):
        raise SystemExit("Refusing to overwrite an approved Prelude manifest; review changes explicitly.")
    write_json(target, data)
    print(f"Prepared {len(data['folds'])} unapproved global Prelude dates; no artwork generated.")


if __name__ == "__main__":
    main()
