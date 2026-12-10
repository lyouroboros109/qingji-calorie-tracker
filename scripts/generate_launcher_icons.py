"""Generate crisp supersampled soft-violet minimal launcher PNG icons for all Android densities."""

import math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
RES_DIR = ROOT / "app" / "src" / "main" / "res"

DENSITIES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}


def render_icon(size: int, round_mask: bool) -> Image.Image:
    scale = 4
    s = size * scale
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    # Diagonal refined soft-violet gradient (#8272F5 -> #5744D1)
    top_rgb = (130, 114, 245)
    bot_rgb = (87, 68, 209)
    grad = Image.new("RGBA", (s, s), (0, 0, 0, 255))
    px = grad.load()
    for y in range(s):
        for x in range(s):
            t = (x * 0.45 + y * 0.55) / float(s)
            t = max(0.0, min(1.0, t))
            r = int(top_rgb[0] + (bot_rgb[0] - top_rgb[0]) * t)
            g = int(top_rgb[1] + (bot_rgb[1] - top_rgb[1]) * t)
            b = int(top_rgb[2] + (bot_rgb[2] - top_rgb[2]) * t)
            px[x, y] = (r, g, b, 255)

    # Shape mask (circle for ic_launcher_round, squircle-like rounded rect for ic_launcher)
    mask = Image.new("L", (s, s), 0)
    mdraw = ImageDraw.Draw(mask)
    pad = int(s * 0.04)
    if round_mask:
        mdraw.ellipse((pad, pad, s - pad, s - pad), fill=255)
    else:
        radius = int(s * 0.24)
        mdraw.rounded_rectangle((pad, pad, s - pad, s - pad), radius=radius, fill=255)

    img.paste(grad, (0, 0), mask)
    draw = ImageDraw.Draw(img)

    cx, cy = s / 2.0, s / 2.0

    # Subtle outer radial micro-ticks (9 ticks along 240 deg open-bottom dial)
    tick_r_outer = s * 0.345
    tick_r_inner = s * 0.305
    tick_w = max(2, int(s * 0.018))
    start_deg = 150.0
    sweep_deg = 240.0
    for i in range(9):
        deg = start_deg + sweep_deg * (i / 8.0)
        rad = math.radians(deg)
        x1 = cx + tick_r_inner * math.cos(rad)
        y1 = cy + tick_r_inner * math.sin(rad)
        x2 = cx + tick_r_outer * math.cos(rad)
        y2 = cy + tick_r_outer * math.sin(rad)
        draw.line((x1, y1, x2, y2), fill=(235, 229, 255, 195), width=tick_w)

    # Crisp white open-bottom precision arc (240 deg) rendered with dense smooth overlapping disks
    arc_r = s * 0.245
    arc_w = max(4, int(s * 0.058))
    cap_r = arc_w / 2.0
    steps = 360
    for i in range(steps + 1):
        deg = start_deg + sweep_deg * (i / float(steps))
        rad = math.radians(deg)
        px_i = cx + arc_r * math.cos(rad)
        py_i = cy + arc_r * math.sin(rad)
        draw.ellipse(
            (px_i - cap_r, py_i - cap_r, px_i + cap_r, py_i + cap_r),
            fill=(255, 255, 255, 255),
        )

    # Warm amber energy dot resting near bottom-center opening + subtle inner focus dot
    dot_r = s * 0.068
    dot_y = cy + s * 0.02
    draw.ellipse(
        (cx - dot_r, dot_y - dot_r, cx + dot_r, dot_y + dot_r),
        fill=(255, 198, 112, 255),
    )

    return img.resize((size, size), Image.Resampling.LANCZOS)


def main() -> None:
    for folder, size in DENSITIES.items():
        target_dir = RES_DIR / folder
        target_dir.mkdir(parents=True, exist_ok=True)
        render_icon(size, round_mask=False).save(target_dir / "ic_launcher.png", "PNG")
        render_icon(size, round_mask=True).save(target_dir / "ic_launcher_round.png", "PNG")
        print(f"Generated {folder} ({size}x{size})")


if __name__ == "__main__":
    main()
