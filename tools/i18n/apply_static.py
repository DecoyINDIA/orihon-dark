#!/usr/bin/env python3
"""Apply a freshly reviewed static proposal with exact snapshot/span guards.

Only files containing a single top-level composable entry are supported. Dynamic
Kotlin strings, URLs, format patterns, keys and font/brand names are untouched.
Default is a dry run; --apply makes the checked changes. Never force stale input.
"""
import argparse
from collections import defaultdict
import hashlib
import json
from pathlib import Path
import re
from extract_ui import ROOT, decode_kotlin, quoted_end


def function_body(source):
    definitions=list(re.finditer(r"(?m)^fun\s+\w+\s*\(", source))
    if len(definitions)!=1 or "@Composable" not in source[:definitions[0].start()]:
        raise ValueError("Expected one top-level composable; this file needs manual migration")
    i=source.index("(",definitions[0].start())
    depth=0
    while i<len(source):
        if source[i] in ('"',"'"): i=quoted_end(source,i); continue
        if source[i]=="(": depth+=1
        if source[i]==")":
            depth-=1
            if depth==0:
                body=source.find("{",i+1)
                if body<0: raise ValueError("No composable body")
                return body
        i+=1
    raise ValueError("Unclosed function parameters")


def prepare(proposal):
    edits=defaultdict(list)
    for record in proposal["entries"]:
        if not record["translatable"]: continue
        for location in record["locations"]:
            edits[location["file"]].append((location["start"],location["end"],record))
    outputs={}
    for relative,changes in edits.items():
        path=ROOT/relative
        source=path.read_text()
        if hashlib.sha256(source.encode()).hexdigest()!=proposal["source_sha256"][relative]:
            raise ValueError(f"{relative}: source changed; refresh and review the proposal")
        function_body(source)
        for start,end,record in sorted(changes,reverse=True,key=lambda x:x[0]):
            quoted=source[start:end]
            raw=quoted.startswith('"""')
            body=quoted[3:-3] if raw else quoted[1:-1]
            if decode_kotlin(body,raw)!=record["source"]:
                raise ValueError(f"{relative}: literal span mismatch")
            source=source[:start]+f"uiResources.getString(R.string.{record['key']})"+source[end:]
        if "val uiResources =" not in source:
            at=function_body(source)+1
            source=source[:at]+"\n    val uiResources = LocalContext.current.resources"+source[at:]
        for name in ("com.orihon.app.R","androidx.compose.ui.platform.LocalContext"):
            if f"import {name}\n" not in source:
                first_end=source.index("\n")+1
                source=source[:first_end]+f"\nimport {name}\n"+source[first_end:]
        outputs[relative]=source
    return outputs


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apply",action="store_true")
    args=parser.parse_args()
    proposal=json.loads((ROOT/"tools/i18n/ui_resource_proposal.json").read_text())
    outputs=prepare(proposal)
    # All input files are validated before the first mutation.
    if args.apply:
        for relative,source in outputs.items(): (ROOT/relative).write_text(source)
    print(json.dumps({"applied":args.apply,"files":list(outputs)},indent=2))


if __name__=="__main__":main()
