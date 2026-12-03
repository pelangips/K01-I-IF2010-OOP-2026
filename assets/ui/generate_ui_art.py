import subprocess, math, random
O='#1B2633'
def palm(x, y, h, lean=1, scale=1.0):
    # trunk segmented curve
    s=scale
    pts=[]
    out=[]
    trunk=f'<path d="M{x} {y} Q{x+lean*40*s} {y-h*0.5} {x+lean*70*s} {y-h}" stroke="{O}" stroke-width="{34*s}" fill="none" stroke-linecap="round"/>' \
          f'<path d="M{x} {y} Q{x+lean*40*s} {y-h*0.5} {x+lean*70*s} {y-h}" stroke="#A86F3A" stroke-width="{26*s}" fill="none" stroke-linecap="round"/>'
    out.append(trunk)
    for i in range(1,8):
        t=i/8
        # quadratic bezier point
        bx=(1-t)**2*x+2*(1-t)*t*(x+lean*40*s)+t*t*(x+lean*70*s)
        by=(1-t)**2*y+2*(1-t)*t*(y-h*0.5)+t*t*(y-h)
        out.append(f'<path d="M{bx-12*s} {by+4*s} Q{bx} {by-6*s} {bx+12*s} {by+4*s}" stroke="{O}" stroke-width="{3*s}" fill="none"/>')
    tx,ty=x+lean*70*s,y-h
    leaves=[(-150,0.9),(-110,1.0),(-60,1.0),(-20,0.9),(20,0.8),(160,0.8),(200,0.9)]
    for ang,l in leaves:
        a=math.radians(ang); L=150*s*l
        ex,ey=tx+math.cos(a)*L, ty+math.sin(a)*L*0.6+40*s
        cx1,cy1=tx+math.cos(a)*L*0.5, ty+math.sin(a)*L*0.6-40*s
        nx,ny=-math.sin(a)*22*s, math.cos(a)*22*s
        out.append(f'<path d="M{tx} {ty} Q{cx1+nx} {cy1+ny} {ex} {ey} Q{cx1-nx} {cy1-ny} {tx} {ty}Z" fill="#3DBE6B" stroke="{O}" stroke-width="{5*s}" stroke-linejoin="round"/>')
        out.append(f'<path d="M{tx} {ty} Q{cx1} {cy1} {ex} {ey}" stroke="#2A8F4D" stroke-width="{3*s}" fill="none"/>')
    out.append(f'<circle cx="{tx-10*s}" cy="{ty+12*s}" r="{14*s}" fill="#7A4B22" stroke="{O}" stroke-width="{4*s}"/><circle cx="{tx+14*s}" cy="{ty+16*s}" r="{14*s}" fill="#7A4B22" stroke="{O}" stroke-width="{4*s}"/>')
    return ''.join(out)

def cloud(x,y,s):
    return (f'<g transform="translate({x} {y}) scale({s})">'
            f'<path d="M0 60 Q-10 20 40 22 Q55 -10 100 8 Q140 -12 160 30 Q205 30 196 62 Z" fill="#ffffff" stroke="{O}" stroke-width="6" stroke-linejoin="round"/>'
            f'<path d="M30 48 Q60 40 90 48" stroke="#D6F1FF" stroke-width="8" fill="none" stroke-linecap="round"/></g>')

def starfish(x,y,r,rot=0):
    pts=[]
    for i in range(10):
        a=math.radians(rot+i*36-90); rr=r if i%2==0 else r*0.45
        pts.append(f'{x+math.cos(a)*rr:.1f},{y+math.sin(a)*rr:.1f}')
    return f'<polygon points="{" ".join(pts)}" fill="#F0643C" stroke="{O}" stroke-width="5" stroke-linejoin="round"/><circle cx="{x}" cy="{y}" r="{r*0.12}" fill="#FFD23F"/>'

