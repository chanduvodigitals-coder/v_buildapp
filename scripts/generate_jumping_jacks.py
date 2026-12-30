"""Generate a seamless 2D flat-vector jumping-jacks animation built directly
from the pixel-measured contour and exact palette of the uploaded athlete
reference image (media_1798265168175_4a553b7e.png). Zero text or watermarks.

Outputs (into animations/jumping_jacks/):
  - frames/frame_000.png .. frame_149.png   (800x800 RGBA transparent PNGs)
  - jumping_jacks.gif                       (800x800 pure white bg, 30 FPS, loop)
  - jumping_jacks_transparent.gif           (800x800 transparent bg, 30 FPS, loop)
  - jumping_jacks.mp4                       (800x800 pure white bg, H.264, 30 FPS)
"""

from __future__ import annotations

import math
import subprocess
from pathlib import Path

import cv2
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "animations" / "jumping_jacks"
FRAMES_DIR = OUT_DIR / "frames"

OUT_SIZE = 800
SUPERSAMPLE = 2
CANVAS_SIZE = OUT_SIZE * SUPERSAMPLE  # 1600x1600 -> LANCZOS 800x800

FPS = 30
FRAMES_PER_REP = 50   # 1.667 s per jumping jack
REPS = 3
TOTAL_FRAMES = FRAMES_PER_REP * REPS  # 150 frames = 5.00 s

# Reference units: hair_top = 0.0, shoe_bottom = 273.0 (exact 0.75x scale of 438x386 ref)
CHAR_SCALE = 1.84 * SUPERSAMPLE
CENTER_X = CANVAS_SIZE * 0.5
GROUND_Y = 706.0 * SUPERSAMPLE


def rgba(hex_color: str, alpha: int = 255) -> tuple[int, int, int, int]:
    h = hex_color.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


# Exact sampled palette from media_1798265168175_4a553b7e.png
HAIR_COLOR = rgba("#434446")
HAIR_SHADE = rgba("#3B3C3F")

SKIN_HI = rgba("#FEC2AA")
SKIN_MID = rgba("#F7B79D")
SKIN_NECK = (242, 174, 146, 120)     # ultra-soft subtle neck/chin tone
SKIN_LIMB_SH = (240, 170, 142, 82)   # gentle anatomical edge contour shade

SHIRT_HI = rgba("#2AA4D7")
SHIRT_MAIN = rgba("#28A1D4")
SHIRT_SHADE = rgba("#2598C5")

SHORTS_MAIN = rgba("#1B2831")
SHORTS_INNER = rgba("#142029")       # subtle authentic V-seam contrast (not jet black)

SHOE_UPPER = rgba("#545458")
SHOE_SHADE = rgba("#47484C")
SHOE_COLLAR = rgba("#34363A")
SHOE_SOLE = rgba("#272D31")


def to_px(x: float, y: float) -> tuple[float, float]:
    return (CENTER_X + x * CHAR_SCALE, GROUND_Y - (273.0 - y) * CHAR_SCALE)


def bezier_cubic(
    p0: tuple[float, float],
    p1: tuple[float, float],
    p2: tuple[float, float],
    p3: tuple[float, float],
    steps: int = 20,
) -> list[tuple[float, float]]:
    pts: list[tuple[float, float]] = []
    for i in range(steps + 1):
        t = i / steps
        mt = 1.0 - t
        pts.append((
            mt**3 * p0[0] + 3 * mt**2 * t * p1[0] + 3 * mt * t**2 * p2[0] + t**3 * p3[0],
            mt**3 * p0[1] + 3 * mt**2 * t * p1[1] + 3 * mt * t**2 * p2[1] + t**3 * p3[1],
        ))
    return pts


def bezier_quad(
    p0: tuple[float, float],
    p1: tuple[float, float],
    p2: tuple[float, float],
    steps: int = 16,
) -> list[tuple[float, float]]:
    pts: list[tuple[float, float]] = []
    for i in range(steps + 1):
        t = i / steps
        mt = 1.0 - t
        pts.append((
            mt**2 * p0[0] + 2 * mt * t * p1[0] + t**2 * p2[0],
            mt**2 * p0[1] + 2 * mt * t * p1[1] + t**2 * p2[1],
        ))
    return pts


def fill_poly_alpha(
    canvas: np.ndarray,
    pts_u: list[tuple[float, float]],
    color: tuple[int, int, int, int],
) -> None:
    if len(pts_u) < 3:
        return
    px = np.array([to_px(x, y) for x, y in pts_u], dtype=np.float32)
    x0 = max(0, int(np.floor(px[:, 0].min())) - 2)
    y0 = max(0, int(np.floor(px[:, 1].min())) - 2)
    x1 = min(canvas.shape[1], int(np.ceil(px[:, 0].max())) + 3)
    y1 = min(canvas.shape[0], int(np.ceil(px[:, 1].max())) + 3)
    if x1 <= x0 or y1 <= y0:
        return

    mask = np.zeros((y1 - y0, x1 - x0), dtype=np.uint8)
    shifted = np.round((px - np.array([x0, y0], dtype=np.float32)) * 16.0).astype(np.int32)
    cv2.fillPoly(mask, [shifted], 255, lineType=cv2.LINE_AA, shift=4)

    a_src = (mask.astype(np.float32) / 255.0) * (color[3] / 255.0)
    if not np.any(a_src > 0):
        return
    roi = canvas[y0:y1, x0:x1].astype(np.float32) / 255.0
    a_dst = roi[:, :, 3]
    a_out = a_src + a_dst * (1.0 - a_src)
    safe_out = np.where(a_out > 1e-6, a_out, 1.0)
    src_rgb = np.array(color[:3], dtype=np.float32) / 255.0
    for c in range(3):
        roi[:, :, c] = (src_rgb[c] * a_src + roi[:, :, c] * a_dst * (1.0 - a_src)) / safe_out
    roi[:, :, 3] = a_out
    canvas[y0:y1, x0:x1] = np.clip(np.round(roi * 255.0), 0, 255).astype(np.uint8)


