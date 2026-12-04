"""Orihon representative compositions: faceted folded-paper subjects, fixed top-left key light,
paper grain, cast shadow falling across the clock (depth). SVG -> PNG via rsvg-convert."""
import subprocess, os, math, datetime
OUT="/home/claude/out/assets"
W,H=1080,2400

TOK={"kozo":"#F2EDE4","washi":"#D9D2C5","sumi":"#16130F","ink":"#2A2622","shu":"#C8442F",
     "ai":"#26415E","jade":"#4E7C6B","kraft":"#B98A55","gold":"#C9A55A","sakura":"#E7B8B2","bone":"#E8E1D4","beni":"#A8432F","kuro":"#2B2724"}

def shade(hexc,f):
    h=hexc.lstrip("#"); r,g,b=(int(h[i:i+2],16) for i in (0,2,4))
    c=lambda v: max(0,min(255,int(v*f if f<=1 else v+(255-v)*(f-1))))
    return "#%02x%02x%02x"%(c(r),c(g),c(b))

# facets: (points, light 0.55..1.1, colour key or None=subject base)
CRANE=[
 ([(0,-20),(-20,-430),(60,-10)],0.62,None),
 ([(0,-20),(200,-360),(40,0)],1.08,None),([(40,0),(200,-360),(85,32)],0.84,None),
 ([(-90,40),(0,-20),(0,120)],0.92,None),([(0,-20),(90,40),(0,120)],0.68,None),
 ([(-95,40),(-300,-215),(-45,50)],1.02,None),([(-45,50),(-300,-215),(-30,78)],0.74,None),
 ([(-300,-215),(-352,-172),(-292,-192)],0.82,None),([(-300,-215),(-318,-200),(-296,-203)],0.9,"beni"),
 ([(95,40),(330,-235),(45,50)],0.9,None),([(45,50),(330,-235),(30,78)],0.66,None)]
FOX=[
 ([(-230,-280),(-70,-70),(-205,-30)],1.0,None),([(-205,-240),(-110,-88),(-190,-62)],0.85,"shu"),
 ([(230,-280),(70,-70),(205,-30)],0.75,None),([(205,-240),(110,-88),(190,-62)],0.62,"shu"),
 ([(-205,-30),(0,-75),(0,85)],1.06,None),([(0,-75),(205,-30),(0,85)],0.82,None),
 ([(-205,-30),(-265,70),(-80,140)],0.95,"kozo"),([(205,-30),(265,70),(80,140)],0.7,"kozo"),
 ([(-205,-30),(0,85),(0,265)],0.9,None),([(205,-30),(0,85),(0,265)],0.66,None),
 ([(-24,228),(24,228),(0,266)],0.4,"sumi")]
def mirror(fs,dl=-0.2):
    return fs+[([(-x,y) for x,y in p],max(0.5,l+dl),c) for p,l,c in fs]
BUTTERFLY=mirror([
 ([(0,-20),(-340,-270),(-205,-55)],1.06,None),([(0,-20),(-205,-55),(-305,45)],0.86,None),
 ([(0,12),(-285,62),(-160,122)],0.92,None),([(0,12),(-160,122),(-175,270)],0.7,None),
 ([(-120,-120),(-250,-200),(-200,-70)],1.12,None)])+[([(0,-95),(16,0),(0,165),(-16,0)],0.9,"kuro")]
def petal(base,tip,w,l,c=None):
    (bx,by),(tx,ty)=base,tip; mx,my=(bx+tx)/2,(by+ty)/2
    dx,dy=ty-by,-(tx-bx); n=math.hypot(dx,dy); dx,dy=dx/n*w,dy/n*w
    return [([(bx,by),(tx,ty),(mx-dx,my-dy)],l+0.12,c),([(bx,by),(tx,ty),(mx+dx,my+dy)],l-0.12,c)]
LOTUS=[([(-420,170),(-150,95),(0,150),(-120,250)],0.7,"jade"),([(420,170),(150,95),(0,150),(120,250)],0.55,"jade"),
       ([(-120,250),(0,150),(120,250),(0,290)],0.62,"jade")]
for ang,ln,w,l in [(-62,300,70,0.8),(62,300,70,0.68),(-38,360,80,0.9),(38,360,80,0.78),(-14,400,85,1.0),(14,400,85,0.9),(0,330,95,1.02),(-50,250,75,1.05),(50,250,75,0.86)]:
    a=math.radians(ang); LOTUS+=petal((0,140),(ln*math.sin(a),140-ln*math.cos(a)),w,l)

SUBJECTS={"crane":(CRANE,"kozo",1.4,(580,1400)),"fox":(FOX,"kraft",1.35,(540,1330)),
          "butterfly":(BUTTERFLY,"ai",1.3,(540,1185)),"lotus":(LOTUS,"sakura",1.3,(540,1290))}

DEFS="""<defs>
<filter id="grain" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="3" seed="7" result="n"/>
<feColorMatrix in="n" type="matrix" values="0 0 0 0 0.5  0 0 0 0 0.45  0 0 0 0 0.4  0 0 0 -0.9 0.62" result="g"/>
<feComposite in="g" in2="SourceGraphic" operator="in" result="gi"/><feBlend in="SourceGraphic" in2="gi" mode="multiply"/></filter>
<filter id="fibre" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.035" numOctaves="4" seed="3"/>
<feColorMatrix type="matrix" values="0 0 0 0 0.3  0 0 0 0 0.25  0 0 0 0 0.2  0 0 0 0.10 0"/></filter>
<filter id="soft" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="22"/></filter>
<filter id="contact" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="6"/></filter>
</defs>"""

