"""Original pixel-placed Valier armour. Inputs: three armour JSON files only.
No images, font files, prior painters, or asset packs are loaded.
Run from the repository root: python -I tools/gen_armour_art.py
"""
import hashlib
import json
import math
import random
import sys
from pathlib import Path
from PIL import Image, ImageDraw

sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / 'src/main/resources/assets/valiermagic'
MODEL = ASSETS / 'models/forgecraft'
TEX = ASSETS / 'textures/models/armor/forgecraft'
ITEM = ASSETS / 'textures/items/forgecraft'
DOC = ROOT / 'docs/armour-171'
LAYERS = ('metal','cloth','trim','detail','glow')
LININGS = ('wool','ashen','bio','frost','heat','radio','electric')
ICON_LAYERS = ('plate','fittings','lining','shine')
CLEAR = (0,0,0,0)
IRON = (28,38,50,60,68,76,84,96,112,128)
CLOTH = (42,58,78,98,118,138,154,170,186,202)
LEATHER = ((27,18,19),(39,25,22),(52,34,26),(66,44,30),(84,59,38),(112,82,51))
SHADOW = ((7,6,10),(13,11,17),(22,18,27),(32,26,36))
GEM = ((28,18,45),(58,35,91),(96,61,133),(157,124,188))
EMBER = ((144,49,19),(200,79,25),(236,124,44))
PAPER = ((49,36,31),(93,70,47),(145,122,83),(186,165,121),(211,193,150))
# Original split-crown / hanging-lozenge sigil and hooked ember seals.
SIGIL = ('....#....','..#.#.#..','...###...','....#....','.#######.','..#...#..','...#.#...','....#....','....#....')
RUNE = ('..#..','.###.','#.#.#','..#..','.#.#.','..#..','..#..')
RUNE_SLIM = ('.#.','#.#','.#.','###','.#.','#.#','.#.')
MARKS = {
 'bio': ('..#.#..','.##.##.','..#.#..','...#...','##.#.##','.#####.','..#.#..'),
 'frost': ('#..#..#','.#.#.#.','..###..','#######','..###..','.#.#.#.','#..#..#'),
 'electric': ('....##.','...##..','..##...','.#####.','...##..','..##...','.##....')}
# Preview choices, not changes to runtime materials: plate, trim, cloth.
COLOURS = (
 ('CRIMSON STEEL GOLD',(198,205,218),(242,190,77),(178,33,48)),
 ('NAVY DAWNSTONE',(240,173,129),(241,184,107),(32,49,93)),
 ('BLACK SILVER',(198,205,218),(212,220,237),(30,29,35)),
 ('MOSS BRONZE',(181,123,65),(224,159,63),(76,95,36)),
 ('BLUE YELLOW WHITE',(58,84,255),(255,228,50),(255,255,255)),
 ('RED BLACK BLACK',(255,47,62),(31,29,33),(31,29,33)),
 ('BLACK ICE CYAN',(30,29,33),(125,209,255),(28,233,255)))
ALL_OUTPUT = {}


def data(im):
    return im.get_flattened_data() if hasattr(im,'get_flattened_data') else im.getdata()


def rgba(c):
    if isinstance(c,int):
        c = max(0,min(255,c))
        return c,c,c,255
    return tuple(c[:3])+(255,)


def nearest(v,ramp):
    return min(ramp,key=lambda n:abs(v-n))


def faces(p):
    u,v = p['uv']
    w,h,d = map(int,p['box'][3:])
    return {n:tuple(i*2 for i in r) for n,r in {
        'right':(u,v+d,d,h),'front':(u+d,v+d,w,h),
        'left':(u+d+w,v+d,d,h),'back':(u+2*d+w,v+d,w,h),
        'top':(u+d,v,w,d),'bottom':(u+d+w,v,w,d)}.items()}


class Layers:
    """Exclusive ownership, including decoration cut into the underlying masks."""
    def __init__(self,size,names=LAYERS):
        self.size,self.names = size,names
        self.images = {n:Image.new('RGBA',size,CLEAR) for n in names}
        self.px = {n:im.load() for n,im in self.images.items()}
        self.used = set()

    def put(self,layer,x,y,colour):
        assert 0 <= x < self.size[0] and 0 <= y < self.size[1],(x,y)
        for name in self.names:
            self.px[name][x,y] = rgba(colour) if name == layer else CLEAR
        self.used.add((x,y))

    def check(self,expected=None):
        for y in range(self.size[1]):
            for x in range(self.size[0]):
                count = sum(self.px[n][x,y][3] != 0 for n in self.names)
                assert count == int((x,y) in self.used),('ownership',x,y,count)
        if expected is not None:
            assert self.used == expected,('coverage',len(self.used),len(expected))