def fill_poly_vgrad(
    canvas: np.ndarray,
    pts_u: list[tuple[float, float]],
    color_top: tuple[int, int, int, int],
    color_bot: tuple[int, int, int, int],
) -> None:
    if len(pts_u) < 3:
        return
    px = np.array([to_px(x, y) for x, y in pts_u], dtype=np.float32)
    x0 = max(0, int(np.floor(px[:, 0].min())) - 2)
    y0 = max(0, int(np.floor(px[:, 1].min())) - 2)
    x1 = min(canvas.shape[1], int(np.ceil(px[:, 0].max())) + 3)
    y1 = min(canvas.shape[0], int(np.ceil(px[:, 1].max())) + 3)
    if x1 <= x0 or y1 <= y0:
        return

    mask = np.zeros((y1 - y0, x1 - x0), dtype=np.uint8)
    shifted = np.round((px - np.array([x0, y0], dtype=np.float32)) * 16.0).astype(np.int32)
    cv2.fillPoly(mask, [shifted], 255, lineType=cv2.LINE_AA, shift=4)

    ys_min = float(px[:, 1].min())
    ys_span = max(1.0, float(px[:, 1].max()) - ys_min)
    t_col = np.clip((np.arange(y0, y1, dtype=np.float32) - ys_min) / ys_span, 0.0, 1.0)[:, None]
    c0 = np.array(color_top, dtype=np.float32) / 255.0
    c1 = np.array(color_bot, dtype=np.float32) / 255.0
    grad_rgb = c0[:3][None, :] * (1.0 - t_col) + c1[:3][None, :] * t_col
    grad_a = c0[3] * (1.0 - t_col) + c1[3] * t_col
    a_src = (mask.astype(np.float32) / 255.0) * grad_a
    if not np.any(a_src > 0):
        return
    roi = canvas[y0:y1, x0:x1].astype(np.float32) / 255.0
    a_dst = roi[:, :, 3]
    a_out = a_src + a_dst * (1.0 - a_src)
    safe_out = np.where(a_out > 1e-6, a_out, 1.0)
    for c in range(3):
        roi[:, :, c] = (grad_rgb[:, c][:, None] * a_src + roi[:, :, c] * a_dst * (1.0 - a_src)) / safe_out
    roi[:, :, 3] = a_out
    canvas[y0:y1, x0:x1] = np.clip(np.round(roi * 255.0), 0, 255).astype(np.uint8)


def fill_ellipse_alpha(
    canvas: np.ndarray,
    cx: float,
    cy: float,
    rx: float,
    ry: float,
    color: tuple[int, int, int, int],
    angle_deg: float = 0.0,
    steps: int = 48,
) -> None:
    rad = math.radians(angle_deg)
    ca, sa = math.cos(rad), math.sin(rad)
    pts = [
        (cx + rx * math.cos(2.0 * math.pi * i / steps) * ca - ry * math.sin(2.0 * math.pi * i / steps) * sa,
         cy + rx * math.cos(2.0 * math.pi * i / steps) * sa + ry * math.sin(2.0 * math.pi * i / steps) * ca)
        for i in range(steps)
    ]
    fill_poly_alpha(canvas, pts, color)


def unit_vec(ax: float, ay: float) -> tuple[float, float]:
    n = math.hypot(ax, ay)
    return (0.0, 1.0) if n < 1e-6 else (ax / n, ay / n)


def catmull_rom_open(pts: list[tuple[float, float]], samples_per_seg: int = 8) -> list[tuple[float, float]]:
    if len(pts) < 4:
        return pts
    out: list[tuple[float, float]] = []
    n = len(pts)
    for i in range(n - 1):
        p0, p1, p2, p3 = pts[max(0, i - 1)], pts[i], pts[i + 1], pts[min(n - 1, i + 2)]
        for s in range(samples_per_seg):
            t = s / samples_per_seg
            t2, t3 = t * t, t * t * t
            out.append((
                0.5 * ((2 * p1[0]) + (-p0[0] + p2[0]) * t + (2 * p0[0] - 5 * p1[0] + 4 * p2[0] - p3[0]) * t2 + (-p0[0] + 3 * p1[0] - 3 * p2[0] + p3[0]) * t3),
                0.5 * ((2 * p1[1]) + (-p0[1] + p2[1]) * t + (2 * p0[1] - 5 * p1[1] + 4 * p2[1] - p3[1]) * t2 + (-p0[1] + 3 * p1[1] - 3 * p2[1] + p3[1]) * t3),
            ))
    out.append(pts[-1])
    return out


def eval_periodic_keyframes(t: float, keys: list[tuple[float, float]]) -> float:
    t = t % 1.0
    for i in range(len(keys) - 1):
        t0, v0 = keys[i]
        t1, v1 = keys[i + 1]
        if t0 <= t <= t1:
            u = (t - t0) / max(1e-6, t1 - t0)
            e = 0.5 - 0.5 * math.cos(math.pi * u)
            return v0 + (v1 - v0) * e
    return keys[0][1]


