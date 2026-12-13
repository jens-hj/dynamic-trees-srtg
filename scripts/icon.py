"""Orthographic dioramas. Run in the project root using the Nix dev shell."""
from PIL import Image,ImageDraw
from math import sin,cos,pi,exp
from pathlib import Path
import sys

tree=Path.cwd().name.startswith("dynamic")
N=160
S=N*3
bg=Image.new("RGB",(S,S))
for j in range(S):
    for i in range(S):
        light=exp(-6*((i/S-.42)**2+(j/S-.38)**2))
        bg.putpixel((i,j),(int(11+14*light),int(18+38*light),int(39+39*light)))

grass=("b5ef53","6bc637","309442")
dirt=("b77646","965038","5e3340")
stone=("a5b7c8","697a91","424967")
wood=("ffa849","c87232","854033")
water=("51f4ff","11b3fc","1472de")
foam=("ffffff","c1ffff","73eaff")

def project(x,y,z):
    return (S*(.5+k*(c*x-s*y)),S*(origin+k*(pitch*(s*x+c*y)-rise*z)))

def face(points,color):
    draw.polygon([project(*p) for p in points],"#"+color)

def box(x,y,z,w,d,h,colors):
    a,b=x-w/2,x+w/2
    u,v=y-d/2,y+d/2
    t=z+h
    top,left,right=colors
    face([(a,v,z),(b,v,z),(b,v,t),(a,v,t)],left)
    face([(b,u,z),(b,v,z),(b,v,t),(b,u,t)],right)
    face([(a,u,t),(b,u,t),(b,v,t),(a,v,t)],top)

def star(x,y,r):
    draw.polygon([(S*(x+r*cos(a*pi/4)*(1 if a%2==0 else .25)),
                   S*(y+r*sin(a*pi/4)*(1 if a%2==0 else .25))) for a in range(8)],"#fff8be")

def oak(t):
    box(0,0,-.8,2.52,2.52,.46,dirt)
    box(0,0,-.34,2.55,2.55,.34,grass)
    box(-.23,.1,0,1.58,1.04,.012,("78bf34",)*3)
    for x,y,r in [(-.98,.32,.23),(.86,-.61,.27),(.96,.61,.16),(-.38,.96,.15)]:
        box(x,y,0,r,r,r*1.1,("ddff76","a0db25","6bbc35"))
    box(0,0,.01,.64,.64,.25,wood)
    box(0,0,.25,.48,.48,1.6,wood)
    for side in [-1,1]:
        box(.39*side,0,.89,.54,.25,.25,wood)
        box(.55*side,0,1.13,.24,.25,.57,wood)
    lime=("c2fb55","7cdd30","34ac40")
    mid=("9def4c","45c84e","199458")
    dark=("68de49","22ac57","11765b")
    for i,(x,y,z,w,d,h,color) in enumerate([
        (-.27,-.55,1.49,1.75,1.04,.83,dark),
        (.85,-.37,1.31,1.02,1.17,.79,mid),
        (-.78,.24,1.29,1.10,1.16,.83,mid),
        (.41,.41,1.45,1.38,1.09,.91,dark),
        (-.45,.03,2.03,1.42,1.51,.71,lime),
        (.59,-.13,2.02,.92,1.27,.65,mid),
        (.06,-.13,2.68,1.08,1.05,.48,lime)]):
        box(x+.075*z*sin(t+.2*z),y+.034*cos(t),z+.025*sin(2*t+i),w,d,h,color)
    for i in range(3):
        f=(t/(2*pi)+i/3)%1
        x=(-1 if i!=1 else 1)*(1.12+.31*sin(f*pi))+.12*cos(3*t+i)
        y=.64+.29*sin(t+2*i)
        z=2.43-2.33*f
        r=.19*sin(pi*f)**.6
        box(x,y,z,r,.74*r,.46*r,("fff789","ffca34","ee8434"))

def falls(t):
    for y,d,z in [(-1.05,1.3,1.38),(.1,1,.69),(1.05,.9,0)]:
        box(0,y,-.61,2.95,d,z+.61,stone)
        box(0,y,z,2.95,d,.09,water)
        for side in [-1,1]:
            x=side*1.02
            h=.28 if side<0 else .19
            box(x,y,z,.91,d,h,dirt)
            box(x,y,z+h,.92,d,.17,grass)
            if z or side<0:
                box(x,y-.15,z+h+.17,.39,.4,.29,("dbff67","91d42b","3aae3b"))
                box(x+.16,y+.11,z+h+.17,.22,.21,.16,midgreen)
            else:
                box(x+.08,y,z+h+.17,.39,.38,.28,stone)
        for i in range(4):
            f=(t/pi+i*.37)%1
            box((i-1.5)*.24,y+(f-.5)*d,z+.095,.085,.23*sin(pi*f),.012,foam)
    for j,(y,z,h) in enumerate([(-.4,.09+.69,.69),(.6,.09,.69),(1.5,-.52,.61)]):
        for i in range(7):
            x=(i-3)*.16
            color=("61f8ff",["10b8fa","33ddff","129bf1"][i%3],"1675de")
            box(x,y+.045,z,.162,.13,h,color)
            f=(2*t/(2*pi)+i*.34+j*.7)%1
            box(x,y+.119,z+(1-f)*(h-.22),.09,.025,.22,foam)
        if j<2:
            for i in range(8):
                f=(t/pi+i*.37+j*.7)%1
                r=.14+.043*cos(2*t+i)
                box((i-3.5)*.135,y+.16+f*.23,z+f*(1-f)*.46,r,r,r,foam)

midgreen=("a0ee58","4cb941","208448")
frames=[]
count=40
for n in range(count):
    t=n*2*pi/count
    canvas=bg.copy()
    draw=ImageDraw.Draw(canvas)
    angle=.58+.065*sin(t)
    c,s=cos(angle),sin(angle)
    pitch=.39 if tree else .48
    rise=(1-pitch*pitch)**.5
    k=.184 if tree else .204
    origin=(.674 if tree else .605)+.009*cos(t)
    (oak if tree else falls)(t)
    for i,(x,y) in enumerate([(.18,.24),(.83,.19),(.89,.42)]):
        star(x,y,.023*(.55+.45*cos(t*2+i*2)))
    frames.append(canvas.resize((N,N),Image.Resampling.LANCZOS))
sheet=Image.new("RGB",(N*4,N))
for i in range(4):sheet.paste(frames[i*10],(i*N,0))
sheet.save("build/preview.png")
palette=sheet.quantize(colors=128)
gif=[im.quantize(palette=palette,dither=Image.Dither.NONE) for im in frames]
gif[0].save("docs/icon.gif",save_all=True,append_images=gif[1:],duration=80,loop=0,disposal=1)
frames[0].save("src/main/resources/icon.png")
print(Path("docs/icon.gif").stat().st_size)
