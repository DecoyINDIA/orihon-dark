import subprocess, sys
sys.path.insert(0,"/home/claude/work")
from render import TOK, shade, DEFS, subject_svg, OUT
def png(name,svg):
    p=f"{OUT}/{name}.svg"; open(p,"w").write(svg); subprocess.run(["rsvg-convert","-o",p[:-4]+".png",p],check=True)

# App icon 512 (Play requires 512x512 32-bit PNG). Mark: a kozo square with one diagonal fold = "the first fold".
def icon(size=512):
    # Kami paper set as a diamond (the classic starting position); bottom corner folded up shows the coloured side.
    k=TOK["kozo"]; s=f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 512 512">{DEFS}<rect width="512" height="512" fill="{TOK["sumi"]}"/>'
    body="256,96 416,256 336,336 176,336 96,256"
    s+=f'<g filter="url(#soft)" opacity="0.6" transform="translate(12,20)"><polygon points="{body}" fill="#000"/></g>'
    s+=f'<g filter="url(#grain)"><polygon points="256,96 416,256 256,256" fill="{shade(k,0.9)}"/><polygon points="256,96 256,256 96,256" fill="{shade(k,1.05)}"/>'
    s+=f'<polygon points="96,256 256,256 176,336" fill="{shade(k,0.97)}"/><polygon points="416,256 256,256 336,336" fill="{shade(k,0.82)}"/>'
    s+=f'<polygon points="176,336 336,336 256,256" fill="{TOK["beni"]}"/></g>'
    s+=f'<line x1="176" y1="336" x2="336" y2="336" stroke="rgba(255,255,255,0.4)" stroke-width="2"/></svg>'
    return s
png("icon_512",icon())

def wordmark(fg,bg,name):
    s=f'<svg xmlns="http://www.w3.org/2000/svg" width="1200" height="400" viewBox="0 0 1200 400"><rect width="1200" height="400" fill="{bg}"/>'
    s+=f'<text x="600" y="235" font-family="Fraunces" font-weight="300" font-size="190" letter-spacing="-4" fill="{fg}" text-anchor="middle">orihon</text>'
    s+=f'<text x="600" y="318" font-family="Instrument Sans" font-weight="500" font-size="26" letter-spacing="12" fill="{fg}" opacity="0.7" text-anchor="middle">A YEAR, FOLDED</text>'
    s+=f'<rect x="586" y="345" width="28" height="3" fill="{TOK["shu"]}"/></svg>'
    png(name,s)
wordmark(TOK["ink"],TOK["kozo"],"wordmark_light"); wordmark(TOK["bone"],TOK["sumi"],"wordmark_dark")

# Home-screen proof: wallpaper + neutral 4x5 icon grid + dock. Clock zone must stay clear above row 1.
def homescreen(src,name,dark,t="9:41"):
    s=f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="1080" height="2400"><image href="{src}" width="1080" height="2400"/>'
    ic="rgba(255,255,255,0.22)" if dark else "rgba(22,19,15,0.14)"
    for r in range(2):
        for c in range(4): s+=f'<rect x="{110+c*235}" y="{1780+r*200}" width="150" height="150" rx="44" fill="{ic}"/>'
    s+=f'<rect x="60" y="2180" width="960" height="150" rx="75" fill="{ic}"/>'
    s+='<text x="60" y="80" font-family="Instrument Sans" font-size="40" fill="'+("#E8E1D4" if dark else "#2A2622")+'">'+t+'</text></svg>'
    png(name,s)
homescreen(f"{OUT}/wall_035_morpho_dark_home.png","proof_home_morpho_dark",True,"22:40")
homescreen(f"{OUT}/wall_001_crane_light_home.png","proof_home_crane_light",False)

# Play feature graphic 1024x500
fg=f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="1024" height="500">{DEFS}<rect width="1024" height="500" fill="{TOK["kozo"]}"/><rect width="1024" height="500" filter="url(#fibre)"/>'
fg+=f'<text x="70" y="230" font-family="Fraunces" font-weight="300" font-size="120" letter-spacing="-3" fill="{TOK["ink"]}">orihon</text>'
fg+=f'<text x="74" y="300" font-family="Fraunces" font-style="italic" font-weight="300" font-size="44" fill="{TOK["ink"]}">A new origami wallpaper</text><text x="74" y="352" font-family="Fraunces" font-style="italic" font-weight="300" font-size="44" fill="{TOK["ink"]}">for every day of the year.</text>'
fg+=f'<rect x="74" y="392" width="34" height="3" fill="{TOK["shu"]}"/>'
fg+=f'<g font-family="Fraunces" font-weight="300" font-size="150" fill="{TOK["ink"]}" text-anchor="middle" opacity="0.94"><text x="800" y="150">09</text><text x="800" y="280">41</text></g>'
fg+=f'<g transform="translate(500,-290) scale(0.5)">{subject_svg("crane",False)}</g></svg>'
png("play_feature_graphic_1024x500",fg)

# Play screenshots 1080x1920: headline + framed wallpaper
shots=[("wall_189_lotus_light","366 folds.","One for every day of the year.",False),
       ("wall_001_crane_light","The time, behind the paper.","A live clock the fold overlaps.",False),
       ("wall_035_morpho_dark","Birds, beasts, insects, blooms.","A new page every morning.",True),
       ("wall_189_lotus_dark","Light by day. Ink by night.","Every fold has both.",True)]
for i,(src,h1,h2,dark) in enumerate(shots,1):
    bg=TOK["sumi"] if dark else TOK["kozo"]; f=TOK["bone"] if dark else TOK["ink"]
    s=f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="1080" height="1920">{DEFS}<rect width="1080" height="1920" fill="{bg}"/>'
    s+=f'<text x="540" y="200" font-family="Fraunces" font-weight="300" font-size="74" fill="{f}" text-anchor="middle">{h1}</text>'
    s+=f'<text x="540" y="268" font-family="Instrument Sans" font-size="36" fill="{f}" opacity="0.7" text-anchor="middle">{h2}</text>'
    s+=f'<clipPath id="ph"><rect x="250" y="360" width="580" height="1289" rx="64"/></clipPath>'
    s+=f'<rect x="240" y="350" width="600" height="1309" rx="72" fill="{"#2a2622" if not dark else "#3a342d"}"/>'
    s+=f'<image href="{OUT}/{src}.png" x="250" y="360" width="580" height="1289" preserveAspectRatio="xMidYMid slice" clip-path="url(#ph)"/></svg>'
    png(f"play_screenshot_{i}",s)
print("done")