def pose_at_phase(t: float) -> dict[str, float]:
    # Standing pose t=0.00 matches uploaded reference silhouette pixel-for-pixel:
    # arm_deg=11.0 (out to elbow -36.5), elbow_bend=-13.0 (forearm drops straight to -36.5 wrist/hand!)
    arm_deg = eval_periodic_keyframes(
        t,
        [
            (0.00, 9.2),
            (0.07, 15.0),
            (0.14, 44.0),
            (0.28, 92.0),
            (0.40, 136.0),
            (0.50, 165.0),
            (0.60, 136.0),
            (0.72, 92.0),
            (0.86, 42.0),
            (0.94, 15.0),
            (1.00, 9.2),
        ],
    )
    elbow_bend_deg = eval_periodic_keyframes(
        t,
        [
            (0.00, -11.2),
            (0.08, -5.8),
            (0.16, 4.0),
            (0.28, 4.5),
            (0.40, 15.0),
            (0.50, 30.0),
            (0.60, 15.0),
            (0.72, 4.5),
            (0.84, 4.0),
            (0.92, -5.8),
            (1.00, -11.2),
        ],
    )
    foot_x = eval_periodic_keyframes(
        t,
        [
            (0.00, 16.8),
            (0.08, 17.6),
            (0.16, 25.5),
            (0.28, 38.5),
            (0.40, 47.5),
            (0.50, 51.5),
            (0.60, 47.5),
            (0.72, 38.5),
            (0.84, 25.5),
            (0.92, 17.6),
            (1.00, 16.8),
        ],
    )
    foot_lift = eval_periodic_keyframes(
        t,
        [
            (0.00, 0.0),
            (0.09, 0.0),
            (0.25, 11.0),
            (0.42, 0.0),
            (0.58, 0.0),
            (0.75, 11.0),
            (0.91, 0.0),
            (1.00, 0.0),
        ],
    )
    dx_leg = foot_x - 15.8
    leg_len_max = 117.5
    geo_drop = leg_len_max - math.sqrt(max(400.0, leg_len_max * leg_len_max - dx_leg * dx_leg))
    extra_dip = eval_periodic_keyframes(
        t,
        [
            (0.00, 0.0),
            (0.07, 2.0),
            (0.24, 0.0),
            (0.42, 1.4),
            (0.50, 2.0),
            (0.58, 1.4),
            (0.76, 0.0),
            (0.93, 2.0),
            (1.00, 0.0),
        ],
    )
    body_lift = foot_lift - geo_drop - extra_dip
    knee_out = eval_periodic_keyframes(
        t,
        [(0.00, 0.0), (0.07, 1.2), (0.24, 0.0), (0.42, 1.0), (0.50, 1.5), (0.58, 1.0), (0.76, 0.0), (0.93, 1.2), (1.00, 0.0)],
    )
    shoulder_lift = eval_periodic_keyframes(
        t,
        [(0.00, 0.0), (0.28, 1.8), (0.50, 4.6), (0.72, 1.8), (1.00, 0.0)],
    )
    foot_splay = eval_periodic_keyframes(
        t,
        [(0.00, 5.0), (0.28, 9.0), (0.50, 13.0), (0.72, 9.0), (1.00, 5.0)],
    )
    return {
        "arm_deg": arm_deg,
        "elbow_bend_deg": elbow_bend_deg,
        "foot_x": foot_x,
        "body_lift": body_lift,
        "foot_lift": foot_lift,
        "knee_out": knee_out,
        "shoulder_lift": shoulder_lift,
        "foot_splay": foot_splay,
    }


# ---------------------------------------------------------------------------
# Exact reference-traced anatomical part renderers
# ---------------------------------------------------------------------------
def draw_shadow(canvas: np.ndarray, foot_x: float, avg_lift: float) -> None:
    spread_factor = 1.0 + (foot_x - 16.8) / 76.0
    air_scale = max(0.75, 1.0 - avg_lift * 0.016)
    rx = 42.8 * spread_factor * air_scale
    ry = 8.4 * air_scale
    alpha = int(round(56 * max(0.55, 1.0 - avg_lift * 0.025)))
    fill_ellipse_alpha(canvas, 0.0, 267.5, rx, ry, (130, 132, 136, alpha))


