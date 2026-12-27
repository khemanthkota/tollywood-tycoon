"""Draw the original palace pictures of Cinema Mystery: python3 tools/draw_mystery_palace.py (needs cairocffi, numpy, opencv-python)"""
from pathlib import Path
import math
import random
import cairocffi as cairo
import cv2
import numpy as np

W, H = 1280, 720
OUT = Path(__file__).resolve().parents[1] / "app/src/main/assets/images/mystery/silent-mirror"
NIGHT = dict(sky=["#050a24", "#16245c", "#3a3f8f"], wall=["#1b1440", "#0d0a24"], stone="#2c2260", edge="#6f5bb0", floor=["#241b52", "#0c0820"], tile="#33276e", light="#ffd98a", orb="#f4f1ff", glow=(.75, .8, 1), glass=["#31408f", "#0e1438"], frame="#c9973f", dark=.0)
DAWN = dict(sky=["#5d3a78", "#e0785a", "#ffd79a"], wall=["#5a3560", "#2c1a3c"], stone="#7a4a72", edge="#f0b487", floor=["#6b4060", "#2a1730"], tile="#8a5670", light="#fff0c0", orb="#fff4d0", glow=(1, .85, .6), glass=["#c98a86", "#5b3c66"], frame="#e7b765", dark=.0)


def rgb(h, a=1):
    return tuple(int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)) + (a,)


def fill(c, colors, x0, y0, x1, y1):
    g = cairo.LinearGradient(x0, y0, x1, y1)
    for i, h in enumerate(colors):
        g.add_color_stop_rgba(i / (len(colors) - 1), *rgb(h))
    c.set_source(g)
    c.fill_preserve()


def arch(c, x, y, w, h, lobes=5):
    """A palace arch with a scalloped top."""
    c.new_path(); c.move_to(x, y + h); c.line_to(x, y + w * .55)
    cx, cy, r = x + w / 2, y + w * .55, w / 2
    points = [(cx - r * math.cos(math.pi * i / lobes), cy - r * 1.05 * math.sin(math.pi * i / lobes)) for i in range(lobes + 1)]
    for (ax, ay), (bx, by) in zip(points, points[1:]):
        mx, my = (ax + bx) / 2, (ay + by) / 2
        k = 1.22
        c.curve_to(cx + (ax - cx) * k * .98, cy + (ay - cy) * k, cx + (bx - cx) * k * .98, cy + (by - cy) * k, bx, by)
    c.line_to(x + w, y + h); c.close_path()


def glow(c, x, y, r, color, a):
    g = cairo.RadialGradient(x, y, 0, x, y, r)
    g.add_color_stop_rgba(0, *color, a); g.add_color_stop_rgba(1, *color, 0)
    c.set_source(g); c.arc(x, y, r, 0, 7); c.fill()