def shell(x,y,s):
    return (f'<g transform="translate({x} {y}) scale({s})"><path d="M-30 10 Q0 -40 30 10 Z" fill="#FFB7C5" stroke="{O}" stroke-width="5" stroke-linejoin="round"/>'
            f'<path d="M0 10 L0 -18 M-14 10 L-8 -14 M14 10 L8 -14" stroke="{O}" stroke-width="3"/><rect x="-8" y="8" width="16" height="8" rx="3" fill="#FFB7C5" stroke="{O}" stroke-width="4"/></g>')

def umbrella(x,y):
    px,py=x+30,y-230
    dome=f"M{px-180} {py+40} Q{px} {py-170} {px+180} {py+40} Q{px+135} {py+18} {px+90} {py+40} Q{px+45} {py+18} {px} {py+40} Q{px-45} {py+18} {px-90} {py+40} Q{px-135} {py+18} {px-180} {py+40} Z"
    apex=(px,py-62)
    wedges=''.join(f'<polygon points="{apex[0]},{apex[1]} {px+a} {py+60} {px+b} {py+60}" fill="#ffffff"/>' for a,b in [(-135,-90),(-45,0),(45,90),(135,180)])
    return (f'<path d="M{x} {y} L{px} {py-60}" stroke="{O}" stroke-width="14"/><path d="M{x} {y} L{px} {py-60}" stroke="#ffffff" stroke-width="7"/>'
            f'<defs><clipPath id="dome"><path d="{dome}"/></clipPath></defs>'
            f'<path d="{dome}" fill="#E2483D"/><g clip-path="url(#dome)">{wedges}</g>'
            f'<path d="{dome}" fill="none" stroke="{O}" stroke-width="7" stroke-linejoin="round"/>'
            f'<circle cx="{apex[0]}" cy="{apex[1]-6}" r="9" fill="#FFD23F" stroke="{O}" stroke-width="5"/>')

def background(W=1600,H=1000):
    random.seed(4)
    o=[f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}" stroke-linecap="round">',
       '<defs><linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#4FBDF0"/><stop offset="1" stop-color="#C9F1FF"/></linearGradient>'
       '<linearGradient id="sea" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1E88E5"/><stop offset="1" stop-color="#46B4F5"/></linearGradient></defs>',
       f'<rect width="{W}" height="{H}" fill="url(#sky)"/>']
    # sun
    sx,sy=1380,150
    for i in range(12):
        a=math.radians(i*30)
        o.append(f'<path d="M{sx+math.cos(a)*95:.0f} {sy+math.sin(a)*95:.0f} L{sx+math.cos(a)*135:.0f} {sy+math.sin(a)*135:.0f}" stroke="#FFD23F" stroke-width="14" stroke-opacity="0.85"/>')
    o.append(f'<circle cx="{sx}" cy="{sy}" r="78" fill="#FFD23F" stroke="{O}" stroke-width="7"/><circle cx="{sx-24}" cy="{sy-24}" r="18" fill="#FFF3B0"/>')
    for x,y,s in [(120,90,1.1),(560,50,0.8),(900,140,1.0),(1120,40,0.6),(300,260,0.6)]:
        o.append(cloud(x,y,s))
    # far island
    o.append(f'<path d="M980 525 Q1080 440 1200 525 Z" fill="#3DBE6B" stroke="{O}" stroke-width="6"/>')
    o.append(palm(1090,480,90,1,0.45))
    # sea
    o.append(f'<rect x="0" y="520" width="{W}" height="220" fill="url(#sea)"/>')
    o.append(f'<path d="M0 522 H{W}" stroke="{O}" stroke-width="6"/>')
    for row,yy in enumerate([560,600,640,680]):
        for i in range(-1,12):
            xx=i*160+(row%2)*80+random.randint(-20,20)
            o.append(f'<path d="M{xx} {yy} q20 -14 40 0 q20 14 40 0" stroke="#BFE7FF" stroke-width="6" fill="none" stroke-opacity="0.85"/>')
    # sand
    o.append(f'<path d="M0 720 Q200 690 420 715 T860 705 T1300 715 T{W} 700 V{H} H0 Z" fill="#E3C58A" stroke="{O}" stroke-width="7" stroke-linejoin="round"/>')
    o.append(f'<path d="M0 734 Q200 704 420 729 T860 719 T1300 729 T{W} 714" stroke="#ffffff" stroke-width="10" fill="none" stroke-opacity="0.75"/>')
    for i in range(140):
        x=random.randint(0,W); y=random.randint(760,H)
        o.append(f'<circle cx="{x}" cy="{y}" r="{random.choice([3,4,5])}" fill="#C9A86A"/>')
    o.append(umbrella(240,940))
    o.append(starfish(1240,900,34,10)); o.append(starfish(520,960,24,30))
    o.append(shell(760,900,1.0)); o.append(shell(1430,960,0.8)); o.append(shell(110,980,0.7))
    o.append(palm(60,1000,430,1,1.1)); o.append(palm(1560,1000,400,-1,1.0))
    o.append('</svg>')
    return ''.join(o)