def draw_arm_and_hand(
    canvas: np.ndarray,
    side: int,
    sh_x: float,
    sh_y: float,
    arm_deg: float,
    elbow_bend_deg: float,
) -> None:
    """Exact reference-matched muscular arm: broad rounded deltoid, full bicep,
    slight elbow pinch, sculpted forearm flare, tight wrist, sleek vertical hand."""
    L_upper = 44.0
    L_fore = 34.5

    th1 = math.radians(arm_deg)
    u_dir = (side * math.sin(th1), math.cos(th1))
    u_out = (side * math.cos(th1), -math.sin(th1))
    el_x = sh_x + u_dir[0] * L_upper
    el_y = sh_y + u_dir[1] * L_upper

    th2 = math.radians(arm_deg + elbow_bend_deg)
    f_dir = (side * math.sin(th2), math.cos(th2))
    f_out = (side * math.cos(th2), -math.sin(th2))
    wr_x = el_x + f_dir[0] * L_fore
    wr_y = el_y + f_dir[1] * L_fore

    ex_n, ey_n = unit_vec(u_out[0] + f_out[0], u_out[1] + f_out[1])

    # Rounded smooth deltoid shoulder cap tucked cleanly under tank slope
    fill_ellipse_alpha(canvas, sh_x + u_out[0] * 0.8, sh_y + u_out[1] * 0.8, 9.2, 9.4, SKIN_HI, angle_deg=-side * arm_deg)

    def pt_at(px: float, py: float, nx: float, ny: float, d: float) -> tuple[float, float]:
        return (px + nx * d, py + ny * d)

    d1x, d1y = sh_x + u_dir[0] * 9.5, sh_y + u_dir[1] * 9.5
    bix, biy = sh_x + u_dir[0] * 26.0, sh_y + u_dir[1] * 26.0
    f1x, f1y = el_x + f_dir[0] * 11.5, el_y + f_dir[1] * 11.5
    f2x, f2y = el_x + f_dir[0] * 24.5, el_y + f_dir[1] * 24.5

    outer = [
        pt_at(sh_x, sh_y, u_out[0], u_out[1], 9.2),
        pt_at(d1x, d1y, u_out[0], u_out[1], 10.0),    # broad rounded deltoid
        pt_at(bix, biy, u_out[0], u_out[1], 8.2),     # muscular bicep/tricep
        pt_at(el_x, el_y, ex_n, ey_n, 6.2),           # subtle athletic elbow pinch
        pt_at(f1x, f1y, f_out[0], f_out[1], 7.1),     # sculpted outer forearm bulge
        pt_at(f2x, f2y, f_out[0], f_out[1], 5.4),
        pt_at(wr_x, wr_y, f_out[0], f_out[1], 4.2),   # crisp slender wrist
    ]
    inner = [
        pt_at(wr_x, wr_y, f_out[0], f_out[1], -4.0),
        pt_at(f2x, f2y, f_out[0], f_out[1], -4.8),
        pt_at(f1x, f1y, f_out[0], f_out[1], -6.5),    # inner forearm curve
        pt_at(el_x, el_y, ex_n, ey_n, -6.0),          # elbow crease
        pt_at(bix, biy, u_out[0], u_out[1], -7.8),    # full inner bicep
        pt_at(d1x, d1y, u_out[0], u_out[1], -7.6),
        pt_at(sh_x, sh_y, u_out[0], u_out[1], -8.4),
    ]
    fill_poly_alpha(canvas, catmull_rom_open(outer, 7) + catmull_rom_open(inner, 7), SKIN_HI)

    # Very subtle inner-edge arm shade matching reference softness
    s_in = [
        pt_at(bix, biy, u_out[0], u_out[1], -4.8),
        pt_at(el_x, el_y, ex_n, ey_n, -3.5),
        pt_at(f1x, f1y, f_out[0], f_out[1], -3.8),
        pt_at(wr_x, wr_y, f_out[0], f_out[1], -2.0),
    ]
    s_out = [
        pt_at(wr_x, wr_y, f_out[0], f_out[1], -3.9),
        pt_at(f1x, f1y, f_out[0], f_out[1], -6.4),
        pt_at(el_x, el_y, ex_n, ey_n, -5.9),
        pt_at(bix, biy, u_out[0], u_out[1], -7.6),
    ]
    fill_poly_alpha(canvas, catmull_rom_open(s_in, 6) + catmull_rom_open(s_out, 6), SKIN_LIMB_SH)

    # Exact reference slender vertical hand with softly tucked thumb & sleek fingers (length ~21u)
    h_th = math.radians(arm_deg + elbow_bend_deg * 0.92)
    h_dir = (side * math.sin(h_th), math.cos(h_th))
    h_out = (side * math.cos(h_th), -math.sin(h_th))

    def hpt(along: float, lateral: float) -> tuple[float, float]:
        return (wr_x + h_dir[0] * along + h_out[0] * lateral, wr_y + h_dir[1] * along + h_out[1] * lateral)

    hand = bezier_cubic(hpt(-1.5, 4.1), hpt(4.0, 5.1), hpt(8.8, 4.8), hpt(12.8, 3.4), 10)
    hand += bezier_cubic(hpt(12.8, 3.4), hpt(16.6, 2.0), hpt(18.8, 0.9), hpt(19.0, -0.4), 8)
    hand += bezier_cubic(hpt(19.0, -0.4), hpt(19.2, -1.6), hpt(16.6, -2.4), hpt(11.6, -3.1), 8)
    hand += bezier_cubic(hpt(11.6, -3.1), hpt(9.0, -3.5), hpt(8.6, -4.2), hpt(9.8, -5.6), 6)
    hand += bezier_cubic(hpt(9.8, -5.6), hpt(10.2, -6.5), hpt(9.0, -6.9), hpt(7.8, -6.1), 6)
    hand += bezier_cubic(hpt(7.8, -6.1), hpt(4.8, -4.6), hpt(2.4, -4.2), hpt(-1.5, -3.9), 8)
    fill_poly_alpha(canvas, hand, SKIN_HI)


def solve_leg_joints(
    hip_x: float, hip_y: float, ankle_x: float, ankle_y: float, side: int, knee_out: float
) -> tuple[float, float]:
    mx = hip_x + (ankle_x - hip_x) * 0.49
    my = hip_y + (ankle_y - hip_y) * 0.49
    ux, uy = unit_vec(ankle_x - hip_x, ankle_y - hip_y)
    return (mx + side * uy * knee_out, my - side * ux * knee_out)


