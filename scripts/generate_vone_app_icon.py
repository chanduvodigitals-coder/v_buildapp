"""Extract the EXACT official winged-V emblem directly from the user's high-res
transparent RGBA VONE DIGITALS logo (media_1798528874212_589436be.png) using
connected-component isolation (zero text leakage, razor-sharp original curves!).
"""

from __future__ import annotations

from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

ROOT = Path(__file__).resolve().parent.parent
RES_DIR = ROOT / "android" / "app" / "src" / "main" / "res"
SCRATCH_DIR = Path(r"C:\Users\pc\.gemini\antigravity\brain\be670e3f-370a-43f6-b5b5-79d33b56515c\scratch")
HIGHRES_LOGO = Path(r"C:\Users\pc\.gemini\antigravity\brain\be670e3f-370a-43f6-b5b5-79d33b56515c\.user_uploaded\media_1798528874212_589436be.png")


def extract_emblem() -> Image.Image:
    im = Image.open(HIGHRES_LOGO).convert("RGBA")
    arr = np.array(im)
    alpha = arr[:, :, 3]

    # Connected components on visible pixels (threshold low so soft anti-aliased tip stays intact)
    lbl, n = ndimage.label(alpha > 8)
    keep = np.zeros_like(alpha, dtype=bool)
    for i in range(1, n + 1):
        ys, xs = np.where(lbl == i)
        area = xs.size
        cx = float(xs.mean())
        x_min, x_max = int(xs.min()), int(xs.max())
        # Keep only the winged-V emblem parts (centered well left of 'VONE' text starting ~x=240)
        if area > 150 and cx < 170 and x_min < 150:
            keep |= (lbl == i)
            print(f"KEEP comp {i}: area={area}, x=[{x_min},{x_max}], y=[{int(ys.min())},{int(ys.max())}], cx={cx:.1f}")
        elif area > 100 and x_max < 250:
            print(f"SKIP comp {i}: area={area}, x=[{x_min},{x_max}], y=[{int(ys.min())},{int(ys.max())}], cx={cx:.1f}")

    # Dilate mask by 2px to keep smooth anti-aliased edge fringe of the emblem intact
    keep_soft = ndimage.binary_dilation(keep, iterations=2)
    out_arr = np.zeros_like(arr)
    out_arr[:, :, :3] = 255  # Pure crisp white emblem (zero dark compression edge noise)
    out_arr[:, :, 3] = np.where(keep_soft, alpha, 0)

    ys, xs = np.where(out_arr[:, :, 3] > 10)
    x0, y0, x1, y1 = int(xs.min()), int(ys.min()), int(xs.max()), int(ys.max())
    cropped = Image.fromarray(out_arr[y0 : y1 + 1, x0 : x1 + 1], mode="RGBA")
    print(f"Extracted emblem tight size: {cropped.size}")
    return cropped


def place_centered(emblem: Image.Image, canvas_size: int, max_fill_frac: float) -> Image.Image:
    ew, eh = emblem.size
    scale = min((canvas_size * max_fill_frac) / ew, (canvas_size * max_fill_frac) / eh)
    nw = max(1, int(round(ew * scale)))
    nh = max(1, int(round(eh * scale)))
    resized = emblem.resize((nw, nh), Image.Resampling.LANCZOS)
    canvas = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    ox = (canvas_size - nw) // 2
    oy = (canvas_size - nh) // 2 + int(canvas_size * 0.015)  # optical vertical center
    canvas.alpha_composite(resized, (ox, oy))
    return canvas


def main() -> None:
    emblem = extract_emblem()
    nodpi = RES_DIR / "drawable-nodpi"
    nodpi.mkdir(parents=True, exist_ok=True)

    # Pure crisp obsidian black (#000000) matching official VONE DIGITALS look
    bg_432 = Image.new("RGBA", (432, 432), (0, 0, 0, 255))
    # Android adaptive safe zone: keep full horn width strictly inside 66% circle!
    fg_432 = place_centered(emblem, 432, max_fill_frac=0.60)
    mark_512 = place_centered(emblem, 512, max_fill_frac=0.88)

    bg_432.save(nodpi / "ic_launcher_bg.png", format="PNG", optimize=True)
    fg_432.save(nodpi / "ic_launcher_fg.png", format="PNG", optimize=True)
    mark_512.save(nodpi / "vone_logo_mark.png", format="PNG", optimize=True)

    # Also save legacy rounded-square & round mipmap PNGs across all densities
    composed_1024 = Image.alpha_composite(
        Image.new("RGBA", (1024, 1024), (0, 0, 0, 255)),
        place_centered(emblem, 1024, max_fill_frac=0.72),
    )
    for folder, px in {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }.items():
        d = RES_DIR / folder
        d.mkdir(parents=True, exist_ok=True)
        sq = composed_1024.resize((px, px), Image.Resampling.LANCZOS)

        ms = Image.new("L", (px, px), 0)
        ImageDraw.Draw(ms).rounded_rectangle([0, 0, px - 1, px - 1], radius=int(px * 0.22), fill=255)
        out_sq = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        out_sq.paste(sq, (0, 0), ms)
        out_sq.save(d / "ic_launcher.png", format="PNG", optimize=True)

        mr = Image.new("L", (px, px), 0)
        ImageDraw.Draw(mr).ellipse([0, 0, px - 1, px - 1], fill=255)
        out_rd = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        out_rd.paste(sq, (0, 0), mr)
        out_rd.save(d / "ic_launcher_round.png", format="PNG", optimize=True)

    # Side-by-side preview sheet
    sheet = Image.new("RGB", (1100, 380), (36, 40, 48))
    sd = ImageDraw.Draw(sheet)

    icon_256 = Image.alpha_composite(bg_432, fg_432).resize((256, 256), Image.Resampling.LANCZOS)
    mc = Image.new("L", (256, 256), 0)
    ImageDraw.Draw(mc).ellipse([8, 8, 248, 248], fill=255)
    sheet.paste(icon_256, (60, 44), mc)
    sd.text((130, 322), "CIRCLE (PHONE)", fill=(230, 234, 240))

    mr = Image.new("L", (256, 256), 0)
    ImageDraw.Draw(mr).rounded_rectangle([8, 8, 248, 248], radius=56, fill=255)
    sheet.paste(icon_256, (420, 44), mr)
    sd.text((495, 322), "ROUNDED SQ", fill=(230, 234, 240))

    blk = Image.new("RGB", (256, 256), (0, 0, 0))
    m240 = mark_512.resize((240, 240), Image.Resampling.LANCZOS)
    blk.paste(m240, (8, 8), m240)
    sheet.paste(blk, (780, 44))
    sd.text((845, 322), "EXACT VONE MARK", fill=(230, 234, 240))

    SCRATCH_DIR.mkdir(parents=True, exist_ok=True)
    sheet.save(SCRATCH_DIR / "vone_exact_official.png", format="PNG")
    print("Saved official VONE launcher icon pack!")


if __name__ == "__main__":
    main()
