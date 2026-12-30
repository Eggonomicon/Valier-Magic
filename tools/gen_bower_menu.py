"""The Fairy Bower's menu sheets (original art, drawn here): gui/fairy/bower_light.png and bower_dark.png, 256 x 256.

The background is 216 x 221 at 0,0: cards for the parents, the offspring and the output, one for magic, brood and life, a
status line, and the player's inventory. GuiFaeBower and ContainerFaeBower have the same positions. Parts:
- 216,0 a slot; 234,0 the Electric Bower's bolt (18 x 18)
- 216,18 / 232,18 / 216,34 what goes in an empty slot: Heir, Sprite, shard (16 x 16)
- 216,50 / 226,50 left arrow, hovered; 216,65 / 226,65 right arrow, hovered (10 x 15)
- 236,50 / 242,50 / 248,50 status lamps, 5 x 5: working, waiting, stopped; 236,60 restless (10 x 10)
- 0,224 bars, 54 x 7 each: magic, brood, life, EU

Usage: python tools/gen_bower_menu.py
"""
import os
from PIL import Image, ImageDraw

HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures')
OUT = os.path.join(HERE, 'gui', 'fairy')
W, H = 216, 221
LOOKS = {
    'light': dict(panel='#c6c6c6', hi='#ffffff', sh='#555555', card='#b6b3bd', head='#a49db4', edge='#8a8496', lit='#dcd9e2', well='#8b8b8b', wd='#373737',
                  wl='#ffffff', gold='#a8752a', gold2='#d9a94f', ghost='#6f6b78', line='#a8a4b2', trough='#4a4654', tl='#d8d5de'),
    'dark': dict(panel='#30343e', hi='#626878', sh='#14161b', card='#272a34', head='#352f48', edge='#1a1c23', lit='#454b5a', well='#1c1e24', wd='#101116',
                 wl='#4e5462', gold='#8a6430', gold2='#c49a52', ghost='#3c404c', line='#23262e', trough='#14151a', tl='#454b5a'),
}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def make(name, c):
    c = {k: rgb(v) for k, v in c.items()}
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)

    def box(x, y, w, h, col):
        d.rectangle((x, y, x + w - 1, y + h - 1), fill=col)

    def slot(x, y, n=18):
        box(x, y, n, n, c['wl'])
        box(x, y, n - 1, n - 1, c['wd'])
        box(x + 1, y + 1, n - 2, n - 2, c['well'])

    def card(x, y, w, h, head=True):
        box(x, y, w, h, c['lit'])
        box(x, y, w - 1, h - 1, c['edge'])
        box(x + 1, y + 1, w - 2, h - 2, c['card'])
        if head:
            box(x + 1, y + 1, w - 2, 11, c['head'])
            box(x + 1, y + 12, w - 2, 1, c['gold'])
        for a, b in ((x, y), (x + w - 1, y), (x, y + h - 1), (x + w - 1, y + h - 1)):
            box(a, b, 1, 1, c['gold2'])

    # the panel, rounded as the game's
    box(0, 0, W, H, (0, 0, 0, 255))
    box(1, 1, W - 2, H - 2, c['sh'])
    box(1, 1, W - 4, H - 4, c['hi'])
    box(3, 3, W - 6, H - 6, c['panel'])
    for a, b in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):
        im.putpixel((a, b), (0, 0, 0, 0))
    box(7, 14, W - 14, 1, c['gold'])
    box(W // 2 - 2, 13, 4, 3, c['gold2'])
    # 1 parents, 2 offspring, 3 output
    card(7, 17, 56, 75)
    card(65, 17, 80, 75)
    card(147, 17, 62, 75)
    slot(26, 33)
    slot(26, 63)
    box(34, 54, 2, 6, c['gold'])
    box(32, 56, 6, 2, c['gold'])
    slot(87, 31, 36)
    box(88, 32, 34, 34, c['trough'])
    for i in range(5):  # a glow for the fairy to stand in
        box(90 + i * 3, 34 + i * 3, 30 - i * 6, 30 - i * 6, tuple(min(255, v + (i + 1) * k) for v, k in zip(c['trough'][:3], (7, 5, 11))) + (255,))
    for a, b in ((86, 30), (123, 30), (86, 67), (123, 67)):
        box(a, b, 1, 1, c['gold2'])
    for i in range(9):
        slot(151 + i % 3 * 18, 33 + i // 3 * 18)
    # magic, brood, life
    card(7, 94, 202, 28, False)
    for i in range(3):
        x = 35 + i * 58
        box(x - 1, 108, 56, 9, c['tl'])
        box(x - 1, 108, 55, 8, c['wd'])
        box(x, 109, 54, 7, c['trough'])
    # the status line
    box(7, 125, 202, 13, c['line'])
    box(7, 125, 1, 13, c['gold2'])
    # the inventory
    for i in range(27):
        slot(27 + i % 9 * 18, 141 + i // 9 * 18)
    for i in range(9):
        slot(27 + i * 18, 198)

    # ---- parts
    slot(216, 0)
    slot(234, 0)
    bolt = ['....##', '...##.', '..##..', '.####.', '...##.', '..##..', '.##...', '.#....']
    for y, r in enumerate(bolt):
        for x, ch in enumerate(r):
            if ch == '#':
                box(240 + x, 5 + y, 1, 1, rgb('#f0c040') if y < 4 else rgb('#d08a20'))

    def ghost(x, y, who):
        s = None
        for part in ('wings', 'body'):
            p = Image.open(os.path.join(HERE, 'items', 'fairy', 'portraits', who + '_' + part + '.png')).convert('RGBA')
            s = p if s is None else Image.alpha_composite(s, p)
        s = s.resize((16, 16), Image.BOX)
        g, w = c['ghost'], c['well']
        for yy in range(16):
            for xx in range(16):
                r, gg, b, al = s.getpixel((xx, yy))
                if al > 90:  # the portrait in greys of the slot
                    k = (r * 3 + gg * 6 + b) / 2550 - 0.5
                    im.putpixel((x + xx, y + yy), tuple(max(0, min(255, int((g[i] + w[i]) / 2 + k * 70))) for i in range(3)) + (255,))

    ghost(216, 18, 'meadow')
    ghost(232, 18, 'sylvan')
    # their marks: the Heir's diamond, the Sprite's sprout
    for x, y in ((217, 18), (216, 19), (217, 19), (218, 19), (217, 20)):
        im.putpixel((x + 1, y), rgb('#5fb8d8'))
    for x, y in ((233, 18), (235, 18), (234, 19), (234, 20), (232, 18)):
        im.putpixel((x + 1, y), rgb('#5aa84a'))
    shard = ['.......##.......', '......####......', '......####......', '.....######.....', '.....######.....', '....#######.....', '....########....', '....########....',
             '....########....', '....#######.....', '.....######.....', '.....#####......', '......####......', '......###.......', '.......#........']
    for y, r in enumerate(shard):
        for x, ch in enumerate(r):
            if ch == '#':
                im.putpixel((216 + x, 34 + y), c['ghost'])

    def arrow(x, y, right, hover):
        box(x, y, 10, 15, c['wd'])
        box(x + 1, y + 1, 8, 13, c['gold2'] if hover else c['head'])
        box(x + 1, y + 1, 8, 1, c['hi'])
        ink = rgb('#2a1c08') if hover else c['gold2'] if name == 'dark' else rgb('#3a3048')
        for i in range(4):
            for yy in range(-i, i + 1):
                im.putpixel((x + (6 - i if right else 3 + i), y + 7 + yy), ink)

    arrow(216, 50, False, False)
    arrow(226, 50, False, True)
    arrow(216, 65, True, False)
    arrow(226, 65, True, True)
    for x, a, b in ((236, '#3fae4a', '#9be89a'), (242, '#d89a20', '#ffe090'), (248, '#b83a30', '#f09080')):
        box(x, 50, 5, 5, rgb(a))
        box(x + 1, 51, 2, 2, rgb(b))
        for p in ((x, 50), (x + 4, 50), (x, 54), (x + 4, 54)):
            im.putpixel(p, (0, 0, 0, 0))
    for y, r in enumerate(['....##....', '....##....', '...#..#...', '...#..#...', '..#.##.#..', '..#.##.#..', '.#..##..#.', '.#......#.', '#...##...#', '##########']):
        for x, ch in enumerate(r):
            if ch == '#':
                im.putpixel((236 + x, 60 + y), rgb('#d86a20'))
    for i, (a, b, e) in enumerate((('#7a4fc0', '#b48af0', '#553090'), ('#c08a2c', '#f0c868', '#8a5e18'), ('#3f8f5a', '#7ccf90', '#2a663e'), ('#c04a2c', '#f08a60', '#8a3018'))):
        x = i * 54
        box(x, 224, 54, 7, rgb(a))
        box(x, 224, 54, 2, rgb(b))
        box(x, 230, 54, 1, rgb(e))
        for k in range(5, 54, 6):
            box(x + k, 225, 1, 5, rgb(e))
    im.save(os.path.join(OUT, 'bower_' + name + '.png'))


for n, look in LOOKS.items():
    make(n, look)