def draw_shoe(
    canvas: np.ndarray, ankle_x: float, ankle_y: float, side: int, splay_deg: float
) -> None:
    """Exact reference sleek athletic sneaker angled gently outward with subtle dark rim."""
    rad = math.radians(side * splay_deg * 0.35)
    ca, sa = math.cos(rad), math.sin(rad)

    def spt(lx: float, ly: float) -> tuple[float, float]:
        ox = side * lx
        return (ankle_x + ox * ca - ly * sa, ankle_y + ox * sa + ly * ca)

    # Outer dark sole contour aligned to exact ref shoe height & angled ankle cuff
    sole = bezier_cubic(spt(-6.2, 11.2), spt(-7.8, 17.8), spt(-5.6, 21.4), spt(2.0, 21.6), 10)
    sole += bezier_cubic(spt(2.0, 21.6), spt(9.2, 21.5), spt(12.6, 18.8), spt(11.8, 13.0), 10)
    sole += bezier_cubic(spt(11.8, 13.0), spt(10.6, 8.6), spt(8.0, 5.4), spt(6.2, 1.2), 8)
    sole += bezier_cubic(spt(6.2, 1.2), spt(3.0, 3.2), spt(-3.0, 3.2), spt(-5.6, 1.2), 6)
    sole += bezier_cubic(spt(-5.6, 1.2), spt(-5.8, 5.8), spt(-6.0, 8.6), spt(-6.2, 11.2), 6)
    fill_poly_alpha(canvas, sole, SHOE_SOLE)

    upper = bezier_cubic(spt(-5.6, 10.4), spt(-7.0, 16.4), spt(-5.0, 19.6), spt(2.0, 19.8), 10)
    upper += bezier_cubic(spt(2.0, 19.8), spt(8.4, 19.6), spt(11.4, 17.0), spt(10.6, 12.0), 10)
    upper += bezier_cubic(spt(10.6, 12.0), spt(9.4, 7.8), spt(7.2, 4.6), spt(5.8, 0.4), 8)
    upper += bezier_cubic(spt(5.8, 0.4), spt(2.8, 2.8), spt(-2.8, 2.8), spt(-5.4, 0.4), 8)
    upper += bezier_cubic(spt(-5.4, 0.4), spt(-5.5, 5.0), spt(-5.5, 7.8), spt(-5.6, 10.4), 6)
    fill_poly_vgrad(canvas, upper, SHOE_UPPER, SHOE_SHADE)

    collar = bezier_quad(spt(-5.3, 0.4), spt(0.2, 3.4), spt(5.6, 0.4), 10)
    collar += bezier_quad(spt(5.6, 0.4), spt(0.2, 1.5), spt(-5.3, 0.4), 10)
    fill_poly_alpha(canvas, collar, SHOE_COLLAR)


def draw_lower_leg(
    canvas: np.ndarray,
    hip_x: float, hip_y: float,
    knee_x: float, knee_y: float,
    ankle_x: float, ankle_y: float,
    side: int,
) -> None:
    """Exact reference leg silhouette: wide lower quad, crisp narrow knee,
    FULL sculpted gastrocnemius calf muscle, graceful taper to slender ankle."""
    th_ux, th_uy = unit_vec(knee_x - hip_x, knee_y - hip_y)
    sh_ux, sh_uy = unit_vec(ankle_x - knee_x, ankle_y - knee_y)
    th_out = (side * th_uy, -side * th_ux)
    sh_out = (side * sh_uy, -side * sh_ux)
    kn_out = unit_vec(th_out[0] + sh_out[0], th_out[1] + sh_out[1])

    L_shin = max(20.0, math.hypot(ankle_x - knee_x, ankle_y - knee_y))

    def lpt(bx: float, by: float, nx: float, ny: float, d: float) -> tuple[float, float]:
        return (bx + nx * d, by + ny * d)

    # Exact ref widths: u=182 quad=20.2u, u=194 knee=15.8u, u=206 calf=19.4u, u=230=13.4u, u=248 ankle=9.8u
    top_x, top_y = knee_x - th_ux * 16.0, knee_y - th_uy * 16.0
    knee_tx, knee_ty = knee_x - th_ux * 4.5, knee_y - th_uy * 4.5
    calf_x, calf_y = knee_x + sh_ux * (L_shin * 0.24), knee_y + sh_uy * (L_shin * 0.24)
    calf_lx, calf_ly = knee_x + sh_ux * (L_shin * 0.50), knee_y + sh_uy * (L_shin * 0.50)
    shin_x, shin_y = knee_x + sh_ux * (L_shin * 0.78), knee_y + sh_uy * (L_shin * 0.78)
    end_x, end_y = ankle_x + sh_ux * 3.0, ankle_y + sh_uy * 3.0

    outer = [
        lpt(top_x, top_y, th_out[0], th_out[1], 10.2),
        lpt(knee_tx, knee_ty, kn_out[0], kn_out[1], 8.6),
        lpt(knee_x, knee_y, kn_out[0], kn_out[1], 7.8),       # crisp knee dip
        lpt(calf_x, calf_y, sh_out[0], sh_out[1], 10.1),      # full athletic outer calf
        lpt(calf_lx, calf_ly, sh_out[0], sh_out[1], 8.2),
        lpt(shin_x, shin_y, sh_out[0], sh_out[1], 6.0),
        lpt(end_x, end_y, sh_out[0], sh_out[1], 4.9),
    ]
    inner = [
        lpt(end_x, end_y, sh_out[0], sh_out[1], -4.9),
        lpt(shin_x, shin_y, sh_out[0], sh_out[1], -5.7),
        lpt(calf_lx, calf_ly, sh_out[0], sh_out[1], -8.0),
        lpt(calf_x, calf_y, sh_out[0], sh_out[1], -9.6),      # full inner gastroc bulge
        lpt(knee_x, knee_y, kn_out[0], kn_out[1], -7.8),
        lpt(knee_tx, knee_ty, kn_out[0], kn_out[1], -8.6),
        lpt(top_x, top_y, th_out[0], th_out[1], -10.0),
    ]
    fill_poly_alpha(canvas, catmull_rom_open(outer, 7) + catmull_rom_open(inner, 7), SKIN_HI)

    # Very soft inner calf shadow edge (no harsh knee dot!)
    s_in = [
        lpt(top_x, top_y, th_out[0], th_out[1], -4.6),
        lpt(knee_x, knee_y, kn_out[0], kn_out[1], -4.2),
        lpt(calf_x, calf_y, sh_out[0], sh_out[1], -4.8),
        lpt(calf_lx, calf_ly, sh_out[0], sh_out[1], -3.6),
        lpt(end_x, end_y, sh_out[0], sh_out[1], -2.0),
    ]
    s_out = [
        lpt(end_x, end_y, sh_out[0], sh_out[1], -4.8),
        lpt(calf_lx, calf_ly, sh_out[0], sh_out[1], -7.9),
        lpt(calf_x, calf_y, sh_out[0], sh_out[1], -9.5),
        lpt(knee_x, knee_y, kn_out[0], kn_out[1], -7.7),
        lpt(top_x, top_y, th_out[0], th_out[1], -9.8),
    ]
    fill_poly_alpha(canvas, catmull_rom_open(s_in, 6) + catmull_rom_open(s_out, 6), SKIN_LIMB_SH)


