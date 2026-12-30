"""Extract crisp transparent RGBA cutouts of the original studio-generated
male & female fitness models onto identical 560x1040 canvases with matched
head-to-shoe scale, soft contact shadows, and white-fringe decontamination.

Also generates scratch/studio_onb_verify.png simulating PDF p.1 (white side by side),
p.2 (over rotated royal-blue card), and p.3 (grid + focus dot anchors).
"""

from __future__ import annotations

import json
from pathlib import Path

import cv2
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

ROOT = Path(__file__).resolve().parent.parent
DRAWABLE_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
SCRATCH_DIR = Path(r"C:\Users\pc\.gemini\antigravity\brain\be670e3f-370a-43f6-b5b5-79d33b56515c\scratch")

MALE_SRC = Path(r"C:\Users\pc\.gemini\antigravity\brain\be670e3f-370a-43f6-b5b5-79d33b56515c\fitness_model_full_body_1798524825586.jpg")
FEMALE_SRC = Path(r"C:\Users\pc\.gemini\antigravity\brain\be670e3f-370a-43f6-b5b5-79d33b56515c\fitness_model_fullbody_v2_1798524855974.jpg")

TARGET_W = 560
TARGET_H = 1040
HEAD_TOP_PX = 24
SHOE_BOT_PX = 994


def estimate_bg_map(rgb: np.ndarray) -> np.ndarray:
    """Smooth local illumination estimate from border strips (removes subtle studio floor tint)."""
    h, w, _ = rgb.shape
    f = rgb.astype(np.float32)
    # Sample top, left, right strips (bright clean studio backdrop)
    mask = np.zeros((h, w), dtype=bool)
    mask[:24, :] = True
    mask[:, :24] = True
    mask[:, -24:] = True
    # Use bright percentile along each row for smooth horizontal/vertical studio ramp
    row_bg = np.zeros((h, 3), dtype=np.float32)
    for y in range(h):
        edge_px = np.concatenate([f[y, :40], f[y, -40:]], axis=0)
        row_bg[y] = np.percentile(edge_px, 75, axis=0)
    # Smooth vertically so floor transition is seamless
    for c in range(3):
        row_bg[:, c] = ndimage.gaussian_filter1d(row_bg[:, c], sigma=25.0)
    return row_bg[:, None, :]  # (h, 1, 3)


