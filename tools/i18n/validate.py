#!/usr/bin/env python3
"""Validate complete text ledgers; --release also requires real approvals and packaged locales."""
import argparse
from datetime import date
import hashlib
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET
from extract_ui import translation_items, read_resources

ROOT = Path(__file__).resolve().parents[2]
LOCALE_DIRS = {"hi":"values-hi", "es":"values-es", "pt-BR":"values-b+pt+BR",
              "de":"values-de", "fr":"values-fr", "ja":"values-ja", "id":"values-b+id"}
LOCALES = tuple(LOCALE_DIRS)
ANDROID = "{http://schemas.android.com/apk/res/android}"
TOKENS = re.compile(r"%\d+\$[dsf]")


def reviewed(row):
    if not isinstance(row.get("reviewed_on"), str) or not re.fullmatch(r"\d{4}-\d{2}-\d{2}", row["reviewed_on"]):
        return False
    try:
        review_date = date.fromisoformat(row.get("reviewed_on") or "")
    except (ValueError, TypeError):
        return False
    return (row.get("status") == "reviewed" and bool((row.get("native_reviewer") or "").strip())
            and review_date <= date.today())


def catalogue_sources(root):
    canonical = {(2028, r["fold_no"]): r for r in json.loads((root / "content/catalogue.json").read_text())}
    prelude = json.loads((root / "content/production/prelude-2027/manifest.json").read_text())
    canonical.update({(2027, r["fold_no"]): r for r in prelude["folds"]})
    required = set()
    for meta in (root / "content/production/folds").glob("*/*/meta.json"):
        required.add((int(meta.parent.parent.name), int(meta.parent.name)))
    for meta in (root / "content/production/prelude-2027").glob("*/meta.json"):
        required.add((2027, int(meta.parent.name)))
    return canonical, required


def flatten(resources):
    return translation_items({"entries": [], "external_resources": resources})


def packaged_resource_errors(locale, expected, root):
    errors = []
    resources = read_resources(root / "app/src/main/res" / LOCALE_DIRS[locale])
    items = flatten(resources)
    rows = {r["key"]: r["source"] for r in items}
    if len(rows) != len(items):
        errors.append(f"{locale}: duplicate packaged translation key")
    if set(rows) != set(expected):
        errors.append(f"{locale}: packaged resources do not match the reviewed text ledger")
    for key in set(rows) & set(expected):
        if rows[key] != expected[key].get("translation"):
            errors.append(f"{locale}/{key}: packaged text differs from its reviewed translation")
    return errors


def catalogue_errors(locale, root):
    path = root / f"content/production/catalogue_locales/{locale}.json"
    if not path.exists():
        return [f"{locale}: reviewed catalogue asset is not packaged"]
    try:
        data = json.loads(path.read_text())
        if type(data.get("schema_version")) is not int or data["schema_version"] != 1 or data.get("locale") != locale or not isinstance(data.get("entries"), list):
            return [f"{locale}: catalogue asset header is invalid"]
        canonical, required = catalogue_sources(root)
        errors, seen = [], set()
        for row in data["entries"]:
            if not isinstance(row, dict) or type(row.get("edition")) is not int or type(row.get("fold_no")) is not int:
                errors.append(f"{locale}: catalogue identities must use JSON integers")
                continue
            if any(not isinstance(row.get(key), str) for key in ("fold_id", "family", "source_name", "source_field_note",
                    "field_note_source", "name", "field_note", "status", "native_reviewer", "reviewed_on")):
                errors.append(f"{locale}: reviewed catalogue text and review fields must be JSON strings")
                continue
            identity = (row.get("edition"), row.get("fold_no"))
            base = canonical.get(identity)
            if identity in seen:
                errors.append(f"{locale}/{identity}: duplicate catalogue translation")
            seen.add(identity)
            if not base:
                errors.append(f"{locale}/{identity}: unknown catalogue identity")
                continue
            matches = (
                row.get("fold_id") == base["fold_id"] and row.get("family") == base["family"]
                and row.get("source_name") == base["name"]
                and row.get("source_field_note") == base.get("field_note")
                and row.get("field_note_source") == base.get("field_note_source")
            )
            note, name = row.get("field_note"), row.get("name")
            if not matches or not (base.get("field_note") or "").strip() or not (base.get("field_note_source") or "").startswith("https://"):
                errors.append(f"{locale}/{identity}: catalogue source is stale, missing or mismatched")
            if not reviewed(row) or not name.strip() or not note.strip() or len(note) >= 120:
                errors.append(f"{locale}/{identity}: catalogue translation needs valid native review and short text")
        if not required:
            errors.append(f"{locale}: no approved production content is available for locale coverage")
        if not required.issubset(seen):
            errors.append(f"{locale}: translated catalogue does not cover every packaged Edition/Prelude fold")
        return errors
    except (ValueError, KeyError, TypeError, OSError) as exc:
        return [f"{locale}: malformed catalogue asset ({type(exc).__name__})"]