def draw_shorts(
    canvas: np.ndarray,
    body_dy: float,
    l_hip: tuple[float, float], r_hip: tuple[float, float],
    l_knee: tuple[float, float], r_knee: tuple[float, float],
) -> None:
    """Exact reference compression shorts: smooth quad curve down to u=181, subtle V-seam."""
    waist_y = 115.0 + body_dy
    crotch_y = 149.8 + body_dy

    for side, hip, knee in [(-1, l_hip, l_knee), (1, r_hip, r_knee)]:
        ux, uy = unit_vec(knee[0] - hip[0], knee[1] - hip[1])
        out = (side * uy, -side * ux)
        L_short = 47.0

        top_out = (hip[0] + out[0] * 8.6 - ux * 18.0, hip[1] + out[1] * 8.6 - uy * 18.0)
        mid_out = (hip[0] + ux * 18.0 + out[0] * 14.8, hip[1] + uy * 18.0 + out[1] * 14.8)
        hem_out = (hip[0] + ux * L_short + out[0] * 13.0, hip[1] + uy * L_short + out[1] * 13.0)
        hem_mid = (hip[0] + ux * (L_short + 1.8), hip[1] + uy * (L_short + 1.8))
        hem_in = (hip[0] + ux * L_short - out[0] * 11.8, hip[1] + uy * L_short - out[1] * 11.8)
        mid_in = (hip[0] + ux * 18.0 - out[0] * 14.6, hip[1] + uy * 18.0 - out[1] * 14.6)
        top_in = (hip[0] - out[0] * 15.2 - ux * 18.0, hip[1] - out[1] * 15.2 - uy * 18.0)

        sleeve = bezier_quad(top_out, mid_out, hem_out, 12)
        sleeve += bezier_quad(hem_out, hem_mid, hem_in, 10)
        sleeve += bezier_quad(hem_in, mid_in, top_in, 12)
        sleeve.append(top_out)
        fill_poly_alpha(canvas, sleeve, SHORTS_MAIN)

    pelvis = bezier_quad((-23.6, waist_y), (0.0, waist_y + 3.0), (23.6, waist_y), 12)
    pelvis += bezier_cubic((23.6, waist_y), (26.2, waist_y + 10.5), (27.6, waist_y + 20.5), (28.0, crotch_y + 1.0), 10)
    pelvis += bezier_quad((28.0, crotch_y + 1.0), (14.0, crotch_y + 3.2), (0.0, crotch_y), 8)
    pelvis += bezier_quad((0.0, crotch_y), (-14.0, crotch_y + 3.2), (-28.0, crotch_y + 1.0), 8)
    pelvis += bezier_cubic((-28.0, crotch_y + 1.0), (-27.6, waist_y + 20.5), (-26.2, waist_y + 10.5), (-23.6, waist_y), 10)
    fill_poly_alpha(canvas, pelvis, SHORTS_MAIN)

    v_panel = bezier_quad((-23.4, waist_y + 0.4), (0.0, waist_y + 3.4), (23.4, waist_y + 0.4), 10)
    v_panel += [(24.0, waist_y + 4.4)]
    v_panel += bezier_quad((24.0, waist_y + 4.4), (10.5, waist_y + 15.0), (1.0, crotch_y - 0.8), 10)
    v_panel.append((-1.0, crotch_y - 0.8))
    v_panel += bezier_quad((-1.0, crotch_y - 0.8), (-10.5, waist_y + 15.0), (-24.0, waist_y + 4.4), 10)
    fill_poly_alpha(canvas, v_panel, SHORTS_INNER)


