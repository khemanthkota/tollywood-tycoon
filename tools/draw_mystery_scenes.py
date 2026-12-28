"""Draw the original background of every Cinema Mystery story except the palace: python3 tools/draw_mystery_scenes.py (needs cairocffi, numpy, opencv-python)"""
from pathlib import Path
import math
import random
import cairocffi as cairo
import cv2
import numpy as np

W, H = 1280, 720
OUT = Path(__file__).resolve().parents[1] / "app/src/main/assets/images/mystery"


def rgb(h, a=1.0):
    return tuple(int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)) + (a,)


class Scene:
    def __init__(self, *sky):
        self.s = cairo.ImageSurface(cairo.FORMAT_ARGB32, W, H); self.c = cairo.Context(self.s); self.r = random.Random(7)
        self.shade(0, 0, W, H, *sky)

    def shade(self, x, y, w, h, *colors):
        g = cairo.LinearGradient(0, y, 0, y + h)
        for i, k in enumerate(colors): g.add_color_stop_rgba(i / max(1, len(colors) - 1), *rgb(k))
        self.c.set_source(g); self.c.rectangle(x, y, w, h); self.c.fill()

    def box(self, x, y, w, h, color, a=1, r=0):
        c = self.c; c.set_source_rgba(*rgb(color, a)); c.new_path()
        if r: c.arc(x + r, y + r, r, math.pi, 1.5 * math.pi); c.arc(x + w - r, y + r, r, 1.5 * math.pi, 0); c.arc(x + w - r, y + h - r, r, 0, .5 * math.pi); c.arc(x + r, y + h - r, r, .5 * math.pi, math.pi); c.close_path()
        else: c.rectangle(x, y, w, h)
        c.fill()

    def dot(self, x, y, r, color, a=1): self.c.set_source_rgba(*rgb(color, a)); self.c.new_path(); self.c.arc(x, y, r, 0, 7); self.c.fill()

    def ring(self, x, y, r, w, color, a=1): self.c.set_source_rgba(*rgb(color, a)); self.c.set_line_width(w); self.c.new_path(); self.c.arc(x, y, r, 0, 7); self.c.stroke()

    def line(self, pts, w, color, a=1):
        c = self.c; c.set_source_rgba(*rgb(color, a)); c.set_line_width(w); c.set_line_cap(1); c.set_line_join(1); c.new_path(); c.move_to(*pts[0]); [c.line_to(*p) for p in pts[1:]]; c.stroke()

    def poly(self, pts, color, a=1): c = self.c; c.set_source_rgba(*rgb(color, a)); c.new_path(); c.move_to(*pts[0]); [c.line_to(*p) for p in pts[1:]]; c.close_path(); c.fill()

    def glow(self, x, y, r, color, a=.6):
        g = cairo.RadialGradient(x, y, 0, x, y, r); g.add_color_stop_rgba(0, *rgb(color, a)); g.add_color_stop_rgba(1, *rgb(color, 0)); self.c.set_source(g); self.c.new_path(); self.c.arc(x, y, r, 0, 7); self.c.fill()

    def stars(self, n, h): [self.dot(self.r.random() * W, self.r.random() * h, .8 + self.r.random() * 1.4, "#ffffff", .3 + self.r.random() * .5) for _ in range(n)]

    def hills(self, y, a, color, f=1.0):
        pts = [(0, H)] + [(x, y + a * math.sin(x / 170 * f) + a * .6 * math.sin(x / 71 * f + 2)) for x in range(0, W + 20, 20)] + [(W, H)]; self.poly(pts, color)

    def save(self, name):
        v = cairo.RadialGradient(W / 2, H * .45, 260, W / 2, H * .5, 800); v.add_color_stop_rgba(0, 0, 0, 0, 0); v.add_color_stop_rgba(1, .02, .01, .06, .62); self.c.set_source(v); self.c.rectangle(0, 0, W, H); self.c.fill()
        image = np.frombuffer(bytes(self.s.get_data()), np.uint8).reshape(H, W, 4)[:, :, :3]; folder = OUT / name; folder.mkdir(parents=True, exist_ok=True)
        cv2.imwrite(str(folder / "scene.webp"), image, [cv2.IMWRITE_WEBP_QUALITY, 62]); print(name, (folder / "scene.webp").stat().st_size)


