"""Builds the store images from full-size emulator screenshots (run from the repo root).

    python3 tools/make_store_images.py DIR     (DIR holds 1080x2400 PNGs named as in STYLE)

Writes six captioned cards per language to fastlane/metadata/android/*/images/phoneScreenshots (1080x2160,
F-Droid and IzzyOnDroid allow at most 2:1), the feature graphic, docs/screenshots/hero.png and the home-tiles
shot the presentation shows. Shoot with free apps only, so that no store shows proprietary icons.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

FONT = "/usr/share/fonts/google-noto/NotoSans-%s.ttf"
META = Path("fastlane/metadata/android")
DOCS = Path("docs/screenshots")
W, H = 1080, 2160

# shot, top colour, bottom colour
STYLE = [
    ("page1", (232, 62, 96), (214, 110, 20)),
    ("page2", (120, 60, 220), (205, 50, 150)),
    ("shot-drawer", (20, 70, 190), (10, 130, 170)),
    ("shot-green", (0, 130, 92), (0, 100, 160)),
    ("shot-island", (190, 40, 140), (100, 50, 200)),
    ("shot-menu", (205, 85, 10), (190, 35, 75)),
]

# title lines and subtitle, in the order of STYLE
TEXT = {
    "en-US": [
        (["Your home screen,", "your way"], "Big tiles, a clock and a dock"),
        (["Your apps", "one tap away"], "Tiles that open apps right from home"),
        (["Sorted into", "categories"], "Social, photos, travel and more"),
        (["Forgot the name?", "Pick a colour"], "Find apps by the colour of their icon"),
        (["One letter —", "there it is"], "Tap a letter at the side of the drawer"),
        (["Pick the size", "and the look"], "Hold a tile to change it"),
    ],
    "uk": [
        (["Твій стіл —", "по-твоєму"], "Великі плитки, годинник і док"),
        (["Потрібне —", "в один дотик"], "Відкривай прямо з плитки на столі"),
        (["Розкладено", "по категоріях"], "Спілкування, фото, подорожі та інше"),
        (["Забув назву?", "Обери колір"], "Пошук за кольором значка"),
        (["Одна літера —", "і знайшов"], "Торкни літеру збоку меню"),
        (["Розмір —", "на вибір"], "Затисни плитку: розмір і вигляд"),
    ],
    "ru-RU": [
        (["Твой стол —", "по-твоему"], "Крупные плитки, часы и док"),
        (["Нужное —", "в одно касание"], "Открывай прямо из плитки на столе"),
        (["Разложено", "по категориям"], "Общение, фото, поездки и другое"),
        (["Забыл название?", "Выбери цвет"], "Поиск по цвету значка"),
        (["Одна буква —", "и нашёл"], "Коснись буквы сбоку меню"),
        (["Размер —", "на выбор"], "Зажми плитку: размер и вид"),
    ],
}


def gradient(size, a, b):
    g = Image.new("RGB", (2, 2))
    g.putdata([a, a, b, b])
    return g.resize(size, Image.BILINEAR)


def rounded(size, radius):
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius, fill=255)
    return mask


def font(draw, text, weight, size, width):
    while draw.textlength(text, font=ImageFont.truetype(FONT % weight, size)) > width:
        size -= 2
    return ImageFont.truetype(FONT % weight, size)


def blend(im, box):
    """Paints a box over with the colours to its left and right."""
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        left, right = im.getpixel((x0 - 1, y)), im.getpixel((x1, y))
        for x in range(x0, x1):
            t = (x - x0 + 1) / (x1 - x0 + 1)
            im.putpixel((x, y), tuple(round(i + (j - i) * t) for i, j in zip(left, right)))


def screenshot(src, name):
    im = Image.open(src / f"{name}.png").convert("RGB")
    blend(im, (170, 36, 232, 96))  # the emulator's own status bar icon
    if name == "shot-drawer":
        blend(im, (30, 2366, 200, 2400))  # the cut off "Other apps" heading
    return im


def place(canvas, shot, x, y, height, border):
    """Puts the screenshot on the canvas in a phone frame with a shadow."""
    width = round(height * shot.width / shot.height)
    screen = shot.resize((width, height), Image.LANCZOS)
    pw, ph = width + 2 * border, height + 2 * border
    radius = round(pw * 0.107)
    shadow = Image.new("L", canvas.size, 0)
    ImageDraw.Draw(shadow).rounded_rectangle((x, y + 2 * border, x + pw, y + ph + 2 * border), radius, fill=140)
    canvas.paste((25, 5, 45), (0, 0), shadow.filter(ImageFilter.GaussianBlur(2 * border)))
    phone = Image.new("RGB", (pw, ph), (14, 14, 22))
    phone.paste(screen, (border, border), rounded(screen.size, radius - border))
    canvas.paste(phone, (x, y), rounded((pw, ph), radius))


def card(shot, title, sub, top, bottom):
    im = gradient((W, H), top, bottom)
    d = ImageDraw.Draw(im)
    f = min((font(d, line, "Black", 106, 960) for line in title), key=lambda f: f.size)
    for k, line in enumerate(title):
        d.text((W / 2, 80 + 128 * k), line, font=f, fill="white", anchor="ma", stroke_width=1, stroke_fill="white")
    d.text((W / 2, 354), sub, font=font(d, sub, "Bold", 48, 980), fill="white", anchor="ma")
    pw = round(1620 * shot.width / shot.height) + 32
    place(im, shot, (W - pw) // 2, 470, 1620, 16)
    return im


def hero(shots):
    w, h = 2400, 1420
    im = gradient((w, h), (90, 50, 210), (215, 55, 120))
    d = ImageDraw.Draw(im)
    d.text((100, 70), "Your phone. Your mosaic.", font=ImageFont.truetype(FONT % "Black", 92), fill="white")
    d.text((104, 205), "Category tiles · search by colour and by letter · no ads, no network permission",
           font=ImageFont.truetype(FONT % "Bold", 40), fill="white")
    pw = round(900 * 1080 / 2400) + 20
    gap = (w - 200 - 5 * pw) // 4
    for i, name in enumerate(["page1", "page2", "shot-drawer", "shot-green", "shot-island"]):
        place(im, shots[name], 100 + i * (pw + gap), 350 + (60 if i % 2 else 0), 900, 10)
    im.save(DOCS / "hero.png", optimize=True)


def feature(shots):
    images = META / "en-US/images"
    im = gradient((1024, 500), (90, 50, 210), (215, 55, 120))
    icon = Image.open(images / "icon.png").convert("RGB").resize((132, 132), Image.LANCZOS)
    im.paste(icon, (56, 70), rounded(icon.size, 30))
    d = ImageDraw.Draw(im)
    d.text((56, 224), "Kilonova", font=ImageFont.truetype(FONT % "Black", 76), fill="white")
    d.text((58, 322), "Your phone. Your mosaic.", font=ImageFont.truetype(FONT % "Bold", 30), fill="white")
    d.text((58, 372), "Category tiles in seven sizes", font=ImageFont.truetype(FONT % "Regular", 22), fill="white")
    for i, name in enumerate(["page1", "page2", "shot-drawer"]):
        place(im, shots[name], 516 + i * 168, 40 + (24 if i % 2 else 0), 362, 4)
    im.save(images / "featureGraphic.png", optimize=True)


def main(src):
    shots = {name: screenshot(src, name) for name, _, _ in STYLE}
    for lang, texts in TEXT.items():
        out = META / lang / "images/phoneScreenshots"
        out.mkdir(parents=True, exist_ok=True)
        for old in out.glob("*"):
            old.unlink()
        for i, ((name, top, bottom), (title, sub)) in enumerate(zip(STYLE, texts), 1):
            card(shots[name], title, sub, top, bottom).save(out / f"{i}.jpg", quality=90)
    hero(shots)
    feature(shots)
    shots["page2"].resize((540, 1200), Image.LANCZOS).save(DOCS / "5-home-tiles.png", optimize=True)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
