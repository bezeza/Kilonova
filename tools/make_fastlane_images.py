"""Builds the store images in fastlane/metadata/android/en-US/images from full-size emulator screenshots.

    python3 tools/make_fastlane_images.py DIR     (DIR holds 1080x2400 PNGs named as in SHOTS)

Phone screenshots must be at most 2:1 (F-Droid and IzzyOnDroid check it), so the status bar and the navigation
bar are cut off (1080x2160) and the result is scaled to 720x1440. The feature graphic is 1024x500.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

SHOTS = ["5-home-tiles", "1-mosaic", "3-open-category", "6-home-tile-menu", "2-tile-menu", "4-pick-large-icons",
         "7-beside-supernova"]
OUT = Path("fastlane/metadata/android/en-US/images")
FONT = "/usr/share/fonts/google-noto/NotoSans-%s.ttf"


def phone(path: Path, width: int) -> Image.Image:
    im = Image.open(path).convert("RGB")
    im = im.crop((0, 90, im.width, 90 + 2160))
    return im.resize((width, width * 2), Image.LANCZOS)


def rounded(im: Image.Image, radius: int) -> Image.Image:
    mask = Image.new("L", im.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, im.width, im.height), radius, fill=255)
    out = Image.new("RGBA", im.size, (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out


def main(src: Path) -> None:
    shots = OUT / "phoneScreenshots"
    shots.mkdir(parents=True, exist_ok=True)
    for old in shots.glob("*"):
        old.unlink()
    for i, name in enumerate(SHOTS, 1):
        phone(src / f"{name}.png", 720).save(shots / f"{i}.png", optimize=True)

    w, h = 1024, 500
    banner = Image.new("RGB", (w, h))
    px = banner.load()
    c1, c2 = (18, 22, 48), (74, 40, 120)
    for y in range(h):
        for x in range(w):
            t = x / w * 0.7 + y / h * 0.3
            px[x, y] = tuple(int(a + (b - a) * t) for a, b in zip(c1, c2))
    d = ImageDraw.Draw(banner)
    icon = Image.open(OUT / "icon.png").convert("RGB").resize((132, 132), Image.LANCZOS)
    banner.paste(rounded(icon, 30), (56, 70), rounded(icon, 30))
    d.text((56, 224), "Kilonova", font=ImageFont.truetype(FONT % "Bold", 76), fill="white")
    d.text((58, 322), "Your phone. Your mosaic.", font=ImageFont.truetype(FONT % "Regular", 30), fill=(205, 200, 235))
    d.text((58, 372), "Category tiles in seven sizes", font=ImageFont.truetype(FONT % "Regular", 22), fill=(170, 165, 205))
    for k, name in enumerate(["5-home-tiles", "1-mosaic", "3-open-category"]):
        pw = 150
        card = rounded(phone(src / f"{name}.png", pw), 18)
        x, y = 516 + k * (pw + 18), 40 + (24 if k % 2 else 0)
        shadow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        ImageDraw.Draw(shadow).rounded_rectangle((x + 4, y + 8, x + pw + 4, y + pw * 2 + 8), 18, fill=(0, 0, 0, 120))
        banner.paste(shadow.filter(ImageFilter.GaussianBlur(10)), (0, 0), shadow.filter(ImageFilter.GaussianBlur(10)))
        banner.paste(card, (x, y), card)
    banner.save(OUT / "featureGraphic.png", optimize=True)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