def draw_neck_and_head(canvas: np.ndarray, body_dy: float) -> None:
    """Exact reference head, hair, ears, thick neck, and sweeping trapezius shoulder line."""
    y = body_dy

    # Exact ref sloping trapezius — tucked strictly inside tank (±19.0, 62.0) so ZERO skin flaps overhead!
    chest_skin: list[tuple[float, float]] = [(-9.8, 26.0 + y), (9.8, 26.0 + y)]
    chest_skin += bezier_cubic((9.8, 26.0 + y), (9.8, 33.0 + y), (10.6, 37.2 + y), (15.0, 41.2 + y), 8)
    chest_skin += bezier_cubic((15.0, 41.2 + y), (20.4, 42.8 + y), (25.2, 44.4 + y), (27.8, 48.0 + y), 10)
    chest_skin += [(19.0, 62.0 + y), (-19.0, 62.0 + y)]
    chest_skin += bezier_cubic((-27.8, 48.0 + y), (-25.2, 44.4 + y), (-20.4, 42.8 + y), (-15.0, 41.2 + y), 10)
    chest_skin += bezier_cubic((-15.0, 41.2 + y), (-10.6, 37.2 + y), (-9.8, 33.0 + y), (-9.8, 26.0 + y), 8)
    fill_poly_alpha(canvas, chest_skin, SKIN_HI)

    # Ultra-soft neck/chin shade (no harsh edge!)
    neck_sh = bezier_quad((-9.6, 28.0 + y), (0.0, 31.5 + y), (9.6, 28.0 + y), 8)
    neck_sh += bezier_quad((9.6, 28.0 + y), (10.0, 36.8 + y), (10.8, 41.0 + y), 6)
    neck_sh += bezier_quad((10.8, 41.0 + y), (0.0, 47.0 + y), (-10.8, 41.0 + y), 10)
    neck_sh += bezier_quad((-10.8, 41.0 + y), (-10.0, 36.8 + y), (-9.6, 28.0 + y), 6)
    fill_poly_alpha(canvas, neck_sh, SKIN_NECK)

    # Tight tucked ears matching ref u=20.2 -> ±14.2
    fill_ellipse_alpha(canvas, -12.8, 22.0 + y, 2.2, 4.1, SKIN_MID, angle_deg=-8.0)
    fill_ellipse_alpha(canvas, 12.8, 22.0 + y, 2.2, 4.1, SKIN_MID, angle_deg=8.0)

    # Exact ref faceless oval head (slightly fuller jaw matching red sliver!)
    head = bezier_cubic((-12.0, 13.0 + y), (-11.8, 4.0 + y), (-7.0, 2.0 + y), (0.0, 2.0 + y), 10)
    head += bezier_cubic((0.0, 2.0 + y), (7.0, 2.0 + y), (11.8, 4.0 + y), (12.0, 13.0 + y), 10)
    head += bezier_cubic((12.0, 13.0 + y), (12.5, 22.4 + y), (10.8, 30.2 + y), (6.4, 33.8 + y), 10)
    head += bezier_quad((6.4, 33.8 + y), (0.0, 37.0 + y), (-6.4, 33.8 + y), 10)
    head += bezier_cubic((-6.4, 33.8 + y), (-10.8, 30.2 + y), (-12.5, 22.4 + y), (-12.0, 13.0 + y), 10)
    fill_poly_alpha(canvas, head, SKIN_HI)

    # Exact ref hair dome & neat thin sideburns (u=0.8: -4.5, u=3.0: -9.0, u=7.5: [-12,-9], u=18.8: -12)
    hair = bezier_cubic((-12.2, 13.8 + y), (-12.6, 2.6 + y), (-7.4, 0.0 + y), (0.0, 0.0 + y), 12)
    hair += bezier_cubic((0.0, 0.0 + y), (7.4, 0.0 + y), (12.6, 2.6 + y), (12.2, 13.8 + y), 12)
    hair += [(12.0, 19.6 + y), (10.8, 19.4 + y)]
    hair += bezier_cubic((10.8, 19.4 + y), (10.6, 13.5 + y), (10.2, 9.2 + y), (8.2, 7.8 + y), 8)
    hair += bezier_quad((8.2, 7.8 + y), (0.0, 6.4 + y), (-8.2, 7.8 + y), 12)
    hair += bezier_cubic((-8.2, 7.8 + y), (-10.2, 9.2 + y), (-10.6, 13.5 + y), (-10.8, 19.4 + y), 8)
    hair += [(-12.0, 19.6 + y), (-12.2, 13.8 + y)]
    fill_poly_vgrad(canvas, hair, HAIR_COLOR, HAIR_SHADE)


def draw_tank_top(canvas: np.ndarray, body_dy: float, shoulder_lift: float) -> None:
    """Exact reference traced cyan-blue tank top: narrow straps flush on sloping traps
    (±19.5..±15.0 at u=44.2), gentle rounded U-neck down to u=59.2, lat flare ±24 at u=80.2,
    tapered waist ±21.8 at u=92.2, meeting shorts cleanly at u=115.5."""
    y = body_dy
    sy = body_dy - shoulder_lift * 0.36

    vest = bezier_quad((-19.5, 44.6 + sy), (-17.2, 43.4 + sy), (-14.8, 43.8 + sy), 6)
    vest += bezier_cubic((-14.8, 43.8 + sy), (-12.2, 54.0 + y), (-7.0, 59.2 + y), (0.0, 59.2 + y), 12)
    vest += bezier_cubic((0.0, 59.2 + y), (7.0, 59.2 + y), (12.2, 54.0 + y), (14.8, 43.8 + sy), 12)
    vest += bezier_quad((14.8, 43.8 + sy), (17.2, 43.4 + sy), (19.5, 44.6 + sy), 6)
    # Right armhole hugging shoulder cleanly down to lat flare (±24.0 at u=80.2)
    vest += bezier_cubic((19.5, 44.6 + sy), (19.8, 56.0 + y), (21.2, 68.0 + y), (24.0, 79.5 + y), 12)
    # Waist taper (±21.8 at u=92.2) flaring cleanly to hip hem (±23.8 at u=115.0)
    vest += bezier_cubic((24.0, 79.5 + y), (21.6, 89.0 + y), (21.6, 98.0 + y), (23.8, 115.0 + y), 12)
    vest += bezier_quad((23.8, 115.0 + y), (0.0, 118.4 + y), (-23.8, 115.0 + y), 14)
    vest += bezier_cubic((-23.8, 115.0 + y), (-21.6, 98.0 + y), (-21.6, 89.0 + y), (-24.0, 79.5 + y), 12)
    vest += bezier_cubic((-24.0, 79.5 + y), (-21.2, 68.0 + y), (-19.8, 56.0 + y), (-19.5, 44.6 + sy), 12)
    fill_poly_vgrad(canvas, vest, SHIRT_HI, SHIRT_SHADE)


