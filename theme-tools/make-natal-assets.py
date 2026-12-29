# Generates the raster assets for the Natal theme draft.
# Run from the repository root: python theme-tools/make-natal-assets.py
import math
import random
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parent / "drafts" / "natal" / "assets" / "natal"
OUT.mkdir(parents=True, exist_ok=True)


def radial_glow(size, center, radius, color):
    w, h = size
    y, x = np.mgrid[0:h, 0:w].astype(np.float32)
    d = np.sqrt((x - center[0]) ** 2 + (y - center[1]) ** 2) / radius
    a = np.clip(1.0 - d, 0.0, 1.0) ** 2
    layer = np.zeros((h, w, 4), dtype=np.float32)
    layer[..., 0] = color[0]
    layer[..., 1] = color[1]
    layer[..., 2] = color[2]
    layer[..., 3] = a * color[3]
    return Image.fromarray(layer.astype(np.uint8), "RGBA")


def draw_snowflake(draw, cx, cy, r, color, width=2, arms=6):
    for i in range(arms):
        a = i * math.pi * 2 / arms + math.pi / 12
        x2 = cx + math.cos(a) * r
        y2 = cy + math.sin(a) * r
        draw.line((cx, cy, x2, y2), fill=color, width=width)
        for side in (-0.55, 0.55):
            bx = cx + math.cos(a) * r * 0.62
            by = cy + math.sin(a) * r * 0.62
            for branch in (-1, 1):
                ba = a + branch * 0.85 + side * 0.15
                draw.line(
                    (bx, by, bx + math.cos(ba) * r * 0.32, by + math.sin(ba) * r * 0.32),
                    fill=color,
                    width=max(1, width - 1),
                )
    draw.ellipse((cx - width, cy - width, cx + width, cy + width), fill=color)


def make_cover_frost():
    S = 1024
    yy, xx = np.mgrid[0:S, 0:S].astype(np.float32)

    # Soft drift bands along the top and bottom edges: thick at the corners,
    # tapering to nothing before the middle so the album art stays visible.
    alpha = np.zeros((S, S), dtype=np.float32)
    blue = np.zeros((S, S), dtype=np.float32)
    for from_left in (True, False):
        for top in (True, False):
            u = xx if from_left else (S - 1 - xx)
            v = yy if top else (S - 1 - yy)
            length = S * (0.46 if top else 0.34)
            dist = np.clip(1.0 - u / length, 0.0, 1.0)
            ripple = 0.88 + 0.12 * np.sin(u * 0.031 + (1.7 if top else 0.4))
            height = (92.0 if top else 58.0) * (dist ** 2.1) * ripple
            edge = 14.0
            a = np.clip((height - v) / edge + 0.55, 0.0, 1.0) * (height > 1.5)
            mask = a > alpha
            alpha = np.maximum(alpha, a)
            blue = np.where(mask, 1.0 - np.clip(v / np.maximum(height, 1.0), 0.0, 1.0), blue)

    layer = np.zeros((S, S, 4), dtype=np.float32)
    layer[..., 0] = 255 - blue * 58
    layer[..., 1] = 255 - blue * 26
    layer[..., 2] = 255 - blue * 4
    layer[..., 3] = alpha * 242
    drifts = Image.fromarray(np.clip(layer, 0, 255).astype(np.uint8), "RGBA")
    drifts = drifts.filter(ImageFilter.GaussianBlur(1.6))
    img = Image.alpha_composite(Image.new("RGBA", (S, S), (0, 0, 0, 0)), drifts)

    draw = ImageDraw.Draw(img, "RGBA")
    # Thin frosted rim, barely there so the cover stays the subject.
    draw.rounded_rectangle((14, 14, S - 14, S - 14), radius=56, outline=(235, 246, 255, 40), width=5)
    draw.rounded_rectangle((22, 22, S - 22, S - 22), radius=52, outline=(255, 255, 255, 58), width=2)
    # Bright top edge of the snow line.
    draw.arc((14, 14, S - 14, S - 14), 188, 352, fill=(255, 255, 255, 120), width=4)
    draw.arc((14, 14, S - 14, S - 14), 8, 172, fill=(255, 255, 255, 78), width=3)

    rng = random.Random(1225)
    for corner_x, corner_y in ((0, 0), (S, 0), (0, S), (S, S)):
        inward_x = 1 if corner_x == 0 else -1
        inward_y = 1 if corner_y == 0 else -1
        for _ in range(5):
            fx = corner_x + inward_x * rng.randint(110, 330)
            fy = corner_y + inward_y * rng.randint(85, 260)
            r = rng.randint(9, 21)
            draw_snowflake(draw, fx, fy, r, (255, 255, 255, rng.randint(135, 195)), width=3)
        for _ in range(16):
            gx = corner_x + inward_x * rng.randint(80, 380)
            gy = corner_y + inward_y * rng.randint(70, 300)
            rr = rng.randint(1, 4)
            draw.ellipse((gx - rr, gy - rr, gx + rr, gy + rr), fill=(255, 255, 255, rng.randint(95, 190)))

    img.save(OUT / "cover-frost.webp", "WEBP", quality=94, method=6)
    print("wrote", OUT / "cover-frost.webp")


