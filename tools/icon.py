"""Turns the icon source into every icon resource the app ships.

Run it after changing the artwork:

    python3 tools/icon.py

Source: app/icon-src/icona.png, a full-colour squircle with its own glow on a
transparent field. Light and dark launchers get the same icon — it is legible
either way, and two variants of one design would only drift apart.

The adaptive foreground is the whole source on the 108dp canvas: the source's
own transparent margin already keeps the squircle just inside the launcher's
visible window. The background layer is flat colour sampled from the artwork's
dark plate, so the transparent corners blend into the mask instead of showing
a seam.
"""

from PIL import Image
import os

SOURCE = "app/icon-src/icona.png"
RES = "app/src/main/res"
DOC_ICON = "docs/muse.png"
FASTLANE_ICON = "fastlane/metadata/android/en-US/images/icon.png"
IN_APP_ICON = f"{RES}/drawable-nodpi/ic_app_icon.png"

DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

FOREGROUND_DP = 108
LEGACY_DP = 48
LEGACY_MARGIN = 0.02
SHOWCASE_SIZE = 192


def plate_colour(img):
    """The plate's dark base colour, taken as a median over the opaque pixels."""
    data = (
        img.get_flattened_data()
        if hasattr(img, "get_flattened_data")
        else img.getdata()
    )
    pixels = [
        (r, g, b)
        for r, g, b, a in data
        if a > 240 and max(r, g, b) < 60
    ]
    channels = [sorted(channel)[len(channel) // 2] for channel in zip(*pixels)]
    return (channels[0], channels[1], channels[2], 255)


def artwork(img):
    """The icon without its transparent outer canvas."""
    alpha = img.getchannel("A").point(lambda value: 255 if value > 32 else 0)
    return img.crop(alpha.getbbox())


def square_icon(art, size, margin):
    """The artwork centred in a transparent square, as large as margin allows."""
    available = max(1, round(size * (1 - 2 * margin)))
    scale = min(available / art.width, available / art.height)
    width = max(1, round(art.width * scale))
    height = max(1, round(art.height * scale))
    resized = art.resize((width, height), Image.LANCZOS)

    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    canvas.paste(resized, ((size - width) // 2, (size - height) // 2), resized)
    return canvas


def colours_xml(colour):
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<resources>\n"
        "    <!-- Sampled from the icon's own plate by tools/icon.py, so the\n"
        "         adaptive icon's background and its artwork meet without a seam. -->\n"
        f'    <color name="ic_launcher_background">#{colour[0]:02X}{colour[1]:02X}{colour[2]:02X}</color>\n'
        "</resources>\n"
    )


src = Image.open(SOURCE).convert("RGBA")
plate = plate_colour(src)
art = artwork(src)

for density, density_scale in DENSITIES.items():
    canvas_px = round(FOREGROUND_DP * density_scale)
    foreground = src.resize((canvas_px, canvas_px), Image.LANCZOS)

    out = f"{RES}/mipmap-{density}"
    os.makedirs(out, exist_ok=True)
    foreground.save(f"{out}/ic_launcher_foreground.png")
    Image.new("RGB", (canvas_px, canvas_px), plate[:3]).save(
        f"{out}/ic_launcher_background.png"
    )

    # The whole icon, for launchers older than adaptive icons.
    legacy_px = round(LEGACY_DP * density_scale)
    legacy = square_icon(art, legacy_px, LEGACY_MARGIN)
    legacy.save(f"{out}/ic_launcher.png")
    legacy.save(f"{out}/ic_launcher_round.png")

for path in (DOC_ICON, FASTLANE_ICON):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    square_icon(art, SHOWCASE_SIZE, 0.0).save(path)

# The mark inside the app itself: the same artwork the launcher shows, in
# colour rather than the old monochrome wave.
os.makedirs(os.path.dirname(IN_APP_ICON), exist_ok=True)
square_icon(art, 512, 0.0).save(IN_APP_ICON)

with open(f"{RES}/values/colors.xml", "w", encoding="utf-8") as file:
    file.write(colours_xml(plate))

print("plate", plate)