class Face:
    def __init__(self,sh,rect):
        self.sh = sh
        self.x,self.y,self.w,self.h = rect

    def put(self,layer,x,y,c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.sh.put(layer,self.x+x,self.y+y,c)

    def line(self,layer,x0,y0,x1,y1,c):
        dx,dy = abs(x1-x0),-abs(y1-y0)
        sx,sy = (1 if x0<x1 else -1),(1 if y0<y1 else -1)
        err = dx+dy
        while True:
            self.put(layer,x0,y0,c)
            if (x0,y0) == (x1,y1): break
            e = 2*err
            if e >= dy:
                err += dy
                x0 += sx
            if e <= dx:
                err += dx
                y0 += sy

    def glyph(self,glyph,layer,top=None):
        x0 = (self.w-len(glyph[0]))//2
        y0 = (self.h-len(glyph))//2 if top is None else top
        for y,row in enumerate(glyph):
            for x,c in enumerate(row):
                if c == '#':
                    tone = (214 if y < len(glyph)//2 else 182) if layer == 'trim' else EMBER[2 if y < 3 else 1]
                    self.put(layer,x0+x,y0+y,tone)

    def rivet(self,x,y):
        for dx,dy,g in ((0,0,232),(1,0,214),(0,1,198),(1,1,166)):
            self.put('trim',x+dx,y+dy,g)

    def gem(self):
        x,y = (self.w-4)//2,max(0,(self.h-4)//2)
        for dy in range(4):
            for dx in range(4):
                if dx in (0,3) or dy in (0,3):
                    self.put('trim',x+dx,y+dy,214 if dx == 0 or dy == 0 else 166)
                else:
                    self.put('detail',x+dx,y+dy,GEM[3 if dx == dy == 1 else 2 if dx == 1 else 1])


def paint_base(sheet_name,p,side,f,rng):
    material,name = p['layer'],p['name']
    direction = {'front':0,'right':-8,'left':-8,'back':-12,'top':18,'bottom':-22}[side]
    phase = rng.randrange(8)
    for y in range(f.h):
        for x in range(f.w):
            lit,dark = x == 0 or y == 0,x == f.w-1 or y == f.h-1
            if material == 'metal':
                g = nearest(72+direction,IRON)
                # Continuous faint grain, not scattered noise.
                if f.w >= 8 and f.h >= 6 and (x-y+phase)%9 in (0,1):
                    g += 3 if (x-y+phase)%9 == 0 else 1
                if lit: g = nearest(104+direction,IRON)
                elif dark: g = nearest(34+direction//2,IRON)
                elif (x == 1 or y == 1) and f.w >= 6 and f.h >= 6: g = nearest(86+direction,IRON)
                if name == 'knee_wing' and side in ('right','left') and x == y and 1 < y < f.h-1: g = 50
                f.put('metal',x,y,g)
            elif material == 'cloth':
                period = max(5,min(10,f.w//2+2))
                fold = (0,12,18,6,-12,-22,-12,0)[(x+phase)*8//period%8]
                g = nearest(162+direction+fold-y*28//max(1,f.h-1),CLOTH)
                if x in (0,f.w-1): g = nearest(g-32,CLOTH)
                if y >= f.h-2 and f.h >= 6: g = nearest(g-(20 if sheet_name == 'knight' else 12),CLOTH)
                if y == 0: g = nearest(g+12,CLOTH)
                if f.w > 5 and f.h > 7 and x == f.w-3 and y%4 != 0: g = nearest(g-14,CLOTH)
                f.put('cloth',x,y,g)
            elif material == 'trim':
                f.put('trim',x,y,232 if lit else 166 if dark else 214 if x < f.w//2 else 198)
            elif material == 'leather':
                i = 3 if x < f.w//2 else 2
                if side in ('back','bottom'): i -= 1
                if dark: i = 0
                elif lit: i = 3
                f.put('detail',x,y,LEATHER[i])
            else: raise AssertionError(material)
    if material == 'leather':
        row = 1 if f.h < 5 else f.h-2
        for x in range(1,f.w-1,3): f.put('detail',x,row,LEATHER[4])
        if name == 'pouch' and side in ('front','back','right','left'):
            f.line('detail',1,2,f.w-2,2,LEATHER[0])
            f.put('detail',f.w//2,1,LEATHER[5])
    if material == 'metal' and side not in ('top','bottom'):
        segmented = name in ('cheek_r','cheek_l','vambrace','vambrace_side','cuisse','greave','tasset_side','tasset_side2','fauld_back','sabaton_side','sabaton_flare','heel')
        if segmented and f.w >= 4:
            for y in range(4,f.h-2,4):
                f.line('metal',1,y,f.w-2,y,28)
                f.line('metal',1,y+1,f.w-2,y+1,96 if side == 'front' else 84)
    if material == 'cloth' and sheet_name == 'robed':
        hems = ('robe','hood_collar','hood_drape','mantle','mantle_back','bell','shoulder_drape','skirt_front','skirt_back','skirt_side','skirt_strip')
        if name in hems and side not in ('top','bottom'):
            f.line('trim',0,f.h-1,f.w-1,f.h-1,198 if side == 'front' else 182)
            if name == 'skirt_strip':
                f.line('trim',0,0,0,f.h-1,214)
                f.line('trim',f.w-1,0,f.w-1,f.h-1,182)
        if name == 'hat_brim' and side not in ('top','bottom'): f.line('trim',0,0,f.w-1,0,214)
        if name == 'hat_band' and side not in ('top','bottom'):
            f.line('trim',0,0,f.w-1,0,214)
            f.line('trim',0,f.h-1,f.w-1,f.h-1,182)


def decorate(sheet_name,p,side,f):
    n = p['name']
    if n == 'helm' and side == 'front':
        cx = f.w//2
        for y in range(2,f.h-2):
            f.put('trim',cx-1,y,214); f.put('trim',cx,y,182)
        for y in (2,f.h-4,f.h-3):
            f.put('trim',cx-2,y,214 if y == 2 else 198); f.put('trim',cx+1,y,182)
        for x in range(2,f.w-2):
            f.put('trim',x,4,232 if x < cx else 214); f.put('trim',x,5,182)
        for a,b in ((3,cx-3),(cx+2,f.w-4)):
            for y in (6,7): f.line('detail',a,y,b,y,SHADOW[0])
            f.put('glow',(a+b)//2,7,EMBER[1])
        for y in (10,12):
            for x in (3,5,f.w-6,f.w-4): f.put('detail',x,y,SHADOW[0])
    elif n == 'hood' and side == 'front':
        # No lower border: untinted opening continues through the bottom row.
        for y in range(2,f.h):
            inset = 3 if y == 2 else 2
            for x in range(inset,f.w-inset):
                edge = x in (inset,f.w-inset-1) or y == 2
                f.put('detail',x,y,SHADOW[1 if edge else 0])
        for y in range(3,f.h):
            f.put('cloth',1,y,58 if y < 8 else 42); f.put('cloth',f.w-2,y,42)
    elif n in ('lip_side','lip_side_l') and side == 'front':
        f.line('cloth',0,0,0,f.h-1,170); f.line('cloth',f.w-1,0,f.w-1,f.h-1,78)
    elif n in ('tabard','cape') and side == ('front' if n == 'tabard' else 'back'):
        f.glyph(SIGIL,'trim',top=max(2,min(6,f.h//4-2)))
    elif n == 'breast' and side == 'front': f.glyph(RUNE,'glow')
    elif n == 'skirt_strip' and side == 'front': f.glyph(RUNE_SLIM,'glow',top=max(2,f.h//2-4))
    elif n == 'mantle_back' and side == 'back':
        cx,cy = f.w//2,max(4,f.h//2-1)
        r = min(4,(f.w-4)//2)
        for i in range(r+1):
            for sign in (-1,1):
                f.put('trim',cx+sign*i,cy-r+i,214 if sign < 0 else 198)
                f.put('trim',cx+sign*i,cy+r-i,182)
        f.put('trim',cx,cy,214)
    elif n in ('brooch','hat_band') and side == 'front': f.gem()
    elif n == 'belt' and side == 'front':
        x0,y0 = (f.w-4)//2,max(0,(f.h-4)//2)
        for y in range(4):
            for x in range(4):
                f.put('trim' if x in (0,3) or y in (0,3) else 'detail',x0+x,y0+y,(214 if x == 0 or y == 0 else 166) if x in (0,3) or y in (0,3) else LEATHER[0])
        f.put('trim',x0+1,y0+1,198)
    if n in ('couter','knee','knee_wing') and side in (('front',) if n == 'knee' else ('right','left')):
        f.rivet(max(0,(f.w-2)//2),max(0,(f.h-2)//2))
    if n == 'strap' and side == 'front': f.rivet(f.w//2-1,0)
    if n in ('boss_r','boss_l','clasp_r','clasp_l') and f.w >= 3 and f.h >= 3:
        f.put('trim',1,1,232)
        if n.startswith('boss'): f.put('trim',f.w//2,f.h//2,166)


def unique_parts(models,sheet_name):
    out,seen = [],set()
    for model in models.values():
        if model['sheet'] != sheet_name: continue
        for p in model['parts']:
            key = tuple(p['uv']),tuple(p['box'][3:])
            if key not in seen:
                assert not p['mirror'],'Canonical part must precede its mirror'
                seen.add(key); out.append(p)
    return out


def lining_images(sheet_name,sh,parts):
    result = {}
    for lining in LININGS:
        im = sh.images['cloth'].copy()
        px = im.load()
        for p in parts:
            rng = random.Random(f'armour-171/{sheet_name}/{p["name"]}')
            for side,(x0,y0,w,h) in faces(p).items():
                vertical = side not in ('top','bottom')
                flecks = {(rng.randrange(w),rng.randrange(h)) for _ in range(max(1,w*h//55))}
                for y in range(h):
                    for x in range(w):
                        c = px[x0+x,y0+y]
                        if not c[3]: continue
                        g = c[0]
                        if lining == 'wool':
                            g += 4 if x%4 == 0 and y%4 in (0,1) else -2 if x%4 == 2 and y%4 == 2 else 0
                            if vertical and h >= 8 and y == h-4: g += 16 if x%4 < 2 else -12
                        elif lining == 'ashen':
                            if (x,y) in flecks: g += 38
                            if vertical and y >= h-3-(x//3)%2: g -= 34
                            if (x+2*y)%13 == 0: g -= 8
                        elif lining == 'bio':
                            if (x+y)%8 == 0 or (x-y)%8 == 0: g -= 24
                            elif (x+y)%8 == 1: g += 6
                        elif lining == 'frost':
                            if (x+y)%8 == 0 or (x-y)%8 == 0: g += 22
                            elif (x+y)%8 == 7: g -= 12
                        elif lining == 'heat':
                            g = 146+(g-146)//2+(18 if x%8 < 4 else -6)
                            if x%8 == 0: g += 30
                            if vertical and y%10 == 9: g -= 28
                        elif lining == 'radio':
                            if vertical and (y+abs(x-w//2))%10 < 4: g -= 46
                            elif vertical and (y+abs(x-w//2))%10 == 4: g += 10
                        elif lining == 'electric':
                            g = 136+(g-136)//2
                            if x in (1,w-2): g -= 18
                        px[x0+x,y0+y] = rgba(max(0,min(255,g)) if lining == 'wool' else nearest(g,CLOTH))
                if lining in MARKS and side in ('front','back') and w >= 12 and h >= 14:
                    for y,row in enumerate(MARKS[lining]):
                        for x,c in enumerate(row):
                            gx,gy = x0+(w-7)//2+x,y0+(h-7)//2+y
                            if c == '#' and px[gx,gy][3]: px[gx,gy] = rgba(58 if lining == 'bio' else 202 if lining == 'frost' else 186)
        assert im.getchannel('A').tobytes() == sh.images['cloth'].getchannel('A').tobytes()
        result[lining] = im
    return result


def build_sheet(sheet_name,models):
    parts = unique_parts(models,sheet_name)
    size = tuple(2*i for i in next(m['texture'] for m in models.values() if m['sheet'] == sheet_name))
    sh,expected = Layers(size),set()
    for p in parts:
        rng = random.Random(f'armour-171/{sheet_name}/{p["name"]}')
        for side,rect in faces(p).items():
            x0,y0,w,h = rect
            coverage = {(x,y) for y in range(y0,y0+h) for x in range(x0,x0+w)}
            assert not expected.intersection(coverage),('UV overlap',sheet_name,p['name'],side)
            expected.update(coverage)
            f = Face(sh,rect)
            paint_base(sheet_name,p,side,f,rng); decorate(sheet_name,p,side,f)
    sh.check(expected)
    return sh,lining_images(sheet_name,sh,parts),parts


def icon(cut,piece):
    """New 32px silhouettes; never a resampled source sprite."""
    sh = Layers((32,32),ICON_LAYERS)
    masks = {n:Image.new('1',(32,32),0) for n in ICON_LAYERS}
    def poly(layer,points): ImageDraw.Draw(masks[layer]).polygon(points,fill=1)
    def rect(layer,box): ImageDraw.Draw(masks[layer]).rectangle(box,fill=1)
    knight = cut == 'knight'
    if piece == 'helmet':
        if knight:
            poly('plate',[(7,5),(23,5),(25,7),(25,24),(22,27),(9,27),(6,24),(6,8)])
            rect('plate',(9,3,22,5))
            rect('plate',(4,11,6,23)); rect('plate',(25,11,27,23))
            rect('fittings',(14,8,16,23)); rect('fittings',(9,11,22,12))
            rect('fittings',(13,8,17,9)); rect('fittings',(13,22,17,23))
            rect('fittings',(4,12,5,13)); rect('fittings',(26,12,27,13))
        elif cut == 'robed':
            poly('lining',[(15,2),(19,3),(24,7),(27,15),(27,27),(22,29),(6,29),(4,26),(5,13),(9,6)])
            poly('plate',[(14,9),(18,9),(22,14),(23,26),(10,26),(10,15)])
            rect('fittings',(5,28,26,28))
        else:
            poly('lining',[(19,2),(23,3),(20,6),(20,9),(22,13),(24,19),(27,21),(29,23),(26,26),(5,26),(2,24),(4,22),(9,20),(11,13),(14,8)])
            rect('fittings',(10,19,24,20))
            poly('fittings',[(17,17),(19,16),(21,18),(19,20)])
            rect('plate',(18,17,19,18))
    elif piece == 'chestplate':
        poly('lining',[(12,5),(19,5),(23,8),(26,11),(27,22),(23,24),(21,18),(21,28),(10,28),(10,18),(7,24),(3,22),(5,10)])
        poly('plate',[(9,7),(13,9),(18,9),(22,7),(23,11),(21,20),(10,20),(8,11)])
        for y in ((6,9,12,15) if knight else (6,9,12)):
            poly('plate',[(4,y),(9,y-1),(10,y+2),(3,y+2)])
            poly('plate',[(22,y-1),(27,y),(28,y+2),(21,y+2)])
        if knight:
            rect('lining',(12,10,18,26))
            rect('fittings',(13,12,17,12)); rect('fittings',(15,10,15,15))
            poly('fittings',[(13,13),(15,15),(17,13),(15,17)])
        else:
            poly('lining',[(10,4),(14,7),(17,7),(21,4),(24,7),(21,10),(10,10),(7,7)])
            rect('fittings',(8,9,12,9)); rect('fittings',(19,9,23,9))
            poly('fittings',[(15,7),(17,9),(15,11),(13,9)])
            rect('plate',(15,8,15,9))
            rect('fittings',(11,27,20,27))
            rect('fittings',(4,22,7,22)); rect('fittings',(24,22,27,22))
        rect('plate',(9,20,22,22)); rect('fittings',(14,20,17,23)); rect('lining',(15,21,16,22))
    elif piece == 'leggings':
        if knight:
            poly('plate',[(6,4),(25,4),(25,13),(23,28),(18,28),(16,18),(14,28),(8,28),(6,13)])
            rect('lining',(12,7,19,24))
            poly('plate',[(6,7),(11,8),(12,15),(5,15)]); poly('plate',[(20,8),(25,7),(26,15),(19,15)])
            rect('fittings',(8,18,9,19)); rect('fittings',(22,18,23,19))
        else:
            poly('lining',[(8,3),(23,3),(24,13),(27,27),(18,28),(16,24),(14,28),(4,27),(7,13)])
            rect('plate',(7,25,12,29)); rect('plate',(20,25,25,29))
            rect('fittings',(5,26,13,26)); rect('fittings',(18,26,26,26))
            rect('fittings',(14,8,14,27)); rect('fittings',(18,8,18,27))
            rect('fittings',(15,14,17,14)); rect('fittings',(16,12,16,19)); rect('lining',(15,16,15,16))
        rect('plate',(7,4,24,6)); rect('fittings',(14,4,17,7)); rect('lining',(15,5,16,6))
    else:
        for offset in (0,14):
            poly('plate',[(5+offset,5),(12+offset,5),(12+offset,20),(13+offset,23),(12+offset,27),(2+offset,27),(2+offset,24),(5+offset,20)])
            rect('lining',(6+offset,7,11+offset,9)); rect('fittings',(9+offset,17,10+offset,18))
        if not knight:
            poly('plate',[(2,24),(1,26),(3,27),(10,27),(12,25)])
            poly('plate',[(16,24),(15,26),(17,27),(24,27),(26,25)])
    # Resolve geometry into exclusive layers and bevel each material shape.
    for n in ('plate','lining','fittings','shine'):
        mask = masks[n].load()
        for y in range(32):
            for x in range(32):
                if not mask[x,y]: continue
                # Cloth sleeves sit behind the shoulder plates. Only the
                # central tabard overlays the breastplate on the Knight.
                if n == 'lining' and piece == 'chestplate' and masks['plate'].getpixel((x,y)):
                    tabard = knight and 12 <= x <= 18 and 10 <= y <= 26
                    mantle = not knight and 7 <= x <= 24 and y <= 10
                    if not (tabard or mantle): continue
                up,left = y > 0 and mask[x,y-1],x > 0 and mask[x-1,y]
                down,right = y < 31 and mask[x,y+1],x < 31 and mask[x+1,y]
                if n == 'plate':
                    v = (104 if x < 15 else 84) if knight else (96 if x < 15 else 76)
                    if not up or not left: v = 142
                    elif not down or not right: v = 34
                elif n == 'lining':
                    v = nearest(172-y+(12 if x%7 < 3 else -12),CLOTH)
                    if not left or not right: v = 98
                    if not down: v = 78
                else: v = 232 if not up or not left else 166 if not down or not right else 198
                sh.put(n,x,y,v)
    f = Face(sh,(0,0,32,32))
    if piece == 'helmet' and knight:
        f.line('plate',9,14,12,14,14); f.line('plate',18,14,22,14,14)
        for y in (18,21):
            for x in (10,12,19,21): f.put('plate',x,y,22)
        for y in (16,20):
            f.line('plate',4,y,6,y,28); f.line('plate',25,y,27,y,28)
    elif piece == 'helmet' and cut == 'robed':
        for y in range(12,27):
            for x in range(12,22): f.put('plate',x,y,10 if x not in (12,21) else 18)
    if piece in ('boots','leggings'):
        for y in ((12,16,22) if piece == 'boots' else (11,16,23)):
            for a,b in (((5,12),(19,26)) if piece == 'boots' else ((7,11),(21,24))):
                for x in range(a,b+1):
                    if sh.px['plate'][x,y][3]:
                        f.put('plate',x,y,28)
                        if sh.px['plate'][x,y+1][3]: f.put('plate',x,y+1,112)
    if piece == 'chestplate':
        for y in (8,11,14):
            for a,b in ((3,8),(23,28)):
                for x in range(a,b):
                    if sh.px['plate'][x,y][3]: f.put('plate',x,y,38)
    shine = [(8,5),(11,3)] if piece == 'helmet' else [(5,6),(23,6)] if piece == 'chestplate' else [(7,4),(21,4)] if piece == 'leggings' else [(5,5),(19,5)]
    for x,y in shine:
        if (x,y) in sh.used: sh.put('shine',x,y,255)
    # The icon family uses a one-pixel dark silhouette keyline. The worn
    # plate sheets above retain bevels instead of this inventory-only edge.
    boundary = {}
    for x,y in tuple(sh.used):
        owner = next(n for n in sh.names if sh.px[n][x,y][3])
        for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
            q = x+dx,y+dy
            if 0 <= q[0] < 32 and 0 <= q[1] < 32 and q not in sh.used:
                boundary[q] = 'lining' if owner == 'lining' else 'plate'
    for (x,y),owner in boundary.items(): sh.put(owner,x,y,22)
    sh.check()
    return sh


def pattern_card(cut):
    im = Image.new('RGBA',(16,16),CLEAR)
    d = ImageDraw.Draw(im)
    d.polygon([(3,1),(12,1),(14,3),(14,14),(2,14),(2,2)],fill=rgba(PAPER[1]))
    d.polygon([(3,2),(11,2),(13,4),(13,13),(3,13)],fill=rgba(PAPER[3]))
    d.line([(3,2),(10,2)],fill=rgba(PAPER[4])); d.line([(3,3),(3,12)],fill=rgba(PAPER[4]))
    d.line([(11,2),(11,4),(13,4)],fill=rgba(PAPER[2]))
    paths = {
      'knight':[[(5,5),(10,5),(11,7),(11,11),(5,11),(5,5)],[(8,6),(8,10)],[(6,7),(10,7)]],
      'robed':[[(8,4),(11,7),(12,11),(4,11),(5,7),(8,4)],[(7,7),(6,10)],[(9,7),(10,10)]],
      'mage':[[(11,4),(8,5),(7,8),(5,10),(11,10),(10,8),(9,6),(11,4)],[(4,11),(12,11)]]}
    for path in paths[cut]: d.line(path,fill=rgba(PAPER[0]),width=1)
    d.point((12,12),fill=(143,38,48,255)); d.point((11,12),fill=(94,25,36,255))
    return im


def tint(im,c):
    out = Image.new('RGBA',im.size,CLEAR)
    out.putdata([tuple(v*c[i]//255 for i,v in enumerate(p[:3]))+(p[3],) for p in data(im)])
    return out


def composite(sh,colours,lining=None):
    _,metal,trim,cloth = colours
    out = Image.new('RGBA',sh.size,CLEAR)
    for name in sh.names:
        im = lining if name == 'cloth' and lining is not None else sh.images[name]
        colour = {'metal':metal,'plate':metal,'cloth':cloth,'lining':cloth,'trim':trim,'fittings':trim}.get(name)
        out.alpha_composite(tint(im,colour) if colour else im)
    return out


# Preview-only software rasterizer. All boxes come from the model JSONs.
def rotate(p,angles):
    x,y,z = p
    ax,ay,az = (math.radians(a) for a in angles)
    y,z = y*math.cos(ax)-z*math.sin(ax),y*math.sin(ax)+z*math.cos(ax)
    x,z = x*math.cos(ay)+z*math.sin(ay),-x*math.sin(ay)+z*math.cos(ay)
    return x*math.cos(az)-y*math.sin(az),x*math.sin(az)+y*math.cos(az),z


def render(model,texture,yaw=20,walking=False):
    width,height,scale = 112,174,3.4
    out = Image.new('RGBA',(width,height),CLEAR)
    pixels,tex = out.load(),texture.load()
    depths = [[float('inf')]*width for _ in range(height)]
    cy,sy = math.cos(math.radians(yaw)),math.sin(math.radians(yaw))
    cp,sp = math.cos(math.radians(12)),math.sin(math.radians(12))
    def parent_transform(v,parent):
        if parent in model['pivots']:
            pivot = model['pivots'][parent]
            a = (8 if pivot['swing'] == 'cape' else -8 if pivot['swing'] == 'front' else 8) if walking else 0
            v = rotate(v,(a,0,0))
            return parent_transform(tuple(v[i]+pivot['at'][i] for i in range(3)),pivot['parent'])
        offsets = {'head':(0,0,0),'body':(0,0,0),'right_arm':(-5,2,0),'left_arm':(5,2,0),'right_leg':(-1.9,12,0),'left_leg':(1.9,12,0)}
        if walking: v = rotate(v,({'right_arm':-20,'left_arm':20,'right_leg':25,'left_leg':-25}.get(parent,0),0,0))
        return tuple(v[i]+offsets[parent][i] for i in range(3))
    def project(v,p):
        pivot = p.get('pivot',(0,0,0))
        if 'rot' in p:
            v = rotate(tuple(v[i]-pivot[i] for i in range(3)),p['rot'])
            v = tuple(v[i]+pivot[i] for i in range(3))
        x,y,z = parent_transform(v,p['parent'])
        x,z = x*cy-z*sy,x*sy+z*cy
        return width/2+x*scale,70+(y*cp-z*sp)*scale,y*sp+z*cp
    def triangle(vertices,coords):
        (ax,ay,az),(bx,by,bz),(cx,cy0,cz) = vertices
        den = (by-cy0)*(ax-cx)+(cx-bx)*(ay-cy0)
        if abs(den) < 1e-8: return
        for y in range(max(0,math.floor(min(ay,by,cy0))),min(height,math.ceil(max(ay,by,cy0)))):
            for x in range(max(0,math.floor(min(ax,bx,cx))),min(width,math.ceil(max(ax,bx,cx)))):
                a = ((by-cy0)*(x+.5-cx)+(cx-bx)*(y+.5-cy0))/den
                b = ((cy0-ay)*(x+.5-cx)+(ax-cx)*(y+.5-cy0))/den
                c = 1-a-b
                if min(a,b,c) < -1e-7: continue
                z = a*az+b*bz+c*cz
                if z >= depths[y][x]: continue
                u = sum(k*t[0] for k,t in zip((a,b,c),coords))
                v = sum(k*t[1] for k,t in zip((a,b,c),coords))
                colour = tex[min(texture.width-1,max(0,int(u))),min(texture.height-1,max(0,int(v)))]
                if colour[3]: depths[y][x],pixels[x,y] = z,colour
    for p in model['parts']:
        x,y,z,w,h,d = p['box']
        e = p.get('inflate',0)
        x0,x1,y0,y1,z0,z1 = x-e,x+w+e,y-e,y+h+e,z-e,z+d+e
        quads = {
         'front':[(x0,y0,z0),(x1,y0,z0),(x1,y1,z0),(x0,y1,z0)],
         'back':[(x1,y0,z1),(x0,y0,z1),(x0,y1,z1),(x1,y1,z1)],
         'right':[(x0,y0,z1),(x0,y0,z0),(x0,y1,z0),(x0,y1,z1)],
         'left':[(x1,y0,z0),(x1,y0,z1),(x1,y1,z1),(x1,y1,z0)],
         'top':[(x0,y0,z1),(x1,y0,z1),(x1,y0,z0),(x0,y0,z0)],
         'bottom':[(x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1)]}
        rects = faces(p)
        for n,quad in quads.items():
            u,v,fw,fh = rects[n]
            coords = [(u,v),(u+fw-.001,v),(u+fw-.001,v+fh-.001),(u,v+fh-.001)]
            if p['mirror']: coords = [coords[1],coords[0],coords[3],coords[2]]
            vertices = [project(q,p) for q in quad]
            for indices in ((0,1,2),(0,2,3)):
                triangle([vertices[i] for i in indices],[coords[i] for i in indices])
    return out


# Original preview lettering: hand-placed 3x5 strokes, no font input.
LETTERS = {
 'A':'010/101/111/101/101','B':'110/101/110/101/110','C':'011/100/100/100/011',
 'D':'110/101/101/101/110','E':'111/100/110/100/111','F':'111/100/110/100/100',
 'G':'011/100/101/101/011','H':'101/101/111/101/101','I':'111/010/010/010/111',
 'J':'001/001/001/101/010','K':'101/101/110/101/101','L':'100/100/100/100/111',
 'M':'101/111/111/101/101','N':'101/111/111/111/101','O':'010/101/101/101/010',
 'P':'110/101/110/100/100','Q':'010/101/101/111/011','R':'110/101/110/101/101',
 'S':'011/100/010/001/110','T':'111/010/010/010/010','U':'101/101/101/101/111',
 'V':'101/101/101/101/010','W':'101/101/111/111/101','X':'101/101/010/101/101',
 'Y':'101/101/010/010/010','Z':'111/001/010/100/111','0':'111/101/101/101/111',
 '1':'010/110/010/010/111','2':'110/001/010/100/111','3':'110/001/010/001/110',
 '4':'101/101/111/001/001','5':'111/100/110/001/110','6':'011/100/110/101/010',
 '7':'111/001/010/010/010','8':'010/101/010/101/010','9':'010/101/011/001/110',
 '-':'000/000/111/000/000','/':'001/001/010/100/100'}


def label(im,xy,text,scale=2,colour=(194,190,177,255)):
    d = ImageDraw.Draw(im)
    x0,y0 = xy
    for i,c in enumerate(text.upper()):
        for y,row in enumerate(LETTERS.get(c,'000/000/000/000/000').split('/')):
            for x,p in enumerate(row):
                if p == '1':
                    xx,yy = x0+(i*4+x)*scale,y0+y*scale
                    d.rectangle((xx,yy,xx+scale-1,yy+scale-1),fill=colour)


def checker(im,box,step=12):
    d = ImageDraw.Draw(im)
    x0,y0,x1,y1 = box
    for y in range(y0,y1,step):
        for x in range(x0,x1,step):
            d.rectangle((x,y,min(x1-1,x+step-1),min(y1-1,y+step-1)),fill=(34,35,43,255) if ((x-x0)//step+(y-y0)//step)%2 else (41,42,50,255))


def make_preview(models,sheets,variants,icons,cards):
    out = Image.new('RGBA',(1536,3024),(19,20,27,255))
    label(out,(24,18),'VALIER MAGIC 171 / FORGED ARMOUR',3)
    label(out,(24,44),'JSON GEOMETRY / ORIGINAL PIXELS / NEAREST NEIGHBOUR',2)
    for row,colours in enumerate(COLOURS):
        y = 80+row*230
        label(out,(24,y),colours[0],2)
        for column,cut in enumerate(('knight','robed','mage')):
            x = 24+column*340
            label(out,(x,y+20),cut,2)
            texture = composite(sheets[models[cut]['sheet']],colours)
            for view,yaw in enumerate((18,88,162)):
                out.alpha_composite(render(models[cut],texture,yaw),(x+view*108,y+40))
        for j,sheet_name in enumerate(('knight','robed')):
            texture = composite(sheets[sheet_name],colours)
            target = texture if j == 0 else texture.resize((192,192),Image.Resampling.NEAREST)
            x = 1056+j*264
            label(out,(x,y+20),sheet_name+' UV',2)
            checker(out,(x,y+40,x+target.width,y+40+target.height),8)
            out.alpha_composite(target,(x,y+40))
    y = 1702
    label(out,(24,y),'SEVEN LININGS / CRIMSON STEEL GOLD',2)
    for i,lining in enumerate(LININGS):
        x = 24+i*158
        label(out,(x,y+22),lining,2)
        for k,cut in enumerate(('knight','robed')):
            name = models[cut]['sheet']
            texture = composite(sheets[name],COLOURS[0],variants[name][lining])
            out.alpha_composite(render(models[cut],texture,18),(x-8,y+40+k*174))
    label(out,(1164,y+22),'WALK',2)
    for k,cut in enumerate(('knight','robed','mage')):
        fig = render(models[cut],composite(sheets[models[cut]['sheet']],COLOURS[0]),25,True)
        out.alpha_composite(fig,(1158+k*118,y+52+k*42))
    y = 2114
    label(out,(24,y),'ITEMS / 1X AND 8X / SMALL SWATCH IS 16 PIXELS',2)
    for cut_index,cut in enumerate(('knight','robed','mage')):
        x0 = 24+cut_index*504
        label(out,(x0,y+22),cut,2)
        for i,piece in enumerate(('helmet','chestplate','leggings','boots')):
            x,y0 = x0+(i%2)*248,y+48+(i//2)*324
            checker(out,(x-8,y0,x+248,y0+256))
            im = composite(icons[cut,piece],COLOURS[0])
            out.alpha_composite(im.resize((256,256),Image.Resampling.NEAREST),(x-8,y0))
            out.alpha_composite(im,(x,y0+264))
            out.alpha_composite(im.resize((16,16),Image.Resampling.NEAREST),(x+44,y0+272))
            label(out,(x+74,y0+272),piece,1)
        card = cards[cut]
        label(out,(x0,2850),cut+' CUT',2)
        out.alpha_composite(card,(x0,2874))
        out.alpha_composite(card.resize((128,128),Image.Resampling.NEAREST),(x0+48,2868))
    return out


def save(im,path):
    assert im.mode == 'RGBA'
    assert {p[3] for p in data(im)} <= {0,255},path
    path.parent.mkdir(parents=True,exist_ok=True)
    im.save(path)
    ALL_OUTPUT[path.relative_to(ROOT).as_posix()] = im


def validate_outputs(sheets,variants,icons,cards):
    for name,sh in sheets.items():
        assert sh.size == ((256,128) if name == 'knight' else (256,256))
        for n in ('metal','cloth','trim'):
            assert all(p[0] == p[1] == p[2] for p in data(sh.images[n]) if p[3])
        for im in variants[name].values():
            assert im.getchannel('A').tobytes() == sh.images['cloth'].getchannel('A').tobytes()
            assert all(p[0] == p[1] == p[2] for p in data(im) if p[3])
    for sh in icons.values():
        assert sh.size == (32,32)
        for n,im in sh.images.items():
            assert all(p[0] == p[1] == p[2] and (n != 'shine' or p[0] == 255) for p in data(im) if p[3])
    assert all(im.size == (16,16) for im in cards.values())


def write_notes(models,sheets,variants,icons,parts):
    def hexes(images):
        rgb = sorted({p[:3] for im in images for p in data(im) if p[3]},key=lambda c:(sum(c),c))
        return ', '.join('#%02X%02X%02X'%c for c in rgb)
    text = ['# Valier forged armour 1.7.1 - art notes','',
      'Original code-placed pixels by Codex, 2026-12-04. Run `python -I tools/gen_armour_art.py` from the repository root.',
      'The generator reads only the three model JSONs. It loads no images, font files, other painters or asset packs. Geometry, UVs, fixed rotations and the shared Robed/Mage sheet are unchanged.','',
      '## Construction','',
      '- Knight: dark iron fields, one-pixel lit top/left bevels and dark bottom/right bevels, an inner shoulder on broad surfaces, faint continuous diagonal grain. Cheeks, vambraces, cuisses, greaves, outer tassets and boot side plates have recessed seams and a lit lower lip wherever face height allows. Thin side returns receive the same bevel rules.',
      '- Knight cloth: stepped value folds, a recessed seam and darkened lower hem. The split-crown/hanging-lozenge sigil is the explicit original SIGIL stencil. Fittings are restricted to visor cross, bosses, clasps, sigils, buckle, rivets and studs. No gold border on Knight cloth.',
      '- Robed: a cloth return darkens into the untinted, open-bottom cowl shadow. Mantle, skirts and bell sleeves have folds and a single physical pixel of hem trim. Breastplate, raised rims, three shoulder lames, segmented greaves and boot side plates use the same iron bevels. The rear drape has a small fitted diamond.',
      '- Mage: value-folded stepped crown, thin brim edge, fitted band and recessed violet gem. Body icons intentionally match Robed because the cuts share that body geometry.',
      '- Leather: six fixed dark browns, recessed pouch flap and regular stitches. Violet gems remain on detail. Only two visor ember glints and two thin original rune seals use glow.',
      '- Linings: wool has an interrupted weave and embroidered hem; ashen has a scalloped charred hem and box-seeded ash flecks; bio has sealed quilting and an original trefoil; frost has diamond stitches and a frost seal; heat has bounded foil panels; radio has broad upward chevrons; electric has smooth reduced-contrast folds and a forked bolt. All preserve the exact base cloth mask.',
      '- Items: twelve new 32px silhouettes defined with integer polygons and explicit pixels, shaded into disjoint plate/fittings/lining/white-shine layers. Inventory silhouettes have a one-pixel dark keyline; shoulder plates occlude their cloth sleeves. Closed helm, open cowl and broad bent hat are distinct at 16px. Three 16px parchment construction cards are separately inked.',
      '- Preview: orthographic software rasterization from the JSON boxes, inflates, fixed rotations, mirrored limbs and named pivots, plus approximate walking limb rotations. Armour alone is shown without a player skin. This is an art inspection, not an in-game screenshot. Scaling uses nearest neighbour. Preview letters are original 3x5 strokes, with no font input.','',
      '## Preview order','',
      'Seven rows: crimson/steel/gold; navy/Dawnstone; black/silver; moss/bronze; blue plate/yellow trim/white cloth; red plate/black trim/black cloth; black plate/light blue trim/cyan cloth. Each has Knight, Robed and Mage at front, side and rear angles, then the two tinted UV sheets. Below: all seven linings and walking poses, then all icons at 1x and 8x, a 16px check swatch and the cut cards.',
      'Robed UV is reduced in this overview for fit; all game sheets are full resolution. Sample tint RGBs are preview choices and do not edit runtime material definitions.','',
      '## Palette - every opaque game-art RGB value','']
    for n in LAYERS: text += [f'- Worn {n}: '+hexes([s.images[n] for s in sheets.values()])]
    for lining in LININGS: text += [f'- Cloth {lining}: '+hexes([variants[s][lining] for s in variants])]
    for n in ICON_LAYERS: text += [f'- Item {n}: '+hexes([s.images[n] for s in icons.values()])]
    text += ['- Pattern parchment, ink and thread: '+hexes([im for p,im in ALL_OUTPUT.items() if '/armour_cut_' in p]),
      '- Preview tints: '+'; '.join(n+': '+', '.join('#%02X%02X%02X'%c for c in (m,t,f)) for n,m,t,f in COLOURS),'',
      '## Validation','']
    for s in sheets:
        count = len(sheets[s].used)
        glow = sum(bool(p[3]) for p in data(sheets[s].images['glow']))
        text += [f'- {s}: {len(parts[s])} canonical UV boxes, {len(parts[s])*6} faces, {count} occupied pixels, {glow} glow pixels ({100*glow/count:.3f}%). Every face pixel has exactly one owner; unused UVs remain transparent.']
    text += ['- All 75 game PNGs are RGBA with hard alpha. Worn masks are 256x128 or 256x256, item layers 32x32, cut cards 16x16. Metal, cloth, linings, trim and the first three icon layers are strictly greyscale. Shine is white.',
      '- Every lining alpha mask is byte-identical to base cloth. All base layer sets and icon layer sets have zero overlapping opaque pixels.',
      '- The script asserts UV union equality, layer exclusivity, dimensions, greyscale and alpha. Companion model-generator JSON stability is verified separately after generation.','',
      '## Quality checklist','',
      '- Reads at 16 px: pass - helm, cowl and hat retain distinct silhouettes; layered shoulders and skirt panels remain readable in the item check swatches.',
      '- Dark iron: pass - plate fields around 50-100, with higher values confined to thin bevels and item highlights.',
      '- Bevelled plate edges and side plates: pass - every metal face has lit top/left and dark bottom/right, including narrow returns; segmented outer faces have recessed seams and a lit lip.',
      '- Gold only as accents: pass - no plate perimeter trim; robes use one-pixel hems and Knight cloth edges darken.',
      '- Metal/cloth/trim distinct: pass - plate fields, directional folds and light fittings use separate neutral masks.',
      '- Reads under any dye from black to bright: pass - seven preview rows exercise the three channels, including near-black plating and black fittings/cloth. Near-black dye deliberately suppresses fine detail, while mask bevel values remain separate.',
      '- Fixed colours only on detail and glow: pass - leather, shadow, visor recesses and violet gems are on detail; sparse ember seals and eye glints on glow.',
      '- Hood opening dark: pass - untinted deep shadow reaches the bottom edge; no lower border closes it.',
      '- Each pixel on one layer: pass - exclusive writes, checked on every base sheet and icon layer set.',
      '- Every face filled: pass - exact equality of JSON face coverage and the layer union, including Mage-only hat UVs.','',
      '## Omissions and geometry requests','',
      'Nothing omitted. No box or UV changes requested. 75 game PNGs plus the inspection preview. No Java, language, other generator, build, or provenance file is edited.','',
      '## Input JSON SHA256','']
    for cut in models:
        text += [f'- armour_{cut}.json: `{hashlib.sha256((MODEL/f"armour_{cut}.json").read_bytes()).hexdigest()}`']
    (DOC/'ART-NOTES.md').write_text('\n'.join(text)+'\n',encoding='utf-8')


def main():
    models = {cut:json.loads((MODEL/f'armour_{cut}.json').read_text(encoding='utf-8')) for cut in ('knight','robed','mage')}
    sheets,variants,parts,icons,cards = {},{},{},{},{}
    for name in ('knight','robed'):
        sheets[name],variants[name],parts[name] = build_sheet(name,models)
    for cut in models:
        for piece in ('helmet','chestplate','leggings','boots'): icons[cut,piece] = icon(cut,piece)
        cards[cut] = pattern_card(cut)
    validate_outputs(sheets,variants,icons,cards)
    for name,sh in sheets.items():
        for layer,im in sh.images.items(): save(im,TEX/f'{name}_{layer}.png')
        for lining,im in variants[name].items(): save(im,TEX/f'{name}_cloth_{lining}.png')
    for (cut,piece),sh in icons.items():
        for layer,im in sh.images.items(): save(im,ITEM/f'armour_{piece}_{cut}_{layer}.png')
    for cut,im in cards.items(): save(im,ITEM/f'armour_cut_{cut}.png')
    assert len(ALL_OUTPUT) == 75
    save(make_preview(models,sheets,variants,icons,cards),DOC/'final-preview.png')
    write_notes(models,sheets,variants,icons,parts)
    print('PASS: 75 game PNGs, exact face coverage, disjoint layers, hard alpha, grey masks, 14 lining variants.')
    print('Wrote docs/armour-171/final-preview.png and ART-NOTES.md; models read only.')


if __name__ == '__main__':
    main()