def make_cutout(
    src_path: Path,
    bg_diff_thresh: float,
    chroma_thresh: float,
    floor_cutoff_ratio: float,
    interior_seeds: list[tuple[float, float]] | None = None,
    shadow_suppress_y_ratio: float = 0.89,
    sneaker_white_protect: bool = False,
) -> tuple[np.ndarray, tuple[int, int, int, int]]:
    """Return (rgba_src, bbox_of_body_without_shadow)."""
    rgb = np.array(Image.open(src_path).convert("RGB"))
    h, w, _ = rgb.shape
    f = rgb.astype(np.float32)
    bg = estimate_bg_map(rgb)

    # Difference from local background & saturation (chroma)
    diff_bg = np.linalg.norm(f - bg, axis=2)
    diff_white = np.linalg.norm(255.0 - f, axis=2)
    max_c = f.max(axis=2)
    min_c = f.min(axis=2)
    chroma = max_c - min_c
    gray = 0.299 * f[:, :, 0] + 0.587 * f[:, :, 1] + 0.114 * f[:, :, 2]

    # Gentle edge magnitude to prevent flood-fill from leaking into white shoes/bra trim
    gx = cv2.Sobel(gray.astype(np.float32), cv2.CV_32F, 1, 0, ksize=3)
    gy = cv2.Sobel(gray.astype(np.float32), cv2.CV_32F, 0, 1, ksize=3)
    grad = np.hypot(gx, gy)

    # Candidate background pixels: very close to local bright backdrop & nearly achromatic
    ys_grid = np.arange(h, dtype=np.float32)[:, None] / h
    # On the bottom floor shadow strip, treat neutral light/mid-grey smudges as background
    # (our synthetic soft elliptical shadow replaces them cleanly for both white & blue!)
    local_thresh = np.where(ys_grid > shadow_suppress_y_ratio, bg_diff_thresh + 28.0, bg_diff_thresh)
    cand_bg = (
        ((diff_bg < local_thresh) | (diff_white < (bg_diff_thresh * 0.72)))
        & (chroma < chroma_thresh)
        & (gray > np.where(ys_grid > shadow_suppress_y_ratio, 182.0, 224.0))
    )

    if sneaker_white_protect:
        # On female white sneakers & white bra trim, keep flood-fill from jumping crisp seam edges
        barrier = (grad > 14.0) & (ys_grid > 0.15)
        barrier = ndimage.binary_dilation(barrier, iterations=1)
        cand_bg = cand_bg & (~barrier)

    # Connected component flood-fill from all 4 image edges + explicit interior pocket seeds
    labeled, _ = ndimage.label(cand_bg)
    edge_labels = set(np.unique(labeled[0, :]))
    edge_labels.update(np.unique(labeled[-1, :]))
    edge_labels.update(np.unique(labeled[:, 0]))
    edge_labels.update(np.unique(labeled[:, -1]))
    edge_labels.discard(0)

    if interior_seeds:
        for sx_f, sy_f in interior_seeds:
            sx = int(round(sx_f * w))
            sy = int(round(sy_f * h))
            # Search tiny 11x11 neighborhood for a clean bg pixel
            patch = labeled[max(0, sy - 6):min(h, sy + 7), max(0, sx - 6):min(w, sx + 7)]
            nz = patch[patch > 0]
            if nz.size > 0:
                edge_labels.add(int(np.bincount(nz).argmax()))

    is_bg = np.isin(labeled, list(edge_labels))

    # Also treat ultra-faint floor shadow directly below shoes as background
    # (we synthesize a cleaner uniform contact shadow!)
    is_fg = ~is_bg

    # In bottom floor shadow zone (below ankles), drop pale neutral grey floor blobs
    # connected sideways outside the shoe soles (protects female white sneakers via chroma/grad!)
    is_floor_zone = ys_grid > 0.905
    if not sneaker_white_protect:
        # Dark male shoes have low luminance (< 150) or crisp edge gradients on white midsole
        shoe_protect = (gray < 150.0) | (grad > 28.0)
        shoe_protect = ndimage.binary_closing(shoe_protect, iterations=3)
        shoe_protect = ndimage.binary_fill_holes(shoe_protect)
        is_fg = np.where(is_floor_zone, is_fg & shoe_protect, is_fg)
    else:
        # Female white sneakers: clear pale achromatic low-gradient studio floor patch between shoes
        floor_smudge = is_floor_zone & (gray > 218.0) & (gray < 248.0) & (chroma < 12.0) & (grad < 12.0)
        is_fg = is_fg & (~floor_smudge)

    # Remove tiny isolated dust specks & keep main body only
    fg_u8 = is_fg.astype(np.uint8)
    fg_lbl, n_fg = ndimage.label(fg_u8)
    if n_fg > 1:
        sizes = ndimage.sum(fg_u8, fg_lbl, range(1, n_fg + 1))
        keep_idx = int(np.argmax(sizes)) + 1
        keep_mask = np.isin(fg_lbl, [i + 1 for i, s in enumerate(sizes) if (i + 1 == keep_idx) or s > 2500])
        is_fg = keep_mask

    # Fill tiny enclosed pinholes inside shoes/bra (holes smaller than 1000 px)
    holes = ~is_fg
    h_lbl, n_h = ndimage.label(holes)
    if n_h > 0:
        h_sizes = ndimage.sum(holes, h_lbl, range(1, n_h + 1))
        border_h = set(np.unique(h_lbl[0, :])) | set(np.unique(h_lbl[-1, :])) | set(np.unique(h_lbl[:, 0])) | set(np.unique(h_lbl[:, -1]))
        small_holes = [i + 1 for i, s in enumerate(h_sizes) if (i + 1 not in border_h) and s < 1000]
        if small_holes:
            is_fg[np.isin(h_lbl, small_holes)] = True

    # Smooth 0.9px matte edge & gently pull in dark silhouette edge to eliminate white halo on blue card
    alpha = is_fg.astype(np.float32)
    alpha_soft = ndimage.gaussian_filter(alpha, sigma=0.9)
    core = ndimage.binary_erosion(is_fg, iterations=1)
    alpha_out = np.where(core, 1.0, alpha_soft)
    alpha_out = np.clip((alpha_out - 0.36) / 0.56, 0.0, 1.0)

    # Color decontamination along semi-transparent boundary (eliminates white halo on blue card!)
    rgb_clean = f.copy()
    band = (alpha_out > 0.02) & (alpha_out < 0.97)
    if np.any(band):
        a_b = alpha_out[band][:, None]
        bg_b = np.broadcast_to(bg, f.shape)[band]
        fg_est = (f[band] - (1.0 - a_b) * bg_b) / np.maximum(a_b, 0.25)
        rgb_clean[band] = np.clip(fg_est, 0.0, 255.0)

    # Hard-clip bottom faint floor smudge if any exists past shoe soles
    yy = np.arange(h)
    fg_rows = np.where(alpha_out.max(axis=1) > 0.55)[0]
    y_bot_body = int(fg_rows.max())
    if floor_cutoff_ratio < 1.0:
        max_allow = int(round(h * floor_cutoff_ratio))
        if y_bot_body > max_allow:
            alpha_out[max_allow:, :] = 0.0

    # Compute crisp body bounding box
    ys, xs = np.where(alpha_out > 0.45)
    bbox = (int(xs.min()), int(ys.min()), int(xs.max()), int(ys.max()))

    rgba = np.dstack([
        np.clip(np.round(rgb_clean), 0, 255).astype(np.uint8),
        np.clip(np.round(alpha_out * 255.0), 0, 255).astype(np.uint8),
    ])
    return rgba, bbox