def logo():
    W,H=1000,420
    o=[f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}" stroke-linejoin="round" stroke-linecap="round">']
    # starburst behind BLAST
    cx,cy=500,250
    pts=[]
    for i in range(32):
        a=math.radians(i*360/32); r=230 if i%2==0 else 175
        pts.append(f'{cx+math.cos(a)*r*1.55:.0f},{cy+math.sin(a)*r*0.62:.0f}')
    o.append(f'<polygon points="{" ".join(pts)}" fill="#FF8A3D" stroke="{O}" stroke-width="8"/>')
    pts=[]
    for i in range(32):
        a=math.radians(i*360/32+5); r=190 if i%2==0 else 150
        pts.append(f'{cx+math.cos(a)*r*1.5:.0f},{cy+math.sin(a)*r*0.6:.0f}')
    o.append(f'<polygon points="{" ".join(pts)}" fill="#FFD23F"/>')
    def txt(t,y,size,fill,sw):
        base=f'font-family="Poppins" font-weight="bold" font-size="{size}" text-anchor="middle" letter-spacing="4"'
        return (f'<text x="{W/2+8}" y="{y+10}" {base} fill="{O}" stroke="{O}" stroke-width="{sw}">{t}</text>'
                f'<text x="{W/2}" y="{y}" {base} fill="{fill}" stroke="{O}" stroke-width="{sw}" paint-order="stroke">{t}</text>'
                f'<text x="{W/2}" y="{y}" {base} fill="{fill}">{t}</text>')
    o.append(txt('NANGOR',165,150,'#FFFFFF',22))
    o.append(txt('BLAST',300,170,'#2F7CF6',22))
    # shine on BLAST
    # ribbon
    o.append(f'<path d="M250 330 H750 L790 365 L750 400 H250 L210 365 Z" fill="#1A8C8F" stroke="{O}" stroke-width="7"/>')
    o.append(f'<text x="500" y="382" font-family="Poppins" font-weight="bold" font-size="46" text-anchor="middle" letter-spacing="10" fill="#ffffff">BLUE RESORT</text>')
    # bomb icon
    o.append(f'<g transform="translate(915 78) rotate(15) scale(0.8)"><circle cx="0" cy="20" r="48" fill="#22345C" stroke="{O}" stroke-width="8"/><circle cx="-16" cy="4" r="11" fill="#6F86B8"/>'
             f'<rect x="-14" y="-38" width="28" height="18" rx="5" fill="#5B6875" stroke="{O}" stroke-width="6"/><path d="M0 -38 Q10 -60 30 -62" stroke="#8E5A2B" stroke-width="8" fill="none"/>'
             f'<path d="M38 -80 L43 -68 L56 -70 L47 -60 L54 -48 L41 -53 L33 -42 L33 -56 L20 -60 L33 -65 Z" fill="#FFD23F" stroke="{O}" stroke-width="4"/></g>')
    o.append('</svg>')
    return ''.join(o)

open('bg_resort.svg','w').write(background())
open('logo.svg','w').write(logo())
subprocess.run(['rsvg-convert','-w','1600','bg_resort.svg','-o','bg_resort.png'],check=True)
subprocess.run(['rsvg-convert','-w','1000','logo.svg','-o','logo.png'],check=True)
print('ok')
