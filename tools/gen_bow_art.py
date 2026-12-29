"""The forged bow and the Confluence bow, 32 px, drawn from code (after Codex's arsenal art, whose bows stood upright with
their arrows reversed: Minecraft holds a bow by its icon's diagonal). Run: python tools/gen_bow_art.py"""
import os
from math import sqrt
from PIL import Image, ImageChops, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/valiermagic/textures/items')
INK, GOLD, SKY, ICE, LILAC, SUN, EMBER = '#231A30', '#F5BF59', '#89DDFC', '#AEFFFC', '#A984FF', '#FFF9C1', '#FF7739'


def img():
    return Image.new('RGBA', (32, 32))


def col(c):
    return (c, c, c, 255) if isinstance(c, int) else c


def at(x, y):
    """Drawn upright, string to the left; turned so the arrow flies to the upper right."""
    u, v, s = x - 14.5, y - 15.5, 1.06 / sqrt(2)
    return round(15.5 + (u + v) * s), round(15.5 + (v - u) * s)


def pts(p):
    return [q for i in range(0, len(p), 2) for q in at(p[i], p[i + 1])]


def line(a, c, p, w=1):
    ImageDraw.Draw(a).line(pts(p), col(c), width=w)


def poly(a, c, p):
    ImageDraw.Draw(a).polygon(pts(p), col(c))


def jewel(a, x, y, r=2, c=230, d=116):
    x, y = at(x, y)
    g = ImageDraw.Draw(a)
    g.polygon([x - r, y, x, y - r, x + r, y, x, y + r], col(d))
    g.line([x - r + 1, y, x, y - r + 1, x + 1, y], col(c))
    g.point((x, y), col(255))


def flare(a, x, y):
    x, y = at(x, y)
    g = ImageDraw.Draw(a)
    g.line([x - 1, y, x + 1, y], col(SKY))
    g.line([x, y - 2, x, y + 2], col(SKY))
    g.point((x, y), col(255))


def solid(a, x, y):
    return 0 <= x < 32 and 0 <= y < 32 and a.getpixel((x, y))[3]


def over(*ims):
    a = img()
    for b in ims:
        a.alpha_composite(b)
    return a


def edge(a, c=31):
    b = img()
    for x in range(32):
        for y in range(32):
            if not solid(a, x, y) and any(solid(a, x + u, y + v) for u, v in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                ImageDraw.Draw(b).point((x, y), col(c))
    return over(b, a)


def facet(a):
    b = img()
    for x in range(32):
        for y in range(32):
            if solid(a, x, y):
                bright = not solid(a, x - 1, y) or not solid(a, x, y - 1)
                dim = not solid(a, x + 1, y) or not solid(a, x, y + 1)
                ImageDraw.Draw(b).point((x, y), col(247 if bright else 80 if dim else [178, 157, 162, 182, 207, 191, 174][(x + 2 * y) // 4 % 7]))
    return b


def tint(a, c):
    return ImageChops.multiply(a, Image.new('RGBA', a.size, c))


def save(k, a):
    a.save(os.path.join(OUT, k + '.png'), optimize=True)


def main():
    grip = img()
    poly(grip, 140, [16, 11, 20, 9, 22, 12, 22, 20, 20, 23, 16, 21])
    grip = facet(grip)
    for y in (13, 16, 19):
        line(grip, 234, [17, y, 21, y - 1])
    grip = edge(grip)
    save('forgecraft/bow_grip', grip)
    for i in range(4):
        limbs, string, arrow = img(), img(), img()
        x, y = 10 + i, 1 + i
        for down in (False, True):
            f = (lambda q: 31 - q) if down else (lambda q: q)
            line(limbs, 181, [x, f(y), x + 2, f(y + 3), 18, f(y + 3), 22, f(8 + i), 20, f(13)], 3)
            line(limbs, 245, [x, f(y), x + 2, f(y + 2), 18, f(y + 2), 22, f(8 + i)])
            line(limbs, 112, [x + 3, f(y + 4), 16, f(y + 5), 19, f(10 + i)])
            jewel(limbs, 21, f(10))
        suffix = '_pulling_%d' % (i - 1) if i else ''
        nock = x - 4 * i
        limbs = edge(limbs)
        line(string, '#DDEEFF', [x, y, nock, 15.5, x, 31 - y])
        string = edge(string, INK)
        save('forgecraft/bow_limbs' + suffix, limbs)
        save('forgecraft/bow_string' + suffix, string)
        if i:
            tip = 30 - i
            line(arrow, GOLD, [nock, 15.5, tip - 2, 15.5], 2)
            line(arrow, SUN, [nock, 15.5, tip - 2, 15.5])
            poly(arrow, LILAC, [nock, 15.5, nock, 13, nock + 4, 13, nock + 6, 15.5, nock + 4, 18, nock, 18])
            poly(arrow, SKY, [tip - 5, 12.5, tip + 1, 15.5, tip - 5, 18.5, tip - 3, 15.5])
            line(arrow, ICE, [tip - 3, 14.5, tip, 15.5])
            arrow = edge(arrow, INK)
            save('forgecraft/bow_arrow' + suffix, arrow)
        relic = over(tint(limbs, '#88CFFB'), tint(grip, GOLD), string, arrow)
        for q in (10, 21):
            jewel(relic, 21, q, 2, EMBER, '#8D392F')
        line(relic, GOLD, [22, 13, 25, 9, 25, 6], 2)
        line(relic, GOLD, [22, 18, 25, 22, 25, 25], 2)
        flare(relic, 25, 6)
        flare(relic, 25, 25)
        save('confluence/confluence_bow' + (suffix or '_standby'), relic)


if __name__ == '__main__':
    main()
