"""Builds docs/screenshots/hero.png from the emulator screenshots (run from the repo root)."""
from PIL import Image, ImageDraw, ImageFont, ImageFilter

F = "/usr/share/fonts/google-noto/NotoSans-%s.ttf"
W, H = 2400, 1420
bg = Image.new("RGB", (W, H))
px = bg.load()
c1, c2 = (18, 22, 48), (74, 40, 120)
for y in range(H):
    for x in range(0, W):
        t = (x / W * 0.6 + y / H * 0.4)
        px[x, y] = tuple(int(a + (b - a) * t) for a, b in zip(c1, c2))
d = ImageDraw.Draw(bg)
title = ImageFont.truetype(F % "Bold", 92)
sub = ImageFont.truetype(F % "Regular", 40)
cap = ImageFont.truetype(F % "Bold", 34)
d.text((100, 70), "Your phone. Your mosaic.", font=title, fill="white")
d.text((104, 190), "Category tiles in any size · drag a block of four · no ads, no network permission", font=sub, fill=(205, 200, 235))

shots = [("1-mosaic", "Mosaic of tiles"), ("5-home-tiles", "Tiles on the home screen"),
         ("6-home-tile-menu", "7 sizes, drag the corner"), ("3-open-category", "Big icons in a category"),
         ("4-pick-large-icons", "Pick the big icons")]
pw = 400
ph = int(pw * 1200 / 540)
gap = (W - 200 - pw * len(shots)) // (len(shots) - 1)
for i, (name, label) in enumerate(shots):
    im = Image.open(f"docs/screenshots/{name}.png").convert("RGB").resize((pw, ph), Image.LANCZOS)
    m = Image.new("L", (pw, ph), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, pw, ph), 44, fill=255)
    x = 100 + i * (pw + gap)
    y = 330 + (30 if i % 2 else 0)
    sh = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle((x + 8, y + 22, x + pw + 8, y + ph + 22), 44, fill=(0, 0, 0, 130))
    sh = sh.filter(ImageFilter.GaussianBlur(22))
    bg.paste(sh, (0, 0), sh)
    ImageDraw.Draw(bg).rounded_rectangle((x - 8, y - 8, x + pw + 8, y + ph + 8), 52, fill=(245, 245, 250))
    bg.paste(im, (x, y), m)
    w = d.textlength(label, font=cap)
    d.text((x + (pw - w) / 2, y + ph + 36), label, font=cap, fill="white")
bg.save("docs/screenshots/hero.png", optimize=True)
print(bg.size)