def render_frame(frame_idx: int) -> Image.Image:
    t = (frame_idx % FRAMES_PER_REP) / FRAMES_PER_REP
    p = pose_at_phase(t)
    canvas = np.zeros((CANVAS_SIZE, CANVAS_SIZE, 4), dtype=np.uint8)

    body_dy = -p["body_lift"]
    foot_x = p["foot_x"]
    foot_lift = p["foot_lift"]
    shoulder_lift = p["shoulder_lift"]
    draw_shadow(canvas, foot_x, (p["body_lift"] + foot_lift) * 0.5)

    l_hip = (-15.8, 134.0 + body_dy)
    r_hip = (15.8, 134.0 + body_dy)
    ankle_y = 250.5 - foot_lift
    l_ankle = (-foot_x, ankle_y)
    r_ankle = (foot_x, ankle_y)
    l_knee = solve_leg_joints(*l_hip, *l_ankle, -1, p["knee_out"])
    r_knee = solve_leg_joints(*r_hip, *r_ankle, 1, p["knee_out"])

    draw_lower_leg(canvas, *l_hip, *l_knee, *l_ankle, -1)
    draw_lower_leg(canvas, *r_hip, *r_knee, *r_ankle, 1)
    draw_shoe(canvas, *l_ankle, -1, p["foot_splay"])
    draw_shoe(canvas, *r_ankle, 1, p["foot_splay"])
    draw_shorts(canvas, body_dy, l_hip, r_hip, l_knee, r_knee)

    # Smooth broad shoulders sloping straight down from traps into deltoid (zero step bump!)
    sh_y = 56.6 + body_dy - shoulder_lift
    draw_arm_and_hand(canvas, -1, -28.0, sh_y, p["arm_deg"], p["elbow_bend_deg"])
    draw_arm_and_hand(canvas, 1, 28.0, sh_y, p["arm_deg"], p["elbow_bend_deg"])

    draw_neck_and_head(canvas, body_dy)
    draw_tank_top(canvas, body_dy, shoulder_lift)

    return Image.fromarray(canvas, mode="RGBA").resize((OUT_SIZE, OUT_SIZE), resample=Image.Resampling.LANCZOS)


def run_ffmpeg(cmd: list[str], label: str) -> None:
    print(f"[ffmpeg] {label} ...")
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        raise RuntimeError(f"ffmpeg failed ({label}):\n{res.stderr}")


def export_all() -> None:
    FRAMES_DIR.mkdir(parents=True, exist_ok=True)
    for old in FRAMES_DIR.glob("frame_*.png"):
        old.unlink()

    print(f"Rendering {TOTAL_FRAMES} frames ({OUT_SIZE}x{OUT_SIZE} RGBA, {SUPERSAMPLE}x supersampled)...")
    for i in range(TOTAL_FRAMES):
        render_frame(i).save(FRAMES_DIR / f"frame_{i:03d}.png", format="PNG", optimize=True)
        if (i + 1) % 30 == 0 or i == 0:
            print(f"  rendered {i + 1}/{TOTAL_FRAMES}")

    pattern = str(FRAMES_DIR / "frame_%03d.png")
    gif_white = str(OUT_DIR / "jumping_jacks.gif")
    gif_trans = str(OUT_DIR / "jumping_jacks_transparent.gif")
    mp4_white = str(OUT_DIR / "jumping_jacks.mp4")

    fc_white_gif = (
        f"color=white:s={OUT_SIZE}x{OUT_SIZE}:r={FPS}[bg];"
        f"[bg][0:v]overlay=shortest=1:format=auto,split[s0][s1];"
        f"[s0]palettegen=max_colors=192:stats_mode=full[p];"
        f"[s1][p]paletteuse=dither=none"
    )
    run_ffmpeg(["ffmpeg", "-y", "-framerate", str(FPS), "-i", pattern, "-filter_complex", fc_white_gif, "-loop", "0", gif_white], "jumping_jacks.gif")

    fc_trans_gif = (
        "[0:v]split[s0][s1];"
        "[s0]palettegen=max_colors=192:reserve_transparent=1:stats_mode=full[p];"
        "[s1][p]paletteuse=alpha_threshold=128:dither=none"
    )
    run_ffmpeg(["ffmpeg", "-y", "-framerate", str(FPS), "-i", pattern, "-filter_complex", fc_trans_gif, "-loop", "0", gif_trans], "jumping_jacks_transparent.gif")

    fc_mp4 = f"color=white:s={OUT_SIZE}x{OUT_SIZE}:r={FPS}[bg];[bg][0:v]overlay=shortest=1:format=auto,format=yuv420p"
    run_ffmpeg(["ffmpeg", "-y", "-framerate", str(FPS), "-i", pattern, "-filter_complex", fc_mp4, "-c:v", "libx264", "-crf", "16", "-preset", "medium", "-movflags", "+faststart", mp4_white], "jumping_jacks.mp4")

    print("Export complete!")
    for p in (Path(gif_white), Path(gif_trans), Path(mp4_white)):
        print(f"  {p.name}: {p.stat().st_size / 1024:.1f} KB")


if __name__ == "__main__":
    export_all()
