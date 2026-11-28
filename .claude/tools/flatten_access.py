#!/usr/bin/env python3
"""Aplana la composición de Acceso (LOG-01.2) del Figma en una imagen.

El marco «Pantalla / Acceso · Android» (390 × 844 pt) va en capas: fondo #090909, isotipo rojo al 80 % con dos sombras
(radio 16 y 60, spread 4), la foto `acceso-pareja` en modo trama (SCREEN) en (-91, -135) 565 × 1013, la misma foto
recortada a la pareja encima (normal), un degradado arriba (0–160) y otro a negro abajo (324–844).

Uso (desde la raíz del repo; luego `cwebp -q 80 salida.png -o app/src/main/res/drawable-nodpi/im_access_photo.webp`):
  python3 .claude/tools/flatten_access.py assets-4.0/figma-imagenes/01-Splash-y-acceso \
      app/src/main/res/drawable/ic_brand_isotipo.xml salida.png 3
"""
import sys, re, numpy as np
from PIL import Image, ImageDraw, ImageFilter
SRC=sys.argv[1]; VEC=sys.argv[2]; OUT=sys.argv[3]; F=float(sys.argv[4])
W,H=390,844
w,h=int(round(W*F)),int(round(H*F))
def lin(c): return np.array([int(c[i:i+2],16) for i in (0,2,4)],float)/255
bg=np.ones((h,w,3))*lin('090909')
# --- S isotipo path
d=re.search(r'pathData="([^"]+)"',open(VEC).read()).group(1)
toks=re.findall(r'[MLCZz]|-?\d*\.?\d+',d)
pts=[];polys=[];i=0;cmd=None;cur=None
def num():
    global i; v=float(toks[i]); i+=1; return v
while i<len(toks):
    t=toks[i]
    if t in 'MLCZz': cmd=t; i+=1
    if cmd=='M':
        if pts: polys.append(pts)
        cur=(num(),num()); pts=[cur]; cmd='L'
    elif cmd=='L': cur=(num(),num()); pts.append(cur)
    elif cmd=='C':
        p1=(num(),num());p2=(num(),num());p3=(num(),num())
        for k in range(1,17):
            u=k/16; a=(1-u)**3; b=3*(1-u)**2*u; c=3*(1-u)*u*u; e=u**3
            pts.append((a*cur[0]+b*p1[0]+c*p2[0]+e*p3[0], a*cur[1]+b*p1[1]+c*p2[1]+e*p3[1]))
        cur=p3
    elif cmd in 'Zz': pass
if pts: polys.append(pts)
xs=[p[0] for q in polys for p in q]; ys=[p[1] for q in polys for p in q]
x0,x1,y0,y1=min(xs),max(xs),min(ys),max(ys)
SX,SY,SW,SH=15,118.8,360,392.4
SS=4
mask=Image.new('L',(w*SS,h*SS),0); dr=ImageDraw.Draw(mask)
for q in polys:
    dr.polygon([((SX+(x-x0)/(x1-x0)*SW)*F*SS,(SY+(y-y0)/(y1-y0)*SH)*F*SS) for x,y in q],fill=255)
mask=mask.resize((w,h),Image.LANCZOS)
m=np.asarray(mask,float)/255
red=lin('e00038')
# Figma shadow radius r ~ gaussian sigma r/2
def blur(img,r): return np.asarray(img.filter(ImageFilter.GaussianBlur(r)),float)/255
s1=blur(mask,16/2*F)*0.9
dil=mask.filter(ImageFilter.MaxFilter(int(4*F)*2+1))
s2=blur(dil,60/2*F)*0.6
# group: shadow2, shadow1, fill
ga=np.zeros((h,w)); 
for a in (s2,s1,m): ga=a+ga*(1-a)
ga*=0.8
bg=bg*(1-ga[...,None])+red*ga[...,None]
# --- photo (screen) and cutout (normal) at (-91,-135) 565x1013
PX,PY,PW,PH=-91,-135,565,1013
def place(path,mode):
    im=Image.open(path).convert(mode).resize((int(round(PW*F)),int(round(PH*F))),Image.LANCZOS)
    a=np.asarray(im,float)/255
    ox,oy=int(round(-PX*F)),int(round(-PY*F))
    return a[oy:oy+h, ox:ox+w]
ph=place(SRC+'/acceso-pareja.png','RGB')
bg=1-(1-bg)*(1-ph)
cut=place(SRC+'/acceso-pareja-recorte.png','RGBA')
al=cut[...,3:4]; bg=bg*(1-al)+cut[...,:3]*al
# --- gradients
yy=(np.arange(h)+0.5)/F
def grad(y0,hh,stops,col):
    t=np.clip((yy-y0)/hh,0,1); inside=(yy>=y0)&(yy<=y0+hh)
    ps=[s[0] for s in stops]; as_=[s[1] for s in stops]
    a=np.interp(t,ps,as_)*inside
    return a
a=grad(0,160,[(0,1),(0.55,0.85),(1,0)],None); bg=bg*(1-a[:,None,None])+lin('090909')*a[:,None,None]
a=grad(324,520,[(0,0),(1,0.88)],None); bg=bg*(1-a[:,None,None])
Image.fromarray((np.clip(bg,0,1)*255+0.5).astype('uint8')).save(OUT)
