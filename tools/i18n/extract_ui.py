#!/usr/bin/env python3
"""Propose Android resources from UI literals without modifying Kotlin sources.

Static strings become generated English resources. Interpolation remains a
manual migration item: Compose and non-Compose call sites need different APIs.
"""
from __future__ import annotations
import argparse
import hashlib
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parents[2]
LOCALES = ("hi", "es", "pt-BR", "de", "fr", "ja", "id")
NON_TRANSLATABLE = {"orihon", "Fraunces Light", "Fraunces Soft", "Fraunces Italic", "Instrument Sans", "ISO", "powered by solver"}
INTERNAL = {"dark", "light", "Missing art", "EEEE d MMMM", "HH:mm", ". ", "Bird", "Animal", "Insect", "Flower"}


def quoted_end(source: str, start: int) -> int:
    if source.startswith('"""', start):
        end = source.find('"""', start + 3)
        return len(source) if end < 0 else end + 3
    i = start + 1
    quote = source[start]
    while i < len(source):
        if source[i] == "\\":
            i += 2
        elif source.startswith("${", i) and quote == '"':
            i += 2
            depth = 1
            while i < len(source) and depth:
                if source[i] in ('"', "'"):
                    i = quoted_end(source, i)
                else:
                    if source[i] == "{": depth += 1
                    if source[i] == "}": depth -= 1
                    i += 1
        elif source[i] == quote:
            return i + 1
        else:
            i += 1
    return len(source)


def literals(source: str):
    i = 0
    while i < len(source):
        if source.startswith("//", i):
            end = source.find("\n", i)
            i = len(source) if end < 0 else end + 1
        elif source.startswith("/*", i):
            depth = 1; i += 2
            while i < len(source) and depth:
                if source.startswith("/*", i): depth += 1; i += 2
                elif source.startswith("*/", i): depth -= 1; i += 2
                else: i += 1
        elif source[i] in ('"', "'"):
            end = quoted_end(source, i)
            if source[i] == '"':
                raw = source[i:end]
                content = raw[3:-3] if raw.startswith('"""') else raw[1:-1]
                yield i, end, content, raw.startswith('"""')
            i = end
        else:
            i += 1


def decode_kotlin(value: str, raw: bool = False) -> str:
    if raw: return value
    mapping = {"n": "\n", "r": "\r", "t": "\t", "b": "\b", '"': '"', "'": "'", "\\": "\\", "$": "$"}
    return re.sub(r"\\(?:u([0-9a-fA-F]{4})|(.))", lambda m: chr(int(m[1],16)) if m[1] else mapping.get(m[2], m[2]), value)


def key_for(text: str) -> str:
    slug = "_".join(re.findall(r"[a-z0-9]+", text.lower())[:7])[:55].rstrip("_") or "label"
    return f"ui_{slug}_{hashlib.sha256(text.encode()).hexdigest()[:6]}"


def android_text(text: str) -> str:
    value = text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n").replace("\t", "\\t")
    # Android treats leading @ and ? as references unless escaped.
    if value.startswith(("@", "?")): value = "\\" + value
    return escape(value)


def extract(paths):
    static = {}
    dynamic = []
    snapshots = {}
    for path in sorted(paths):
        source = path.read_text(encoding="utf-8")
        relative = path.relative_to(ROOT).as_posix()
        snapshots[relative] = hashlib.sha256(source.encode()).hexdigest()
        for start, end, value, raw in literals(source):
            if not value.strip() or value in INTERNAL or value.startswith(("https://", "http://")):
                continue
            if not re.search(r"[A-Za-z]", value):
                continue
            location = {"file": relative, "line": source.count("\n", 0, start)+1, "start": start, "end": end}
            if re.search(r"(?<!\\)\$(?:\{|[A-Za-z_])", value):
                dynamic.append({"kotlin_literal": value, "location": location,
                    "action": "Migrate manually to positional arguments or plurals; do not interpolate a translated sentence."})
                continue
            text = decode_kotlin(value, raw)
            record = static.setdefault(text, {"key": key_for(text), "source": text,
                "translatable": text not in NON_TRANSLATABLE, "locations": []})
            record["locations"].append(location)
    entries = sorted(static.values(), key=lambda r: r["key"])
    return {"schema_version": 1, "mode": "proposal_only", "source_sha256": snapshots,
        "notice": "Kotlin sources have not been changed. Review each call site's Compose/context API and translation meaning.",
        "entries": entries, "dynamic_migrations": dynamic}


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2)+"\n", encoding="utf-8")