def subject_svg(name,dark,tx=0,ty=0,sc_mul=1.0):
    facets,base,sc,(cx,cy)=SUBJECTS[name]; sc*=sc_mul; cx+=tx; cy+=ty
    T=lambda p:" ".join(f"{cx+x*sc:.1f},{cy+y*sc:.1f}" for x,y in p)
    shadow="".join(f'<polygon points="{T(p)}"/>' for p,_,_ in facets)
    sh_op=0.5 if dark else 0.26
    s=f'<g filter="url(#soft)" opacity="{sh_op}" fill="#000" transform="translate(34,48)">{shadow}</g>'
    s+=f'<g filter="url(#contact)" opacity="{sh_op*0.9}" fill="#000" transform="translate(8,12)">{shadow}</g>'
    g=""
    for p,l,c in facets:
        col=TOK[c] if c else TOK[base]
        l2=l*(0.86 if dark else 1.0)
        edge="rgba(255,255,255,0.35)" if l>0.85 else "rgba(0,0,0,0.12)"
        g+=f'<polygon points="{T(p)}" fill="{shade(col,l2)}" stroke="{edge}" stroke-width="1.6" stroke-linejoin="round"/>'
    return s+f'<g filter="url(#grain)">{g}</g>'

def compose(name,dark,time="09:41",date=None,label=None,clock_y=None,fname=None,variant="stack",show_label=True):
    bg=TOK["sumi"] if dark else TOK["kozo"]; fg=TOK["bone"] if dark else TOK["ink"]
    accent=TOK["shu"]
    hh,mm=time.split(":"); d=date or datetime.date(2026,12,2)
    s=f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">{DEFS}'
    glow="#2a241e" if dark else "#fbf8f2"
    s+=f'<radialGradient id="key" cx="0.28" cy="0.22" r="0.9"><stop offset="0" stop-color="{glow}"/><stop offset="1" stop-color="{bg}"/></radialGradient>'
    s+=f'<rect width="{W}" height="{H}" fill="url(#key)"/><rect width="{W}" height="{H}" filter="url(#fibre)"/>'
    # clock layer (behind subject)
    if variant=="stack":
        y1=clock_y or 640
        s+=f'<g font-family="Fraunces" font-weight="300" fill="{fg}" text-anchor="middle" opacity="0.94">'
        s+=f'<text x="540" y="{y1}" font-size="420" letter-spacing="-12">{hh}</text><text x="540" y="{y1+380}" font-size="420" letter-spacing="-12">{mm}</text></g>'
    else:
        y1=clock_y or 600
        s+=f'<text x="540" y="{y1}" font-family="Fraunces" font-weight="300" font-size="300" letter-spacing="-8" fill="{fg}" text-anchor="middle">{hh}:{mm}</text>'
    s+=f'<text x="540" y="{(clock_y or 640)-420 if variant=="stack" else (clock_y or 600)-300}" font-family="Instrument Sans" font-weight="500" font-size="34" letter-spacing="7" fill="{fg}" opacity="0.72" text-anchor="middle">{d.strftime("%A %-d %B").upper()}</text>'
    s+=subject_svg(name,dark)
    lab=label if show_label else None
    s+=f'<g font-family="Instrument Sans" fill="{fg}" text-anchor="middle"><text x="540" y="2140" font-size="28" letter-spacing="6" opacity="0.6">{lab[0].upper() if lab else ""}</text>'
    s+=f'<text x="540" y="2196" font-family="Fraunces" font-style="italic" font-weight="300" font-size="44" opacity="0.88">{lab[1] if lab else ""}</text></g>'
    if show_label: s+=f'<rect x="522" y="2238" width="36" height="3" fill="{accent}"/>'
    s+="</svg>"
    p=f"{OUT}/{fname}.svg"; open(p,"w").write(s)
    subprocess.run(["rsvg-convert","-o",p.replace(".svg",".png"),p],check=True)
    return p.replace(".svg",".png")

if __name__=="__main__":
    import json; cat={r["name"]:r for r in json.load(open("/home/claude/out/catalogue/orihon_almanac_2028.json"))}
    def lab(n):
        r=cat[n]; d=datetime.datetime.strptime(r["north_date"]+" 2028","%d %b %Y").date()
        return d,(f'{r["fold_id"]} · {d.day} {d.strftime("%B")}', n)
    jobs=[("crane","Red-crowned Crane",False,"09:41","wall_001_crane_light"),("crane","Red-crowned Crane",True,"21:08","wall_001_crane_dark"),
          ("butterfly","Blue Morpho",False,"12:05","wall_035_morpho_light"),("butterfly","Blue Morpho",True,"22:40","wall_035_morpho_dark"),
          ("lotus","Sacred Lotus",False,"06:15","wall_189_lotus_light"),("lotus","Sacred Lotus",True,"18:47","wall_189_lotus_dark")]
    for sub,n,dk,t,f in jobs:
        d,l=lab(n); print(compose(sub,dk,t,d,l,fname=f))
        if f in("wall_001_crane_light","wall_035_morpho_dark"): compose(sub,dk,t,d,l,fname=f+"_home",show_label=False)
