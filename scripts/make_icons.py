#!/usr/bin/env python3
"""Generate the Silent Chat icon set into an upstream Telegram checkout.

Usage: python3 scripts/make_icons.py <path-to-upstream-checkout>
Requires Pillow. The icon is drawn here, so the artwork is source, not a binary blob.
"""
import os
import sys
from PIL import Image, ImageDraw, ImageFilter

DENSITIES = [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]
FOREGROUND = [("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)]
TOP = (10, 16, 36)
BOT = (38, 18, 72)
BG = "#0A1024"


def gradient(size):
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            t = min(1.0, (y / size) * 0.75 + (x / size) * 0.25)
            px[x, y] = tuple(int(TOP[i] * (1 - t) + BOT[i] * t) for i in range(3))
    return img


def rounded_mask(size, radius):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size - 1, size - 1], radius=radius, fill=255)
    return m


def circle_mask(size):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).ellipse([0, 0, size - 1, size - 1], fill=255)
    return m


def crescent(size):
    m = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(m)
    d.ellipse([0, 0, size - 1, size - 1], fill=255)
    o = int(size * 0.44)
    sy = int(size * -0.06)
    d.ellipse([o, sy, o + size - 1, sy + size - 1], fill=0)
    return m


def bubble(S, with_bg, round_bg=False):
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    if with_bg:
        g = gradient(S).convert("RGBA")
        g.putalpha(rounded_mask(S, int(S * 0.225)) if round_bg else circle_mask(S))
        img = Image.alpha_composite(img, g)
    lay = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(lay)
    pad, top, bot = int(S * 0.20), int(S * 0.24), int(S * 0.66)
    d.rounded_rectangle([pad, top, S - pad, bot], radius=int(S * 0.12),
                        fill=(255, 255, 255, 52), outline=(255, 255, 255, 130), width=max(2, int(S * 0.011)))
    gl = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(gl).polygon([(int(S * .10), int(S * .30)), (int(S * .42), int(S * .18)),
                                (int(S * .30), int(S * .72)), (int(S * .10), int(S * .72))],
                               fill=(255, 255, 255, 18))
    lay = Image.alpha_composite(lay, gl.filter(ImageFilter.GaussianBlur(int(S * 0.02))))
    cs = int(S * 0.22)
    moon = Image.new("RGBA", (cs, cs), (255, 255, 255, 0))
    moon.putalpha(crescent(cs).point(lambda v: int(v * 0.95)))
    lay.alpha_composite(moon, (int(S * 0.40), int(S * 0.33)))
    return Image.alpha_composite(img, lay)


def foreground(S):
    inner = int(S * 0.66)
    canvas = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    canvas.alpha_composite(bubble(inner, with_bg=False), ((S - inner) // 2, (S - inner) // 2))
    return canvas


def main(root):
    res = os.path.join(root, "TMessagesProj", "src", "main", "res")
    if not os.path.isdir(res):
        sys.exit("not an upstream checkout: %s" % res)
    master = bubble(1024, with_bg=True, round_bg=True)
    round_master = bubble(1024, with_bg=True, round_bg=True)
    round_master.putalpha(circle_mask(1024))

    for dens, px in DENSITIES:
        d = os.path.join(res, "mipmap-" + dens)
        os.makedirs(d, exist_ok=True)
        master.resize((px, px), Image.LANCZOS).save(os.path.join(d, "ic_launcher.png"))
        round_master.resize((px, px), Image.LANCZOS).save(os.path.join(d, "ic_launcher_round.png"))
        dd = os.path.join(res, "drawable-" + dens)
        os.makedirs(dd, exist_ok=True)
        master.resize((px, px), Image.LANCZOS).convert("RGBA").save(
            os.path.join(dd, "ic_launcher_dr.webp"), "WEBP", quality=95, method=6)

    for dens, px in FOREGROUND:
        dd = os.path.join(res, "drawable-" + dens)
        os.makedirs(dd, exist_ok=True)
        foreground(px).save(os.path.join(dd, "ic_launcher_foreground.png"))

    anydpi = os.path.join(res, "mipmap-anydpi-v26")
    os.makedirs(anydpi, exist_ok=True)
    adaptive = ("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                "<adaptive-icon xmlns:android=\"http://schemas.android.com/apk/res/android\">\n"
                "    <background android:drawable=\"@drawable/ic_launcher_bg\" />\n"
                "    <foreground android:drawable=\"@drawable/ic_launcher_foreground\" />\n"
                "    <monochrome android:drawable=\"@drawable/ic_launcher_foreground\" />\n"
                "</adaptive-icon>\n")
    for name in ("ic_launcher.xml", "ic_launcher_round.xml"):
        with open(os.path.join(anydpi, name), "w") as f:
            f.write(adaptive)

    drawable = os.path.join(res, "drawable")
    os.makedirs(drawable, exist_ok=True)
    with open(os.path.join(drawable, "ic_launcher_bg.xml"), "w") as f:
        f.write("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                "<shape xmlns:android=\"http://schemas.android.com/apk/res/android\" android:shape=\"rectangle\">\n"
                "    <solid android:color=\"%s\" />\n"
                "</shape>\n" % BG)
    print("icons written into", res)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else ".")