def missing_hour():
    s = Scene("#0a1a30", "#163a55", "#2a5a6d"); s.shade(0, 560, W, 160, "#20303c", "#0b141c")
    for x in (60, 1010):  # windows in the rain
        s.box(x, 90, 210, 330, "#c9973f", 1, 14); s.shade(x + 12, 102, 186, 306, "#0b1c38", "#35628a"); s.line([(x + 105, 102), (x + 105, 408)], 8, "#c9973f"); s.line([(x + 12, 250), (x + 198, 250)], 8, "#c9973f")
        for i in range(24): a, b = x + 16 + s.r.random() * 175, 106 + s.r.random() * 270; s.line([(a, b), (a - 5, b + 24)], 1.6, "#bfe3ff", .5)
    s.glow(640, 330, 420, "#ffd98a", .3); s.dot(640, 310, 238, "#4a2f1a"); s.ring(640, 310, 226, 20, "#e8ae43"); s.dot(640, 310, 212, "#f4e6c4")
    for i in range(12):
        a = math.pi * i / 6; p = lambda r: (640 + r * math.sin(a), 310 - r * math.cos(a)); 
        if i != 9: s.line([p(172), p(198)], 13 if i % 3 == 0 else 7, "#3a2413")
    s.glow(640 - 185, 310, 60, "#ff5a3a", .7); s.line([(640, 310), (640, 170)], 12, "#2a1a10"); s.line([(640, 310), (742, 366)], 16, "#2a1a10"); s.dot(640, 310, 15, "#b43a52")
    for i in range(12): a = i * 1.1; s.poly([(430 + i * 36, 600 + 22 * math.sin(a)), (452 + i * 36, 590 + 22 * math.sin(a)), (444 + i * 36, 616 + 22 * math.sin(a))], "#f4e6c4", .8)
    s.save("missing-hour")


def mask(s, x, y, k, color, smile, tilt=0):
    c = s.c; c.save(); c.translate(x, y); c.rotate(tilt); c.scale(k, k); s.glow(0, 0, 190, color, .35)
    c.new_path(); c.move_to(-100, -110); c.curve_to(-40, -140, 40, -140, 100, -110); c.curve_to(120, 40, 60, 130, 0, 145); c.curve_to(-60, 130, -120, 40, -100, -110); c.set_source_rgba(*rgb(color)); c.fill_preserve(); c.set_source_rgba(*rgb("#ffe3a1")); c.set_line_width(7); c.stroke()
    for e in (-1, 1): c.new_path(); c.move_to(e * 72, -34); c.curve_to(e * 60, -66, e * 28, -62, e * 18, -30); c.curve_to(e * 30, -14, e * 58, -14, e * 72, -34); c.set_source_rgba(*rgb("#140a24")); c.fill()
    c.new_path(); c.move_to(-50, 50 if smile else 82); c.curve_to(-22, 100 if smile else 44, 22, 100 if smile else 44, 50, 50 if smile else 82); c.set_line_width(14); c.set_line_cap(1); c.set_source_rgba(*rgb("#140a24")); c.stroke(); c.restore()


def three_faces():
    s = Scene("#1e0a2c", "#4b1650", "#8a2f5c"); s.shade(0, 570, W, 150, "#5a2a1c", "#1c0d10")
    for i in range(16):
        x = i * 80; w = 92
        if 260 < x < 960: s.shade(x, 0, w, 90 + 20 * math.sin(i), "#7a1430", "#b32a45")
        else: s.shade(x, 0, w, 600, "#5c0f26" if i % 2 else "#8a1a35", "#3a0a1a")
    for x in (430, 640, 850): s.poly([(x, 60), (x - 130, 600), (x + 130, 600)], "#ffe9b0", .1)
    mask(s, 410, 330, 1.0, "#d9a13a", True, -.14); mask(s, 640, 300, 1.25, "#e9e4f2", False); mask(s, 875, 330, 1.0, "#4aa3a0", True, .14)
    for i in range(9): s.dot(330 + i * 78, 640, 13, "#ffd98a"); s.glow(330 + i * 78, 640, 60, "#ffd98a", .5)
    s.save("three-faces")


