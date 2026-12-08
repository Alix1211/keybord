#!/usr/bin/env python3
"""Build deterministic 2x transparent caps and hit raster from R13.3 concentric fan polygons."""
import json, math, re, struct, zlib
from pathlib import Path
root=Path('app/src/main/assets')
raw=json.loads((root/'thumb_r13.json').read_text(encoding='utf-8'))
W,H=750,642
hits=bytearray(W*H)
shapes=[]
bounds=[]
for i,k in enumerate(raw,1):
    pts=[(float(x),float(y)-238) for x,y in re.findall(r'(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)',k['path'])]
    assert len(pts)>=3
    shapes.append(dict(id=k['id'],x=k['x'],y=k['y']-238,points=pts))
    lo=min(y for x,y in pts);hi=max(y for x,y in pts)
    bounds.append((lo,hi,int(k['id'].split('-')[0])>=4))
    for iy in range(max(0,math.floor(lo*2)),min(H,math.ceil(hi*2))):
        y=(iy+.5)/2
        xs=sorted(a[0]+(y-a[1])*(b[0]-a[0])/(b[1]-a[1]) for a,b in zip(pts,pts[1:]+pts[:1]) if (a[1]>y)!=(b[1]>y))
        for l,r in zip(xs[::2],xs[1::2]):
            start=max(0,math.ceil(l*2-.5));end=min(W,math.ceil(r*2-.5))
            if end>start:
                pos=iy*W+start
                assert not any(hits[pos:pos+end-start]), ('overlap',k['id'],iy)
                hits[pos:pos+end-start]=bytes([i])*(end-start)
assert len(raw)==46 and set(hits)==set(range(47))
(root/'fan_r132_hit.bin').write_bytes(hits)
(root/'fan_r132_shapes.json').write_text(json.dumps(shapes,separators=(',',':')),encoding='utf-8')
# Merge small internal key gaps for the window's touch envelope. Actual key hits use the exact raster above.
bands=[]
for y in range(0,H,8):
    xs=[x for x in range(W) if any(hits[yy*W+x] for yy in range(y,min(y+8,H)))]
    if not xs: continue
    start=prev=xs[0]
    for x in xs[1:]:
        if x-prev>16:
            bands.append([start/2,y/2,(prev+1)/2,min(y+8,H)/2]);start=x
        prev=x
    bands.append([start/2,y/2,(prev+1)/2,min(y+8,H)/2])
(root/'fan_r132_outline.json').write_text(json.dumps(bands,separators=(',',':')),encoding='utf-8')
def chunk(tag,data):
    return struct.pack('>I',len(data))+tag+data+struct.pack('>I',zlib.crc32(tag+data)&0xffffffff)
def render(light):
    buf=bytearray()
    for y in range(H):
        buf.append(0)
        for x in range(W):
            at=y*W+x;v=hits[at]
            if not v:
                buf.extend((0,0,0,0));continue
            lo,hi,func=bounds[v-1];t=max(0,min(1,((y+.5)/2-lo)/max(.01,hi-lo)))
            if light:
                a,b=((203,214,216),(181,197,199)) if func else ((255,255,255),(228,233,233))
                edge=(129,148,154)
            else:
                a,b=((81,67,106),(40,33,55)) if func else ((69,64,82),(24,23,34))
                edge=(167,138,203)
            border=x==0 or x==W-1 or y==0 or y==H-1 or hits[at-1]!=v or hits[at+1]!=v or hits[at-W]!=v or hits[at+W]!=v
            rgb=edge if border else tuple(round(aa+(bb-aa)*t) for aa,bb in zip(a,b))
            buf.extend((*rgb,255))
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',W,H,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(buf,9))+chunk(b'IEND',b'')
for theme in ('dark','light'):
    (root/f'fan_r132_{theme}.png').write_bytes(render(theme=='light'))
print('Fan assets: 46 validated shapes, 2x pixel hit map and two transparent cap atlases.')