def scene(p, dawn):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, W, H); c = cairo.Context(s); rnd = random.Random(4)
    c.rectangle(0, 0, W, H); fill(c, p["wall"], 0, 0, 0, H); c.new_path()
    # sky behind three arches
    arches = [(120, 150, 210, 360), (440, 70, 400, 450), (950, 150, 210, 360)]
    for x, y, w, h in arches:
        c.save(); arch(c, x, y, w, h); c.clip_preserve(); fill(c, p["sky"], 0, y, 0, y + h); c.new_path()
        if not dawn:
            for _ in range(60):
                c.set_source_rgba(1, 1, 1, rnd.uniform(.3, .95)); c.arc(rnd.uniform(x, x + w), rnd.uniform(y, y + h * .7), rnd.uniform(.6, 1.8), 0, 7); c.fill()
        if w > 300:
            ox, oy = (640, 330) if dawn else (690, 210)
            glow(c, ox, oy, 230, p["glow"], .55); c.set_source_rgba(*rgb(p["orb"])); c.arc(ox, oy, 62 if dawn else 54, 0, 7); c.fill()
            if not dawn:
                c.set_source_rgba(.78, .8, .93, .5)
                for a, b, r in ((-18, -12, 11), (16, 8, 15), (-6, 22, 7)): c.arc(ox + a, oy + b, r, 0, 7); c.fill()
        # far domes
        c.set_source_rgba(*rgb(p["wall"][0], .92)); base = y + h
        for dx, dw, dh in ((.12, .2, 95), (.42, .3, 140), (.82, .2, 105)):
            mx = x + w * dx; r = w * dw / 2
            c.rectangle(mx - r, base - dh, 2 * r, dh); c.fill(); c.save(); c.translate(mx, base - dh); c.scale(1, 1.15); c.arc(0, 0, r, math.pi, 0); c.fill(); c.restore()
            c.move_to(mx - 3, base - dh - r * 1.1); c.line_to(mx, base - dh - r * 1.15 - 26); c.line_to(mx + 3, base - dh - r * 1.1); c.fill()
        c.restore()
        arch(c, x, y, w, h); c.set_source_rgba(*rgb(p["frame"])); c.set_line_width(9); c.stroke_preserve(); c.set_source_rgba(*rgb(p["edge"])); c.set_line_width(3); c.stroke()
    # pillars
    for x in (56, 372, 866, 1184):
        c.rectangle(x, 60, 42, 470); fill(c, [p["edge"], p["stone"], p["wall"][1]], x, 0, x + 42, 0); c.new_path()
        for y, w in ((60, 66), (505, 70)): c.rectangle(x + 21 - w / 2, y, w, 26); c.set_source_rgba(*rgb(p["frame"])); c.fill()
    # frieze
    for i in range(33):
        c.set_source_rgba(*rgb(p["frame"], .9)); c.arc(i * 40, 30, 15, 0, math.pi); c.fill()
    c.rectangle(0, 0, W, 30); c.set_source_rgba(*rgb(p["stone"])); c.fill()
    # floor in perspective
    c.rectangle(0, 530, W, 190); fill(c, p["floor"], 0, 530, 0, H); c.new_path()
    rows = [530, 546, 569, 602, 650, 720]
    for r in range(5):
        for k in range(-12, 13):
            if (r + k) % 2: continue
            def px(col, y): return 640 + col * (46 + (y - 530) * .62)
            c.move_to(px(k, rows[r]), rows[r]); c.line_to(px(k + 1, rows[r]), rows[r]); c.line_to(px(k + 1, rows[r + 1]), rows[r + 1]); c.line_to(px(k, rows[r + 1]), rows[r + 1]); c.close_path()
            c.set_source_rgba(*rgb(p["tile"], .75)); c.fill()
    # the standing mirror: guests in the room, one shape missing in the glass
    for mx, mirrored in ((250, True), (1030, True)):
        c.save(); c.translate(mx, 0)
        c.save(); c.translate(0, 455); c.scale(1, 1.62); c.arc(0, 0, 74, 0, 7); c.restore(); c.set_source_rgba(*rgb(p["frame"])); c.fill()
        c.save(); c.translate(0, 455); c.scale(1, 1.68); c.arc(0, 0, 62, 0, 7); c.restore(); fill(c, p["glass"], -60, 350, 60, 560); c.new_path()
        c.save(); c.translate(0, 455); c.scale(1, 1.68); c.arc(0, 0, 62, 0, 7); c.restore(); c.clip()
        c.set_source_rgba(1, 1, 1, .16); c.move_to(-70, 520); c.line_to(20, 340); c.line_to(48, 340); c.line_to(-42, 560); c.fill()
        if mirrored and mx > 640:
            c.set_source_rgba(0, 0, .08, .5); c.arc(-4, 455, 15, 0, 7); c.fill(); c.move_to(-34, 570); c.curve_to(-34, 470, 26, 470, 26, 570); c.fill()
        c.restore()
        for sx in (-1, 1): c.move_to(mx + sx * 40, 556); c.line_to(mx + sx * 64, 606); c.line_to(mx + sx * 50, 606); c.line_to(mx + sx * 26, 560); c.set_source_rgba(*rgb(p["frame"])); c.fill()
        c.set_source_rgba(*rgb(p["frame"])); c.arc(mx, 330, 12, 0, 7); c.fill()
    # candles
    for x, y, h, k in ((150, 640, 62, 1), (392, 618, 44, .8), (888, 618, 44, .8), (1130, 640, 62, 1), (470, 690, 70, 1.15), (812, 690, 70, 1.15)):
        w = 13 * k; c.rectangle(x - w / 2, y - h, w, h); c.set_source_rgba(.95, .9, .8, 1); c.fill()
        c.save(); c.translate(x, y); c.scale(1, .3); c.arc(0, 0, 22 * k, 0, 7); c.restore(); c.set_source_rgba(*rgb(p["frame"])); c.fill()
        if dawn:
            c.set_source_rgba(1, 1, 1, .25); c.set_line_width(3); c.move_to(x, y - h - 4); c.curve_to(x - 14, y - h - 26, x + 14, y - h - 40, x - 4, y - h - 66); c.stroke()
        else:
            glow(c, x, y - h - 12, 90 * k, (1, .7, .3), .6); c.move_to(x, y - h - 32 * k); c.curve_to(x + 11 * k, y - h - 12, x + 7 * k, y - h, x, y - h); c.curve_to(x - 7 * k, y - h, x - 11 * k, y - h - 12, x, y - h - 32 * k); c.set_source_rgba(*rgb(p["light"])); c.fill()
    s.flush(); img = np.frombuffer(bytes(s.get_data()), np.uint8).reshape(H, W, 4)[:, :, :3].copy()
    yy, xx = np.mgrid[0:H, 0:W]; shade = 1 - .5 * np.clip(((xx - 640) / 820) ** 2 + ((yy - 330) / 560) ** 2, 0, 1)
    grain = np.random.default_rng(1).normal(0, 2.2, (H, W, 1))
    return np.clip(img * shade[..., None] + grain, 0, 255).astype(np.uint8)


OUT.mkdir(parents=True, exist_ok=True)
for name, palette in (("night", NIGHT), ("dawn", DAWN)):
    cv2.imwrite(str(OUT / f"{name}.webp"), scene(palette, name == "dawn"), [cv2.IMWRITE_WEBP_QUALITY, 72])
    print(name, (OUT / f"{name}.webp").stat().st_size, "bytes")