def last_witness():
    s = Scene("#0c1f2a", "#1f4a4a", "#c98a5a"); s.glow(640, 430, 420, "#ffcf8a", .55); s.dot(640, 430, 74, "#ffe3b0"); s.hills(470, 24, "#1c3a3c"); s.shade(0, 520, W, 200, "#24505a", "#0a1a22")
    for i in range(26): y = 535 + i * 7; s.line([(640 - 60 - i * 4 + s.r.random() * 60, y), (640 + 30 + i * 4 + s.r.random() * 60, y)], 2.4, "#ffd9a0", .35)
    s.box(0, 420, W, 26, "#0f2226"); [s.line([(x, 420), (x + 58, 330), (x + 116, 420)], 9, "#0f2226") for x in range(0, W, 116)]; s.line([(0, 330), (W, 330)], 9, "#0f2226"); [s.box(x, 440, 34, 140, "#0f2226") for x in (170, 520, 760, 1090)]
    s.box(700, 372, 120, 34, "#b43a52", 1, 10); s.box(722, 350, 70, 30, "#b43a52", 1, 10); s.dot(726, 408, 13, "#0a0f14"); s.dot(796, 408, 13, "#0a0f14"); s.glow(824, 390, 50, "#ffe9a0", .8)
    for x, y, k in ((250, 200, 1), (1030, 190, 1.1), (640, 130, 1.4)):  # watching eyes
        c = s.c; c.save(); c.translate(x, y); c.scale(k, k); c.new_path(); c.move_to(-95, 0); c.curve_to(-40, -62, 40, -62, 95, 0); c.curve_to(40, 62, -40, 62, -95, 0); c.set_source_rgba(*rgb("#f4efe0", .92)); c.fill_preserve(); c.set_source_rgba(*rgb("#e8ae43")); c.set_line_width(6); c.stroke(); s.dot(0, 0, 36, "#2f7a78"); s.dot(0, 0, 17, "#0a0f14"); s.dot(10, -12, 8, "#ffffff"); c.restore()
    s.save("last-witness")