def make_popup():
    W, H = 1200, 640
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    u = x / W
    v = y / H

    # Deep winter night, leaning into the app's glass material rather than a
    # flat Christmas red/green banner.
    top = np.array([10, 20, 36], dtype=np.float32)
    bottom = np.array([28, 22, 38], dtype=np.float32)
    base = top[None, None, :] * (1 - v[..., None]) + bottom[None, None, :] * v[..., None]
    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB").convert("RGBA")

    img = Image.alpha_composite(img, radial_glow((W, H), (W * 0.18, H * 0.15), W * 0.58, (123, 180, 230, 130)))
    img = Image.alpha_composite(img, radial_glow((W, H), (W * 0.84, H * 0.78), W * 0.5, (214, 92, 116, 105)))
    img = Image.alpha_composite(img, radial_glow((W, H), (W * 0.56, H * 0.08), W * 0.42, (226, 240, 255, 70)))

    # Soft bokeh.
    bokeh = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    bd = ImageDraw.Draw(bokeh, "RGBA")
    rng = random.Random(2026)
    for _ in range(46):
        bx = rng.uniform(0, W)
        by = rng.uniform(0, H)
        br = rng.uniform(10, 64)
        tone = rng.choice(((255, 255, 255), (186, 218, 250), (244, 162, 176)))
        bd.ellipse((bx - br, by - br, bx + br, by + br), fill=(*tone, rng.randint(16, 54)))
    bokeh = bokeh.filter(ImageFilter.GaussianBlur(15))
    img = Image.alpha_composite(img, bokeh)

    # Pine silhouettes with a snow-dusted edge along the bottom.
    trees = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    td = ImageDraw.Draw(trees, "RGBA")

    def pine(cx, base_y, height, width):
        # Filled silhouette from stacked triangles.
        td.polygon([(cx, base_y - height)] + [
            (cx + width * (0.48 - 0.09 * i), base_y - height * i / 4) for i in range(5)
        ] + [(cx, base_y)] + [
            (cx - width * (0.48 - 0.09 * i), base_y - height * i / 4) for i in range(4, -1, -1)
        ], fill=(10, 26, 35, 190))
        # Snow line on one side.
        td.line(
            [(cx, base_y - height), (cx + width * 0.28, base_y - height * 0.55)],
            fill=(226, 241, 255, 115),
            width=4,
        )

    pine(110, H + 30, 280, 150)
    pine(245, H + 26, 200, 110)
    pine(1100, H + 30, 300, 160)
    pine(955, H + 24, 190, 100)
    trees = trees.filter(ImageFilter.GaussianBlur(1.2))
    img = Image.alpha_composite(img, trees)

    draw = ImageDraw.Draw(img, "RGBA")
    # Main snowflakes.
    for fx, fy, r, alpha in (
        (W * 0.16, H * 0.30, 46, 205),
        (W * 0.29, H * 0.68, 26, 150),
        (W * 0.78, H * 0.26, 56, 190),
        (W * 0.88, H * 0.58, 28, 165),
        (W * 0.63, H * 0.72, 18, 140),
        (W * 0.49, H * 0.20, 15, 125),
    ):
        draw_snowflake(draw, fx, fy, r, (244, 250, 255, alpha), width=3)
    # Drifting dots.
    for _ in range(90):
        px = rng.uniform(0, W)
        py = rng.uniform(0, H)
        pr = rng.uniform(1.2, 4.2)
        draw.ellipse((px - pr, py - pr, px + pr, py + pr), fill=(255, 255, 255, rng.randint(70, 185)))

    # Gentle dark fade at the bottom so the card copy stays readable.
    fade = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    fa = np.zeros((H, W, 4), dtype=np.uint8)
    fa[..., 3] = (np.clip((v - 0.68) / 0.32, 0, 1) ** 1.5 * 150).astype(np.uint8)
    fade = Image.fromarray(fa, "RGBA")
    img = Image.alpha_composite(img, fade)

    img.convert("RGB").save(OUT / "popup-natal.webp", "WEBP", quality=90, method=6)
    print("wrote", OUT / "popup-natal.webp")


if __name__ == "__main__":
    make_cover_frost()
    make_popup()