def validate(release=False, root=ROOT):
    errors = []
    proposal = json.loads((root / "tools/i18n/ui_resource_proposal.json").read_text())
    items = translation_items(proposal)
    expected = {r["key"]:r for r in items}
    if len(items) != len(expected):
        errors.append("Duplicate translatable base resource key")
    base = read_resources(root / "app/src/main/res/values")
    base_names = [r["name"] for r in base]
    if len(base_names) != len(set(base_names)):
        errors.append("Duplicate base resource key")
    actual = {r["key"]:r["source"] for r in flatten(base)}
    if actual != {key:row["source"] for key,row in expected.items()}:
        errors.append("Base English resources differ from proposal")
    external = read_resources(root / "app/src/main/res/values", exclude=("strings_ui.xml",))
    if external != proposal.get("external_resources", []):
        errors.append("Runtime resources changed; refresh the translation proposal")
    base_digest = hashlib.sha256(json.dumps(actual, sort_keys=True, ensure_ascii=False).encode()).hexdigest()
    canonical, required = catalogue_sources(root)
    catalogue_copy = [{"edition":year, **{key:canonical[year, number].get(key) for key in
        ("fold_no", "fold_id", "family", "name", "field_note", "field_note_source")}}
        for year, number in sorted(required) if (year, number) in canonical]
    catalogue_digest = hashlib.sha256(json.dumps(catalogue_copy, sort_keys=True, ensure_ascii=False).encode()).hexdigest()
    for relative, digest in proposal.get("source_sha256", {}).items():
        path = root / relative
        if not path.exists() or hashlib.sha256(path.read_text(encoding="utf-8").encode()).hexdigest() != digest:
            errors.append(f"{relative}: UI source changed; refresh the translation proposal")
    summary = {}
    for locale in LOCALES:
        data = json.loads((root / f"tools/i18n/drafts/{locale}.json").read_text())
        rows = {r["key"]:r for r in data["entries"]}
        if len(rows) != len(data["entries"]) or set(rows) != set(expected):
            errors.append(f"{locale}: resource set differs from English")
        summary[locale] = {"draft":0, "missing":0, "reviewed":0}
        for key, row in rows.items():
            if row["source"] != expected.get(key, {}).get("source"):
                errors.append(f"{locale}/{key}: source mismatch")
            status = row.get("status", "missing")
            summary[locale][status] = summary[locale].get(status, 0) + 1
            nonblank = isinstance(row.get("translation"), str) and bool(row["translation"].strip())
            if status == "reviewed" and (not nonblank or not reviewed(row)):
                errors.append(f"{locale}/{key}: approval evidence is incomplete")
            if row.get("translation") and sorted(TOKENS.findall(row["source"])) != sorted(TOKENS.findall(row["translation"])):
                errors.append(f"{locale}/{key}: positional formatting arguments changed")
            if release and (status != "reviewed" or not nonblank):
                errors.append(f"{locale}/{key}: native review incomplete")
        if release:
            errors.extend(packaged_resource_errors(locale, rows, root))
            errors.extend(catalogue_errors(locale, root))
    if release:
        if proposal["dynamic_migrations"]:
            errors.append("Dynamic UI strings still need reviewed resource/plural migration")
        review_path = root / "tools/i18n/english_review.json"
        review = json.loads(review_path.read_text()) if review_path.exists() else {}
        if not reviewed(review) or review.get("source_sha256") != base_digest:
            errors.append("English source copy needs current native review")
        if not required or review.get("catalogue_source_sha256") != catalogue_digest:
            errors.append("English catalogue copy needs review for the actual production content window")
        config = root / "app/src/main/res/xml/locales_config.xml"
        configured = {r.get(ANDROID + "name") for r in ET.parse(config).getroot()} if config.exists() else set()
        if configured != {"en", *LOCALES}:
            errors.append("Android locale configuration does not declare exactly the reviewed launch languages")
        application = ET.parse(root / "app/src/main/AndroidManifest.xml").getroot().find("application")
        if application is None or application.get(ANDROID + "localeConfig") != "@xml/locales_config":
            errors.append("Application does not use the reviewed locale configuration")
    return {"valid":not errors, "release_ready":release and not errors,
            "english_source_sha256":base_digest, "english_catalogue_sha256":catalogue_digest,
            "locales":summary, "errors":errors}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--release", action="store_true")
    args = parser.parse_args()
    report = validate(args.release)
    display = dict(report)
    display["errors"] = report["errors"][:10]
    display["additional_errors"] = max(0, len(report["errors"]) - 10)
    print(json.dumps(display, indent=2))
    raise SystemExit(bool(report["errors"]))


if __name__ == "__main__":
    main()