def sealed_shrine():
    s = Scene("#1a0f0a", "#3c2414", "#1a0f0a")
    for y in range(0, H, 72): [s.box(x + (36 if y // 72 % 2 else 0) - 70, y, 136, 68, s.r.choice(["#4a3220", "#3f2a1a", "#553a26"]), 1, 6) for x in range(0, W + 140, 140)]
    s.glow(640, 380, 520, "#ffb84a", .35)
    for x in (300, 900): s.shade(x, 120, 80, 520, "#8a6238", "#4a3018"); s.box(x - 18, 100, 116, 34, "#a87a48", 1, 8); s.box(x - 18, 630, 116, 40, "#a87a48", 1, 8); [s.ring(x + 40, 190 + i * 80, 22, 5, "#d59a35", .8) for i in range(5)]
    s.poly([(400, 170), (640, 40), (880, 170)], "#8a6238"); s.box(440, 170, 400, 480, "#6b4a2a", 1, 10); s.line([(640, 170), (640, 650)], 6, "#2a180c")
    for i, (x, y) in enumerate(((540, 270), (740, 270), (540, 410), (740, 410), (640, 540))):
        s.glow(x, y, 80, "#ffcf6a", .55); s.dot(x, y, 48, "#3a2412"); s.ring(x, y, 48, 7, "#ffcf6a")
        if i == 0: [s.dot(x + 20 * math.cos(a), y + 20 * math.sin(a), 12, "#ffb0c8") for a in [k * math.pi / 3 for k in range(6)]]
        elif i == 1: s.dot(x, y, 26, "#f4f1ff"); s.dot(x + 12, y - 6, 22, "#3a2412")
        elif i == 2: s.poly([(x, y - 30), (x + 22, y + 20), (x - 22, y + 20)], "#ff9a4a")
        elif i == 3: s.line([(x - 26, y), (x - 9, y - 12), (x + 9, y + 12), (x + 26, y)], 8, "#8fd8ff")
        else: s.poly([(x + (28 if k % 2 == 0 else 12) * math.sin(k * math.pi / 5), y - (28 if k % 2 == 0 else 12) * math.cos(k * math.pi / 5)) for k in range(10)], "#ffe9a0")
    for x in (180, 1100): s.box(x - 12, 400, 24, 130, "#5a3a1c", 1, 6); s.glow(x, 370, 170, "#ff9a3a", .75); s.poly([(x - 26, 400), (x - 14, 350), (x, 300), (x + 16, 352), (x + 26, 400)], "#ff8a2a"); s.poly([(x - 13, 400), (x, 340), (x + 13, 400)], "#ffe07a")
    s.save("sealed-shrine")


def seventh_case():
    s = Scene("#171a26", "#2c3244", "#1a1d2a"); s.box(150, 60, 980, 520, "#5a3f28", 1, 16); s.box(172, 82, 936, 476, "#b08a5a", 1, 8)
    for i in range(500): s.dot(172 + s.r.random() * 936, 82 + s.r.random() * 476, 1.4, "#7a5a34", .5)
    spots = [(290, 170), (520, 150), (760, 165), (990, 180), (330, 420), (640, 440), (960, 425)]; pins = [(x + 65, y - 2) for x, y in spots]
    for i, (x, y) in enumerate(spots):
        c = s.c; c.save(); c.translate(x, y); c.rotate((-1) ** i * .05); s.box(-5, -5, 150, 112, "#000000", .25); s.box(-10, -12, 150, 112, "#f2ead8"); s.box(0, -2, 130, 68, ["#39506b", "#6b3950", "#3f6b50", "#6b5a39", "#50396b", "#39636b", "#1c2030"][i])
        if i == 6: s.dot(65, 24, 17, "#0a0c14"); s.poly([(35, 66), (65, 40), (95, 66)], "#0a0c14"); 
        else: s.box(20 + i * 7, 22, 26, 44, "#ffffff", .25); s.box(62, 34, 40, 32, "#ffffff", .18)
        s.line([(4, 82), (110, 82)], 4, "#8a8070"); s.line([(4, 92), (80, 92)], 4, "#8a8070"); c.restore()
    for i in (0, 1, 3, 4): s.line([pins[i], pins[6]], 4, "#c22a3a")
    s.line([pins[0], pins[1]], 4, "#c22a3a"); s.line([pins[0], pins[4]], 4, "#c22a3a"); [s.dot(x, y, 9, "#e8ae43") for x, y in pins]
    s.shade(0, 600, W, 120, "#3a2618", "#140c08"); s.poly([(560, 600), (720, 600), (900, 60), (380, 60)], "#ffe9b0", .1); s.box(60, 560, 150, 60, "#7a4a2a", 1, 6); s.box(80, 535, 130, 30, "#e8dcc0", 1, 4); s.box(1060, 540, 70, 80, "#d8d8e0", 1, 10); s.glow(1095, 520, 50, "#ffffff", .3)
    s.save("seventh-case")


def palace_oath():
    s = Scene("#1a0410", "#4b0d1c", "#a8321f"); s.glow(640, 300, 430, "#ff7a3a", .5); s.dot(640, 260, 120, "#ffb07a"); s.dot(640, 260, 104, "#d9502f")
    for x, w, h in ((40, 130, 300), (210, 110, 220), (960, 110, 220), (1110, 130, 300), (430, 420, 200)):
        y = 560 - h; s.box(x, y, w, h + 60, "#1c0610"); c = s.c; c.set_source_rgba(*rgb("#1c0610")); c.new_path(); m = x + w / 2; d = min(w, 220) / 2; c.move_to(m - d, y); c.curve_to(m - d * 1.2, y - d * .9, m - d * .3, y - d, m, y - d * 1.5); c.curve_to(m + d * .3, y - d, m + d * 1.2, y - d * .9, m + d, y); c.fill(); s.line([(m, y - d * 1.5), (m, y - d * 1.5 - 34)], 5, "#1c0610")
        for k in range(int(w // 60)): s.box(x + 22 + k * 60, y + 40, 22, 40, "#ffb04a", .85, 10)
    s.shade(0, 590, W, 130, "#2a0a12", "#0c0206")
    for i in range(9): x, y = 110 + i * 132, 640 + (i % 2) * 26; s.glow(x, y - 30, 95, "#ffb84a", .7); s.poly([(x - 34, y), (x + 34, y), (x + 20, y + 20), (x - 20, y + 20)], "#c9743a"); s.poly([(x - 9, y - 4), (x, y - 42), (x + 9, y - 4)], "#ffe9a0")
    c = s.c; c.set_source_rgba(*rgb("#0a0206", .82)); c.new_path(); c.move_to(520, 600); c.curve_to(560, 420, 590, 380, 640, 360); c.curve_to(690, 380, 720, 420, 760, 600); c.fill(); s.dot(640, 340, 44, "#0a0206", .9); s.dot(624, 338, 6, "#ff5a3a"); s.dot(656, 338, 6, "#ff5a3a")
    s.save("palace-oath")


def tomorrows_broadcast():
    s = Scene("#04161c", "#0d3a42", "#0a2228"); s.shade(0, 590, W, 130, "#2a2018", "#0c0806"); s.glow(640, 320, 520, "#4af0e0", .3)
    for x in range(0, W, 80): s.line([(x, 0), (x, 590)], 2, "#1a4a52", .5)
    s.line([(560, 110), (470, 14)], 8, "#8a9aa0"); s.line([(720, 110), (820, 10)], 8, "#8a9aa0"); s.box(380, 100, 520, 440, "#4a2c18", 1, 30); s.box(400, 120, 480, 400, "#2c180c", 1, 24); s.box(420, 140, 350, 330, "#0a1a1e", 1, 40); s.shade(438, 158, 314, 294, "#1f8a8a", "#0f4a55")
    for y in range(158, 452, 6): s.line([(438, y), (752, y)], 1.4, "#0a2a30", .55)
    c = s.c; c.save(); c.rectangle(438, 158, 314, 294); c.clip(); s.dot(595, 262, 52, "#bff5ee", .9); s.poly([(500, 452), (530, 350), (595, 325), (660, 350), (690, 452)], "#bff5ee", .9); s.dot(576, 258, 7, "#0a2a30"); s.dot(614, 258, 7, "#0a2a30"); s.box(438, 412, 314, 40, "#c22a3a", .85); s.line([(460, 432), (640, 432)], 7, "#ffffff"); s.box(438, 230, 314, 14, "#ffffff", .22); c.restore()
    for y in (200, 270): s.dot(825, y, 28, "#1a0e06"); s.ring(825, y, 28, 5, "#e8ae43"); s.line([(825, y), (825 + 18, y - 14)], 5, "#e8ae43")
    [s.line([(797, y), (853, y)], 5, "#1a0e06") for y in range(330, 470, 18)]; [s.box(x, 540, 40, 60, "#2c180c") for x in (440, 800)]
    for x, y in ((190, 250), (1080, 220), (240, 420), (1050, 430)): s.ring(x, y, 48, 4, "#4af0e0", .5); s.ring(x, y, 30, 4, "#4af0e0", .35); s.dot(x, y, 10, "#4af0e0", .8)
    s.save("tomorrows-broadcast")


def forgotten_night():
    s = Scene("#2a1a4a", "#8a4a78", "#f0a87a"); s.stars(60, 220); s.glow(950, 420, 380, "#ffd9a0", .7); s.dot(950, 420, 66, "#fff0d0"); s.hills(480, 22, "#5a3560"); s.hills(540, 16, "#3a2246", 1.6); s.shade(0, 590, W, 130, "#2a1836", "#100818")
    for k, y0 in ((0, 70), (1, 110)):
        pts = [(x, y0 + 46 * math.sin(math.pi * ((x % 430) / 430))) for x in range(0, W + 1, 10)]; s.line(pts, 4, "#1a0e26"); [(s.glow(x, y + 16, 40, col, .8), s.dot(x, y + 16, 11, col)) for (x, y), col in zip(pts[3::7], ["#ffd95e", "#ff7a8a", "#6ad8ff", "#8ff0b0"] * 9)]
    s.box(170, 380, 420, 22, "#5a3a2a", 1, 6); [s.box(x, 400, 18, 190, "#4a2e20") for x in (200, 540)]; s.poly([(300, 380), (290, 300), (330, 300), (322, 380)], "#bfe0e8", .7); s.box(380, 320, 34, 60, "#3f8a5a", 1, 6); s.box(390, 292, 14, 34, "#3f8a5a"); s.box(450, 340, 80, 40, "#f4e0c8", 1, 8); s.box(450, 336, 80, 14, "#ff9ab0", 1, 6)
    s.poly([(660, 590), (690, 520), (800, 520), (830, 590)], "#7a4a8a"); s.dot(745, 500, 30, "#e0b090"); s.box(716, 466, 58, 18, "#ffd95e"); [s.line([(640 + i * 60, 650 + 14 * math.sin(i * 2)), (662 + i * 60, 640 + 14 * math.sin(i * 2))], 6, ["#ffd95e", "#ff7a8a", "#6ad8ff"][i % 3]) for i in range(10)]
    g = [(980, 600), (980, 548), (1000, 520), (1090, 518), (1112, 486), (1140, 470), (1160, 484), (1150, 510), (1128, 520), (1120, 556), (1118, 600), (1104, 600), (1100, 562), (1010, 562), (1004, 600)]; s.poly(g, "#f4efe6"); s.line([(1136, 472), (1126, 444)], 6, "#8a7a6a"); s.line([(1150, 474), (1150, 444)], 6, "#8a7a6a"); s.dot(1146, 488, 4, "#1a0e26"); s.line([(1146, 512), (1144, 534)], 6, "#d8d0c4")
    s.save("forgotten-night")


def empty_studio():
    s = Scene("#0c0a10", "#2a2018", "#14100c"); s.shade(0, 560, W, 160, "#4a3420", "#120c08"); s.box(330, 110, 620, 400, "#1c2a44"); s.shade(346, 126, 588, 368, "#2f5a8a", "#e8a86a"); s.hills(440, 14, "#000000"); s.box(0, 495, W, 65, "#1a140f"); s.box(330, 494, 620, 16, "#6b4a2a")
    [s.line([(x, 126), (x, 494)], 3, "#ffffff", .06) for x in range(346, 934, 60)]
    for x, d in ((210, 1), (1070, -1)):
        s.line([(x, 600), (x, 190)], 9, "#3a3a44"); s.line([(x, 560), (x - 50, 640)], 8, "#3a3a44"); s.line([(x, 560), (x + 50, 640)], 8, "#3a3a44"); s.poly([(x + d * 30, 170), (x + d * 480, 330), (x + d * 420, 600), (x + d * 20, 240)], "#ffe9a0", .13); s.box(x - 44, 150, 88, 90, "#22222a", 1, 10); s.dot(x + d * 40, 195, 34, "#ffe9a0"); s.glow(x + d * 40, 195, 120, "#ffe9a0", .6)
    s.line([(500, 600), (440, 690)], 9, "#22222a"); s.line([(500, 600), (560, 690)], 9, "#22222a"); s.line([(500, 600), (500, 695)], 9, "#22222a"); s.box(430, 500, 150, 90, "#2c2c36", 1, 12); s.box(576, 522, 50, 46, "#1a1a22"); s.dot(460, 470, 38, "#2c2c36"); s.dot(544, 470, 38, "#2c2c36"); s.ring(460, 470, 20, 5, "#8a8a98"); s.ring(544, 470, 20, 5, "#8a8a98"); s.dot(446, 520, 6, "#ff3a3a"); s.glow(446, 520, 26, "#ff3a3a", .8)
    s.line([(760, 560), (860, 690)], 9, "#8a5a2a"); s.line([(860, 560), (760, 690)], 9, "#8a5a2a"); s.box(752, 545, 116, 14, "#c22a3a"); s.box(752, 465, 116, 46, "#c22a3a", 1, 4); s.line([(758, 460), (758, 560)], 8, "#8a5a2a"); s.line([(862, 460), (862, 560)], 8, "#8a5a2a")
    s.box(940, 600, 120, 80, "#f4f0e6", 1, 4); s.poly([(940, 600), (944, 574), (1064, 560), (1060, 588)], "#1a1a1a"); [s.poly([(950 + i * 32, 599), (966 + i * 32, 597), (956 + i * 32, 573), (940 + i * 32, 575)], "#f4f0e6") for i in range(1, 4)]
    s.save("empty-studio")


for draw in (missing_hour, three_faces, last_witness, sealed_shrine, seventh_case, palace_oath, tomorrows_broadcast, forgotten_night, empty_studio): draw()
