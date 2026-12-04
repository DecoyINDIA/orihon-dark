#!/usr/bin/env python3
"""Encode unapproved Blender study renders as inspectable runtime-format layers."""
from __future__ import annotations
import argparse
import hashlib
import json
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

from paper_variant import add_variant_argument

ROOT=Path(__file__).resolve().parents[2]


def write(path, obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    add_variant_argument(parser)
    variant = parser.parse_args().variant
    gate=ROOT/"content/gate0"
    rows={r["fold_no"]:r for r in json.loads((ROOT/"content/catalogue.json").read_text())}
    candidates=[]
    for path in sorted((gate/"renders").glob("*/subject.png")):
        num=int(path.parent.name)
        row=rows[num]
        original=Image.open(path).convert("RGBA")
        if original.height!=1440:
            raise ValueError(f"{path}: review export must be 1440px tall")
        crop=original.crop(original.getchannel("A").getbbox())
        crop.thumbnail((1354,1354),Image.Resampling.LANCZOS)
        if max(crop.size)<1354:
            factor=1354/max(crop.size)
            crop=crop.resize((round(crop.width*factor),round(crop.height*factor)),Image.Resampling.LANCZOS)
        original=Image.new("RGBA",(1440,1440))
        original.alpha_composite(crop,((1440-crop.width)//2,(1440-crop.height)//2))
        folder=gate/"folds/2028"/f"{num:03}"
        folder.mkdir(parents=True,exist_ok=True)
        im=original
        if variant=="dark":
            # Lower facet values by 14% and preserve alpha exactly.
            channels=im.split()
            im=Image.merge("RGBA",tuple(c.point(lambda x:round(x*.86)) for c in channels[:3])+(channels[3],))
        target=folder/f"subject_{variant}.webp"
        im.save(target,"WEBP",quality=90,method=6,exact=True)
        variants={variant:{"sha256":hashlib.sha256(target.read_bytes()).hexdigest(),"bytes":target.stat().st_size,"size":list(im.size)}}
        alpha=original.getchannel("A")
        bbox=alpha.getbbox()
        meta={"schema_version":1,"id":num,"fold_id":row["fold_id"],"edition":2028,"name":row["name"],"family":row["family"],
          "field_note":row["field_note"],"field_note_source":row["field_note_source"],"editorial_status":row["editorial_status"],
          "paper":[p for p in [row["paper_primary"],row["paper_accent"]] if p],"pose":row["pose"],
          "anchor":{"clock":{"x":.5,"y":.36,"scale":.88},"quiet":{"x":.5,"y":.42,"scale":.88}},
          "anchor_semantics":"x is horizontal centre; y is subject canvas top; scale is width/screen width. All normalized.",
          "occlusion_mask_bbox":[round(v/original.width,6) for v in bbox],
          "canvas_normalization":"Aspect preserved; alpha crop fitted within 94% of square 1440px canvas.",
          "provenance":{"kind":"original_procedural_geometry","source":"tools/content/render_gate0.py","rights_status":"requires_owner_review",
              "description":"Original mesh coordinates authored for Orihon. Multi-facet paper sculpture, not a verified single-sheet crease pattern. No image generation model or third-party model used."},
          "designer":"Orihon procedural study / code-authored geometry; art direction review pending",
          "art_status":"candidate","release_approved":False,
          "approval":{"reviewer":None,"reviewed_on":None},"variants":variants}
        write(folder/"meta.json",meta)
        candidates.append(num)
    manifest={"schema_version":1,"edition":2028,"candidate_count":len(candidates),"candidates":candidates,"approved":[],
      "gate0_passed":False,"review_required":["recognizability and anatomy","paper material and creases","one consistent light rig","foldability/origami claim","rights and attribution","1440-minute depth legibility","size budget"],
      "method":"Blender 4.3 / Cycles CPU / locked orthographic camera / single area key / transparent export",
      "notice":"Candidate renders support human review. This manifest never awards production approval."}
    write(gate/"manifest.json",manifest)
    # A contact sheet is deliberately headed as unapproved so it cannot be
    # mistaken for store screenshots or an approved content collection.
    sheet=Image.new("RGB",(1800,1120),"#F2EDE4")
    d=ImageDraw.Draw(sheet)
    font=ImageFont.load_default(size=23)
    small=ImageFont.load_default(size=16)
    d.text((40,28),"orihon  /  Gate 0 candidates",fill="#2A2622",font=font)
    d.text((40,64),"Ten original folded-paper studies. Art, physical foldability and rights review still required.",fill="#2A2622",font=small)
    for idx,num in enumerate(candidates[:10]):
        x=idx%5*360
        y=idx//5*495+115
        im=Image.open(gate/"folds/2028"/f"{num:03}"/f"subject_{variant}.webp").convert("RGBA")
        im.thumbnail((340,370),Image.Resampling.LANCZOS)
        sheet.paste(im,(x+(360-im.width)//2,y),im)
        d.text((x+20,y+383),f"No. {num:03}",fill="#2A2622",font=small)
        d.text((x+20,y+410),rows[num]["name"],fill="#2A2622",font=small)
        d.text((x+20,y+440),"Candidate · not approved",fill="#C8442F",font=small)
    sheet.save(gate/"contact-sheet.jpg",quality=92)
    print(f"Packaged {len(candidates)} candidates. Approved: 0. Human review remains required.")


if __name__=="__main__":
    main()