def place_on_portrait_canvas(
    rgba_src: np.ndarray,
    bbox: tuple[int, int, int, int],
    out_path: Path,
    shadow_cx_frac: float = 0.50,
    shadow_rx_frac: float = 0.31,
    anchors_src_frac: dict[str, tuple[float, float]] | None = None,
) -> dict[str, list[float]]:
    """Scale body uniformly so hair top=HEAD_TOP_PX and sole bottom=SHOE_BOT_PX on
    560x1040 RGBA canvas, with a clean synthetic translucent contact shadow."""
    x0, y0, x1, y1 = bbox
    src_h, src_w = rgba_src.shape[:2]
    body_h = max(1, y1 - y0 + 1)
    body_w = max(1, x1 - x0 + 1)

    target_body_h = SHOE_BOT_PX - HEAD_TOP_PX
    scale = target_body_h / body_h
    max_w_allowed = TARGET_W - 22
    if body_w * scale > max_w_allowed:
        scale = max_w_allowed / body_w

    # Center horizontally around body visual bbox center
    bx_mid = (x0 + x1) * 0.5
    crop_w_src = TARGET_W / scale
    crop_h_src = TARGET_H / scale
    src_left = bx_mid - crop_w_src * 0.5
    src_top = y0 - HEAD_TOP_PX / scale

    # Paste with safe padding
    sx0, sy0 = int(round(src_left)), int(round(src_top))
    sx1, sy1 = int(round(src_left + crop_w_src)), int(round(src_top + crop_h_src))
    pad_l = max(0, -sx0)
    pad_t = max(0, -sy0)
    pad_r = max(0, sx1 - src_w)
    pad_b = max(0, sy1 - src_h)

    img_src = Image.fromarray(rgba_src, mode="RGBA")
    if any((pad_l, pad_t, pad_r, pad_b)):
        padded = Image.new("RGBA", (src_w + pad_l + pad_r, src_h + pad_t + pad_b), (0, 0, 0, 0))
        padded.paste(img_src, (pad_l, pad_t))
        cropped = padded.crop((sx0 + pad_l, sy0 + pad_t, sx1 + pad_l, sy1 + pad_t))
    else:
        cropped = img_src.crop((sx0, sy0, sx1, sy1))

    athlete = cropped.resize((TARGET_W, TARGET_H), resample=Image.Resampling.LANCZOS)

    # Synthesize clean translucent elliptical ground contact shadow directly beneath shoes
    shadow_layer = Image.new("RGBA", (TARGET_W, TARGET_H), (0, 0, 0, 0))
    s_arr = np.zeros((TARGET_H, TARGET_W), dtype=np.float32)
    yy, xx = np.mgrid[0:TARGET_H, 0:TARGET_W]
    cx = TARGET_W * shadow_cx_frac
    cy = SHOE_BOT_PX - 4.0
    rx = TARGET_W * shadow_rx_frac
    ry = 16.0
    dist2 = ((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2
    s_arr = np.exp(-dist2 * 1.9) * 58.0
    s_arr[dist2 > 2.2] = 0.0
    shadow_rgba = np.zeros((TARGET_H, TARGET_W, 4), dtype=np.uint8)
    shadow_rgba[:, :, :3] = 90  # neutral cool-grey studio contact shadow
    shadow_rgba[:, :, 3] = np.clip(np.round(s_arr), 0, 255).astype(np.uint8)
    shadow_layer = Image.fromarray(shadow_rgba, mode="RGBA")

    final_img = Image.alpha_composite(shadow_layer, athlete)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    final_img.save(out_path, format="PNG", optimize=True)

    # Map source-normalized focus anchor points to final 560x1040 normalized coords
    norm_anchors: dict[str, list[float]] = {}
    if anchors_src_frac:
        for name, (ax_f, ay_f) in anchors_src_frac.items():
            px = ax_f * src_w
            py = ay_f * src_h
            fx = (px - src_left) / crop_w_src
            fy = (py - src_top) / crop_h_src
            norm_anchors[name] = [round(fx, 4), round(fy, 4)]

    print(f"Saved {out_path.name} ({TARGET_W}x{TARGET_H}, {out_path.stat().st_size / 1024:.1f} KB)")
    print(f"  src bbox={bbox}, scale={scale:.4f}, body_px={round(body_w*scale)}x{round(body_h*scale)}")
    print(f"  anchors={json.dumps(norm_anchors)}")
    return norm_anchors


def build_verify_sheet(
    male_path: Path,
    female_path: Path,
    male_anchors: dict[str, list[float]],
    female_anchors: dict[str, list[float]],
    out_path: Path,
) -> None:
    male = Image.open(male_path).convert("RGBA")
    female = Image.open(female_path).convert("RGBA")

    # 3 panels side by side:
    # 1) White PDF p.1 (Male | Female)
    # 2) Royal blue card PDF p.2 check (reveals any white halo or holes!)
    # 3) Focus dots PDF p.3 check
    sheet = Image.new("RGBA", (2400, 1140), (255, 255, 255, 255))
    d = ImageDraw.Draw(sheet)

    y_off = 55
    d.line([(0, y_off + HEAD_TOP_PX), (2400, y_off + HEAD_TOP_PX)], fill=(205, 224, 255, 255), width=2)
    d.line([(0, y_off + SHOE_BOT_PX), (2400, y_off + SHOE_BOT_PX)], fill=(205, 224, 255, 255), width=2)

    # Panel 1: PDF p.1 pure white
    sheet.alpha_composite(male, (20, y_off))
    sheet.alpha_composite(female, (560, y_off))
    d.text((250, 20), "WHITE BG (PDF p.1)", fill=(16, 21, 33, 255))

    # Panel 2: Royal blue card behind cutouts (verifies zero halo & zero missing white pixels!)
    card_m = Image.new("RGBA", (360, 440), (10, 92, 248, 255))
    card_m_rot = card_m.rotate(12, expand=True, resample=Image.Resampling.BICUBIC)
    sheet.alpha_composite(card_m_rot, (1180, y_off + 200))
    sheet.alpha_composite(male, (1150, y_off))
    d.text((1300, 20), "BLUE CARD TEST (PDF p.2)", fill=(10, 92, 248, 255))

    # Panel 3: Female over blue card + leader dots check
    card_f = Image.new("RGBA", (360, 440), (10, 92, 248, 255))
    card_f_rot = card_f.rotate(-12, expand=True, resample=Image.Resampling.BICUBIC)
    sheet.alpha_composite(card_f_rot, (1760, y_off + 200))
    sheet.alpha_composite(female, (1760, y_off))
    for k, (fx, fy) in female_anchors.items():
        cx = 1760 + int(round(fx * TARGET_W))
        cy = y_off + int(round(fy * TARGET_H))
        d.line([(1730, cy), (cx, cy)], fill=(180, 188, 200, 255), width=3)
        d.ellipse([cx - 10, cy - 10, cx + 10, cy + 10], fill=(255, 255, 255, 255))
        d.ellipse([cx - 6, cy - 6, cx + 6, cy + 6], fill=(16, 21, 33, 255))
    # Also draw male anchors on Panel 2
    for k, (fx, fy) in male_anchors.items():
        cx = 1150 + int(round(fx * TARGET_W))
        cy = y_off + int(round(fy * TARGET_H))
        d.line([(1120, cy), (cx, cy)], fill=(180, 188, 200, 255), width=3)
        d.ellipse([cx - 10, cy - 10, cx + 10, cy + 10], fill=(255, 255, 255, 255))
        d.ellipse([cx - 6, cy - 6, cx + 6, cy + 6], fill=(16, 21, 33, 255))
    d.text((1920, 20), "FEMALE + DOTS TEST", fill=(10, 92, 248, 255))

    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(out_path, format="PNG", optimize=True)
    print(f"Saved verification sheet: {out_path}")


def main() -> None:
    # Male: interior pocket between legs + subtle gaps between crossed arms/waist if any
    male_rgba, male_bbox = make_cutout(
        MALE_SRC,
        bg_diff_thresh=16.0,
        chroma_thresh=18.0,
        floor_cutoff_ratio=0.96,
        interior_seeds=[(0.50, 0.72), (0.50, 0.85)],
        shadow_suppress_y_ratio=0.88,
        sneaker_white_protect=False,
    )
    # Candidate anatomical anchors in original 832x1248 male image fraction
    male_src_anchors = {
        "Arm": (0.348, 0.300),    # left sleeve/upper arm bicep
        "Chest": (0.485, 0.320),  # upper crossed chest
        "Abs": (0.500, 0.455),    # mid-torso abs
        "Leg": (0.382, 0.770),    # left calf/shin
    }
    male_anchors = place_on_portrait_canvas(
        male_rgba,
        male_bbox,
        DRAWABLE_DIR / "onb_male_standing.png",
        shadow_cx_frac=0.50,
        shadow_rx_frac=0.36,
        anchors_src_frac=male_src_anchors,
    )

    # Female: explicit interior pocket seeds for arm-waist triangle, ponytail-neck gap, between-legs
    female_rgba, female_bbox = make_cutout(
        FEMALE_SRC,
        bg_diff_thresh=13.0,
        chroma_thresh=16.0,
        floor_cutoff_ratio=0.96,
        interior_seeds=[
            (0.35, 0.37),   # left arm-to-waist triangle
            (0.68, 0.32),   # right arm-to-torso pocket
            (0.62, 0.21),   # gap beneath ponytail
            (0.45, 0.74),   # gap between calves/thighs
        ],
        shadow_suppress_y_ratio=0.88,
        sneaker_white_protect=True,
    )
    female_src_anchors = {
        "Arm": (0.320, 0.295),    # viewer-left upper arm
        "Chest": (0.490, 0.300),  # center sports bra chest
        "Abs": (0.495, 0.415),    # exposed toned midriff/abs
        "Leg": (0.300, 0.745),    # bent left shin/calf
    }
    female_anchors = place_on_portrait_canvas(
        female_rgba,
        female_bbox,
        DRAWABLE_DIR / "onb_female_standing.png",
        shadow_cx_frac=0.47,
        shadow_rx_frac=0.33,
        anchors_src_frac=female_src_anchors,
    )

    build_verify_sheet(
        DRAWABLE_DIR / "onb_male_standing.png",
        DRAWABLE_DIR / "onb_female_standing.png",
        male_anchors,
        female_anchors,
        SCRATCH_DIR / "studio_onb_verify.png",
    )


if __name__ == "__main__":
    main()
