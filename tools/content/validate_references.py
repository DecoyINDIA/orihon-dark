#!/usr/bin/env python3
"""Check explicit user-facing copy identities against the authoritative catalogue.

This checks the curated identity ledger and rejects unregistered literal No. NNN
claims in runtime string resources and listing copy. It is not an artwork,
editorial, translation, or publication approval and does not infer species facts.
"""
from __future__ import annotations

import argparse
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
LEDGER = Path("content/identity_references.json")


def normalize(text: str) -> str:
    return " ".join(text.split())


def validate_references(root: Path = ROOT) -> list[str]:
    root = Path(root)
    data = json.loads((root / LEDGER).read_text())
    rows = json.loads((root / data["canonical_catalogue"]).read_text())
    by_number = {row["fold_no"]: row for row in rows}
    references = {entry["id"]: entry for entry in data["references"]}
    errors = []
    if len(references) != len(data["references"]):
        errors.append("Identity ledger has duplicate reference IDs")

    for record in data["references"] + data.get("counts", []):
        label = record["id"]
        path = root / record["file"]
        if not path.is_file():
            errors.append(f"{label}: missing copy file {record['file']}")
            continue
        if record["kind"] == "android_string":
            node = ET.parse(path).getroot().find(f"string[@name='{record['resource']}']")
            actual = "" if node is None else "".join(node.itertext())
            # The declared identity labels contain no Android-format arguments.
            actual = actual.replace("\\'", "'").replace('\\"', '"')
            if actual != record["text"]:
                errors.append(f"{label}: resource text differs from its declared identity")
        elif record["kind"] == "copy_fragment":
            if normalize(record["text"]) not in normalize(path.read_text()):
                errors.append(f"{label}: declared listing fragment is missing or changed")
        else:
            errors.append(f"{label}: unsupported copy record kind")
        if "count" in record:
            if record["count"] != len(by_number):
                errors.append(f"{label}: catalogue count disagrees with the authoritative catalogue")
            continue
        canonical = by_number.get(record["fold_no"])
        if canonical is None:
            errors.append(f"{label}: unknown fold number {record['fold_no']}")
            continue
        for key in ("name", "north_date", "south_date"):
            if key in record and canonical[key] != record[key]:
                errors.append(f"{label}: {key} disagrees with the authoritative catalogue")

    picker = data.get("reference_picker")
    if picker:
        source = (root / picker["file"]).read_text()
        expected = [references[label] for label in picker["labels"]]
        expected_numbers = [item["fold_no"] for item in expected]
        expected_keys = [item["resource"] for item in expected]
        binding = re.search(r"ChoiceRow\(\s*listOf\(((?:\s*uiResources\.getString\(R\.string\.\w+\)\s*,?)+)\),\s*listOf\(([\d,\s]+)\)\.indexOf", source)
        action = re.search(r"repository\.reference\(listOf\(([\d,\s]+)\)\[it\]\)", source)
        if binding is None or action is None:
            errors.append("Reference picker binding changed; review and update its identity check")
        else:
            parse_numbers = lambda value: [int(item.strip()) for item in value.split(",")]
            keys = re.findall(r"R\.string\.(\w+)", binding.group(1))
            if keys != expected_keys or parse_numbers(binding.group(2)) != expected_numbers or parse_numbers(action.group(1)) != expected_numbers:
                errors.append("Reference picker resource order or selected fold numbers disagree with the ledger")

    scanned = set()
    for pattern in data["literal_number_scan"]:
        for path in root.glob(pattern):
            if path in scanned:
                continue
            scanned.add(path)
            relative = path.relative_to(root).as_posix()
            for match in re.finditer(r"\bNo\.\s*(\d{3})\b", path.read_text()):
                number = int(match.group(1))
                if number not in by_number:
                    errors.append(f"{relative}: unknown literal No. {number:03}")
                elif not any(record["file"] == relative and record["fold_no"] == number and
                             re.search(rf"\bNo\.\s*{number:03}\b", record["text"])
                             for record in data["references"]):
                    errors.append(f"{relative}: literal No. {number:03} needs an explicit identity reference")
    return errors


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    args = parser.parse_args()
    try:
        errors = validate_references(args.root)
    except (OSError, ValueError, KeyError, ET.ParseError) as error:
        errors = [f"Invalid identity-reference input: {error}"]
    print(json.dumps({"identity_references_valid": not errors, "errors": errors}, indent=2))
    raise SystemExit(bool(errors))


if __name__ == "__main__":
    main()