def write_base(proposal, path):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', '<resources>',
             '    <!-- Generated proposal. Source migration is reviewed separately; do not edit keys casually. -->']
    for record in proposal["entries"]:
        translatable = ' translatable="false"' if not record["translatable"] else ""
        lines.append(f'    <string name="{record["key"]}" formatted="false"{translatable}>{android_text(record["source"])}</string>')
    for resource in proposal.get("manual_resources", []):
        if resource["type"] == "plurals":
            lines.append(f'    <plurals name="{resource["name"]}">')
            for quantity, value in resource["items"].items():
                lines.append(f'        <item quantity="{quantity}">{android_text(value)}</item>')
            lines.append('    </plurals>')
        else:
            translatable = ' translatable="false"' if resource.get("translatable") is False else ""
            lines.append(f'    <string name="{resource["name"]}"{translatable}>{android_text(resource["text"])}</string>')
    lines.append('</resources>')
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("\n".join(lines)+"\n", encoding="utf-8")


def translation_items(proposal):
    items = [r for r in proposal["entries"] if r["translatable"]]
    for resource in proposal.get("manual_resources", []) + proposal.get("external_resources", []):
        if resource.get("translatable") is False: continue
        if resource["type"] == "plurals":
            for quantity, source in resource["items"].items():
                items.append({"key": resource["name"] + "__" + quantity, "source": source, "translatable": True})
        else:
            items.append({"key": resource["name"], "source": resource["text"], "translatable": True})
    return items


def resource_text(text):
    """Read the Android escapes used by this project's plain-text resources."""
    text = text or ""
    if text.startswith('"') and text.endswith('"'):
        text = text[1:-1]
    else:
        text = re.sub(r"\s+", " ", text).strip()
    return re.sub(r"\\(?:u([0-9a-fA-F]{4})|(.))",
        lambda m: chr(int(m[1], 16)) if m[1] else {"n":"\n", "r":"\r", "t":"\t"}.get(m[2], m[2]), text)


def read_resources(folder, exclude=()):
    resources = []
    for path in sorted(folder.glob("*.xml")):
        if path.name in exclude: continue
        for element in ET.parse(path).getroot():
            if element.tag not in ("string", "plurals"): continue
            item = {"type": element.tag, "name": element.get("name"),
                "translatable": element.get("translatable") != "false"}
            if element.tag == "plurals":
                item["items"] = {child.get("quantity"): resource_text("".join(child.itertext())) for child in element}
            else:
                item["text"] = resource_text("".join(element.itertext()))
            resources.append(item)
    return resources


def update_drafts(proposal, folder):
    seeds = json.loads((ROOT / "tools/i18n/seed_drafts.json").read_text())["translations"]
    for locale in LOCALES:
        path = folder / f"{locale}.json"
        previous = json.loads(path.read_text()) if path.exists() else {}
        old = {r["key"]: r for r in previous.get("entries", [])}
        entries = []
        for record in translation_items(proposal):
            prior = old.get(record["key"])
            if prior and prior.get("source") == record["source"]:
                entries.append(prior)
                continue
            translation = seeds.get(record["source"], {}).get(locale)
            entries.append({"key": record["key"], "source": record["source"], "translation": translation,
                "status": "draft" if translation else "missing", "native_reviewer": None, "reviewed_on": None})
        write_json(path, {"schema_version": 1, "locale": locale, "publishable": False,
            "notice": "Machine-authored drafts are not native-reviewed and must not be packaged as release translations.",
            "entries": entries, "catalogue_translation_status": previous.get("catalogue_translation_status", "missing"),
            "native_reviewer": previous.get("native_reviewer")})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write-base", action="store_true", help="Write English resources; never changes Kotlin.")
    args = parser.parse_args()
    files = list((ROOT / "app/src/main/java/com/orihon/app/ui").glob("*.kt"))
    proposal = extract(files)
    proposal_path = ROOT / "tools/i18n/ui_resource_proposal.json"
    # Keep resources already migrated into Kotlin. A second extraction must not
    # delete the very resources the first migration introduced.
    previous = json.loads(proposal_path.read_text()) if proposal_path.exists() else {}
    source_text = "\n".join(p.read_text() for p in files)
    known = {r["key"] for r in proposal["entries"]}
    for old in previous.get("entries", []):
        if old["key"] not in known and f"R.string.{old['key']}" in source_text:
            retained = dict(old, locations=[], migrated=True)
            proposal["entries"].append(retained)
    proposal["entries"].sort(key=lambda r: r["key"])
    # Reviewed positional strings and plurals are kept separately from the
    # extraction proposal and included in the same generated resource file.
    manual = ROOT / "tools/i18n/dynamic_resources.json"
    proposal["manual_resources"] = json.loads(manual.read_text()) if manual.exists() else []
    proposal["external_resources"] = read_resources(ROOT / "app/src/main/res/values", exclude=("strings_ui.xml",))
    write_json(proposal_path, proposal)
    update_drafts(proposal, ROOT / "tools/i18n/drafts")
    if args.write_base: write_base(proposal, ROOT / "app/src/main/res/values/strings_ui.xml")
    print(f"Proposed {len(proposal['entries'])} static resources and {len(proposal['dynamic_migrations'])} manual dynamic migrations. No Kotlin files changed.")


if __name__ == "__main__": main()
