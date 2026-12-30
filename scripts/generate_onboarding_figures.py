"""Generate crisp, tightly cropped, equal-height standing 2D flat-vector athlete
portraits for the onboarding screens (Welcome, Gender picker, Focus area guide):
  - android/app/src/main/res/drawable-nodpi/onb_male_standing.png   (520x1040 RGBA)
  - android/app/src/main/res/drawable-nodpi/onb_female_standing.png (520x1040 RGBA)
Also prints exact normalized (fx, fy) anatomical anchor points for the 4 focus
leader-line dots (Arm, Chest, Abs, Leg) and writes a visual verification sheet
to scratch/onb_figures_verify.png.
"""

from __future__ import annotations

import json
import math
import sys
from pathlib import Path

import cv2
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "scripts"))
import generate_jumping_jacks as jj  # noqa: E402

DRAWABLE_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
SCRATCH_DIR = Path(r"C:\Users\pc\.gemini\antigravity\brain\be670e3f-370a-43f6-b5b5-79d33b56515c\scratch")

TARGET_W = 520
TARGET_H = 1040
HEAD_TOP_PX = 26      # Hair top in final 520x1040 image
SHOE_BOT_PX = 992     # Sole bottom in final 520x1040 image (shadow rests around 972-1014)


def rgba(hex_color: str, alpha: int = 255) -> tuple[int, int, int, int]:
    h = hex_color.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def render_hi_canvas_male() -> tuple[np.ndarray, dict[str, tuple[float, float]]]:
    """Render male standing pose (t=0) at high supersampling using exact jj routines."""
    ss = 3
    size = 800 * ss  # 2400x2400
    jj.SUPERSAMPLE = ss
    jj.CANVAS_SIZE = size
    jj.CHAR_SCALE = 1.84 * ss
    jj.CENTER_X = size * 0.5
    jj.GROUND_Y = 706.0 * ss

    p = jj.pose_at_phase(0.0)
    canvas = np.zeros((size, size, 4), dtype=np.uint8)

    body_dy = -p["body_lift"]
    foot_x = p["foot_x"]
    foot_lift = p["foot_lift"]
    shoulder_lift = p["shoulder_lift"]
    jj.draw_shadow(canvas, foot_x, 0.0)

    l_hip = (-15.8, 134.0 + body_dy)
    r_hip = (15.8, 134.0 + body_dy)
    ankle_y = 250.5 - foot_lift
    l_ankle = (-foot_x, ankle_y)
    r_ankle = (foot_x, ankle_y)
    l_knee = jj.solve_leg_joints(*l_hip, *l_ankle, -1, p["knee_out"])
    r_knee = jj.solve_leg_joints(*r_hip, *r_ankle, 1, p["knee_out"])

    jj.draw_lower_leg(canvas, *l_hip, *l_knee, *l_ankle, -1)
    jj.draw_lower_leg(canvas, *r_hip, *r_knee, *r_ankle, 1)
    jj.draw_shoe(canvas, *l_ankle, -1, p["foot_splay"])
    jj.draw_shoe(canvas, *r_ankle, 1, p["foot_splay"])
    jj.draw_shorts(canvas, body_dy, l_hip, r_hip, l_knee, r_knee)

    sh_y = 56.6 + body_dy - shoulder_lift
    jj.draw_arm_and_hand(canvas, -1, -28.0, sh_y, p["arm_deg"], p["elbow_bend_deg"])
    jj.draw_arm_and_hand(canvas, 1, 28.0, sh_y, p["arm_deg"], p["elbow_bend_deg"])

    jj.draw_neck_and_head(canvas, body_dy)
    jj.draw_tank_top(canvas, body_dy, shoulder_lift)

    # Exact unit-space anatomical anchors for leader dots (matches viewer-left card connectors)
    anchors_u = {
        "Arm": (-34.5, 75.5 + body_dy),     # outer left upper bicep
        "Chest": (-2.0, 78.0 + body_dy),    # center pec inside blue tank
        "Abs": (0.0, 102.5 + body_dy),      # mid-abs core inside blue tank
        "Leg": (-17.5, 208.0),              # front left shin/calf
    }
    return canvas, anchors_u


def draw_smooth_limb(
    canvas: np.ndarray,
    pts_center: list[tuple[float, float]],
    radii: list[float],
    color: tuple[int, int, int, int],
    shade_color: tuple[int, int, int, int] | None = None,
    shade_side: int = -1,
) -> None:
    """Build a crisp tapered limb polygon with Catmull-Rom smooth centerline."""
    dense = jj.catmull_rom_open(pts_center, samples_per_seg=10)
    # Interpolate radius smoothly along dense curve
    n_orig = len(pts_center)
    n_dense = len(dense)
    r_dense: list[float] = []
    for i in range(n_dense):
        u = (i / max(1, n_dense - 1)) * (n_orig - 1)
        idx = min(n_orig - 2, int(u))
        frac = u - idx
        r_dense.append(radii[idx] * (1.0 - frac) + radii[idx + 1] * frac)

    left_side: list[tuple[float, float]] = []
    right_side: list[tuple[float, float]] = []
    for i, (cx, cy) in enumerate(dense):
        if i == 0:
            tx, ty = dense[1][0] - cx, dense[1][1] - cy
        elif i == n_dense - 1:
            tx, ty = cx - dense[i - 1][0], cy - dense[i - 1][1]
        else:
            tx, ty = dense[i + 1][0] - dense[i - 1][0], dense[i + 1][1] - dense[i - 1][1]
        ux, uy = jj.unit_vec(tx, ty)
        nx, ny = -uy, ux  # perpendicular
        r = r_dense[i]
        left_side.append((cx + nx * r, cy + ny * r))
        right_side.append((cx - nx * r, cy - ny * r))

    poly = left_side + list(reversed(right_side))
    jj.fill_poly_alpha(canvas, poly, color)

    if shade_color is not None:
        # Soft contour strip on one edge
        strip_a = []
        strip_b = []
        for i, (cx, cy) in enumerate(dense):
            if i == 0:
                tx, ty = dense[1][0] - cx, dense[1][1] - cy
            elif i == n_dense - 1:
                tx, ty = cx - dense[i - 1][0], cy - dense[i - 1][1]
            else:
                tx, ty = dense[i + 1][0] - dense[i - 1][0], dense[i + 1][1] - dense[i - 1][1]
            ux, uy = jj.unit_vec(tx, ty)
            nx, ny = (-uy * shade_side, ux * shade_side)
            r = r_dense[i]
            strip_a.append((cx + nx * r * 0.56, cy + ny * r * 0.56))
            strip_b.append((cx + nx * r, cy + ny * r))
        jj.fill_poly_alpha(canvas, strip_a + list(reversed(strip_b)), shade_color)


def draw_female_sneaker(
    canvas: np.ndarray,
    ankle: tuple[float, float],
    toe_dir: float,
    angle_deg: float,
    heel_up: bool = False,
) -> None:
    """White athletic sneaker with crisp soft-pink accent matching PDF p.1 energy."""
    rad = math.radians(angle_deg)
    ca, sa = math.cos(rad), math.sin(rad)
    ax, ay = ankle

    def spt(lx: float, ly: float) -> tuple[float, float]:
        ox = toe_dir * lx
        return (ax + ox * ca - ly * sa, ay + ox * sa + ly * ca)

    # Color palette
    white_hi = rgba("#F7F9FC")
    white_mid = rgba("#E2E6EF")
    sole_col = rgba("#CDD3DE")
    pink_acc = rgba("#F292A2")
    lace_col = rgba("#BFC6D4")

    if heel_up:
        # Tiptoe side/three-quarter sneaker for graceful contrapposto bent leg
        body = jj.bezier_cubic(spt(-5.5, -1.0), spt(-7.5, 4.0), spt(-6.8, 10.5), spt(-2.5, 16.5), 10)
        body += jj.bezier_cubic(spt(-2.5, 16.5), spt(2.0, 22.8), spt(8.0, 25.5), spt(11.8, 22.6), 10)
        body += jj.bezier_cubic(spt(11.8, 22.6), spt(13.8, 19.6), spt(11.5, 13.0), spt(7.2, 6.0), 10)
        body += jj.bezier_cubic(spt(7.2, 6.0), spt(5.5, 2.2), spt(4.5, 0.2), spt(3.8, -1.2), 8)
        body += jj.bezier_quad(spt(3.8, -1.2), spt(-1.0, 2.4), spt(-5.5, -1.0), 8)
        jj.fill_poly_alpha(canvas, body, sole_col)

        upper = jj.bezier_cubic(spt(-4.8, -0.6), spt(-6.4, 3.8), spt(-5.2, 9.6), spt(-1.0, 15.2), 10)
        upper += jj.bezier_cubic(spt(-1.0, 15.2), spt(3.2, 20.6), spt(8.2, 22.8), spt(10.8, 20.4), 10)
        upper += jj.bezier_cubic(spt(10.8, 20.4), spt(12.2, 17.8), spt(10.0, 12.2), spt(6.2, 5.8), 10)
        upper += jj.bezier_cubic(spt(6.2, 5.8), spt(4.8, 2.4), spt(4.0, 0.5), spt(3.4, -0.8), 8)
        upper += jj.bezier_quad(spt(3.4, -0.8), spt(-0.8, 2.6), spt(-4.8, -0.6), 8)
        jj.fill_poly_vgrad(canvas, upper, white_hi, white_mid)

        # Soft-pink heel tab & lace stripe
        heel = jj.bezier_cubic(spt(-5.0, 0.5), spt(-5.8, 3.5), spt(-4.8, 6.6), spt(-2.5, 7.6), 8)
        heel += jj.bezier_quad(spt(-2.5, 7.6), spt(-1.4, 3.5), spt(-1.8, 0.8), 6)
        jj.fill_poly_alpha(canvas, heel, pink_acc)
        jj.fill_poly_alpha(canvas, [spt(2.4, 6.5), spt(4.2, 5.8), spt(7.2, 11.4), spt(5.5, 12.4)], pink_acc)
        jj.fill_poly_alpha(canvas, [spt(4.0, 10.6), spt(6.6, 10.0), spt(7.2, 11.2), spt(4.6, 11.8)], lace_col)
    else:
        # Planted athletic sneaker facing gently outward
        sole = jj.bezier_cubic(spt(-5.8, 10.8), spt(-7.4, 17.6), spt(-5.2, 21.8), spt(2.4, 22.0), 10)
        sole += jj.bezier_cubic(spt(2.4, 22.0), spt(10.0, 21.8), spt(14.0, 18.8), spt(12.8, 12.8), 10)
        sole += jj.bezier_cubic(spt(12.8, 12.8), spt(11.4, 8.2), spt(8.2, 5.0), spt(5.8, 0.6), 8)
        sole += jj.bezier_quad(spt(5.8, 0.6), spt(0.0, 3.4), spt(-5.4, 0.8), 8)
        jj.fill_poly_alpha(canvas, sole, sole_col)

        upper = jj.bezier_cubic(spt(-5.2, 10.0), spt(-6.6, 16.0), spt(-4.6, 19.6), spt(2.4, 19.8), 10)
        upper += jj.bezier_cubic(spt(2.4, 19.8), spt(9.0, 19.6), spt(12.4, 16.8), spt(11.4, 11.6), 10)
        upper += jj.bezier_cubic(spt(11.4, 11.6), spt(10.2, 7.6), spt(7.4, 4.5), spt(5.4, 0.2), 8)
        upper += jj.bezier_quad(spt(5.4, 0.2), spt(0.0, 3.0), spt(-5.0, 0.4), 8)
        jj.fill_poly_vgrad(canvas, upper, white_hi, white_mid)

        # Pink collar & side stripe
        collar = jj.bezier_quad(spt(-5.0, 0.8), spt(0.0, 3.6), spt(5.3, 0.6), 10)
        collar += jj.bezier_quad(spt(5.3, 0.6), spt(0.0, 6.2), spt(-5.0, 0.8), 10)
        jj.fill_poly_alpha(canvas, collar, pink_acc)
        jj.fill_poly_alpha(canvas, [spt(0.0, 10.0), spt(6.2, 9.2), spt(7.8, 11.6), spt(1.6, 12.6)], pink_acc)
        jj.fill_poly_alpha(canvas, [spt(2.0, 7.8), spt(6.8, 7.2), spt(7.2, 8.6), spt(2.4, 9.2)], lace_col)


def render_hi_canvas_female() -> tuple[np.ndarray, dict[str, tuple[float, float]]]:
    """Render graceful, sculpted, athletic standing 2D vector female athlete
    matching the exact craft, clean flat vector identity, height, and baseline
    of our male athlete."""
    ss = 3
    size = 800 * ss  # 2400x2400
    jj.SUPERSAMPLE = ss
    jj.CANVAS_SIZE = size
    jj.CHAR_SCALE = 1.84 * ss
    jj.CENTER_X = size * 0.5
    jj.GROUND_Y = 706.0 * ss

    canvas = np.zeros((size, size, 4), dtype=np.uint8)

    # Cohesive palette paired with male athlete
    skin_hi = rgba("#FEC2AA")
    skin_mid = rgba("#F4B297")
    skin_sh = (232, 160, 132, 88)
    hair_top = rgba("#3B3436")
    hair_bot = rgba("#2A2427")
    tie_col = rgba("#1E222A")
    bra_top = rgba("#232934")
    bra_bot = rgba("#151A22")
    trim_col = rgba("#F0F4FA")
    shorts_top = rgba("#1B232E")
    shorts_bot = rgba("#121821")

    # Ground shadow spanning cleanly beneath planted foot + poised tiptoe
    jj.fill_ellipse_alpha(canvas, -2.0, 268.2, 46.0, 8.8, (130, 132, 136, 56))

    # --- Ponytail (drawn behind head/shoulders, sweeping gracefully to viewer right) ---
    pony_center = [
        (8.6, 12.0),
        (16.6, 13.6),
        (25.0, 22.0),
        (32.5, 33.8),
        (39.4, 46.5),
        (43.6, 56.5),
    ]
    pony_radii = [4.0, 6.0, 7.2, 5.8, 3.2, 0.8]
    draw_smooth_limb(canvas, pony_center, pony_radii, hair_top, hair_bot, shade_side=1)
    sheen_c = [(18.4, 15.4), (25.6, 22.8), (32.4, 33.6), (37.8, 43.4)]
    draw_smooth_limb(canvas, sheen_c, [1.4, 1.9, 1.3, 0.5], (95, 86, 90, 90))
    jj.fill_ellipse_alpha(canvas, 10.4, 12.2, 3.6, 5.0, tie_col, angle_deg=18.0)

    # --- Back/Raised Arm (viewer right, smooth continuous curve with round shoulder & elbow caps!) ---
    r_sh = (20.2, 54.5)
    r_elbow = (38.8, 75.5)
    r_wrist = (45.2, 43.0)
    jj.fill_ellipse_alpha(canvas, r_sh[0], r_sh[1], 7.4, 7.6, skin_hi, angle_deg=35.0)
    draw_smooth_limb(
        canvas,
        [r_sh, (29.8, 66.2), r_elbow, (43.4, 60.0), r_wrist],
        [7.2, 6.0, 5.4, 4.9, 3.5],
        skin_hi,
        skin_sh,
        shade_side=1,
    )
    # Soft elbow cap & forearm fill so inner bend has ZERO notch or gap
    jj.fill_ellipse_alpha(canvas, r_elbow[0], r_elbow[1], 5.6, 5.5, skin_hi)
    # Extra inner elbow soft curve to ensure continuous natural bend
    r_fore = jj.bezier_cubic((34.2, 73.2), (38.5, 79.8), (44.0, 77.6), (45.6, 68.0), 8)
    r_fore += [(42.6, 64.0), (35.5, 69.0)]
    jj.fill_poly_alpha(canvas, r_fore, skin_hi)
    # Slender wrist + hand softly cupping ponytail edge
    r_hand = jj.bezier_cubic((42.0, 43.4), (40.8, 36.2), (39.0, 32.0), (36.8, 31.2), 10)
    r_hand += jj.bezier_cubic((36.8, 31.2), (38.6, 35.6), (40.6, 37.2), (43.6, 35.2), 8)
    r_hand += jj.bezier_cubic((43.6, 35.2), (46.8, 34.8), (47.8, 38.8), (47.6, 43.8), 8)
    jj.fill_poly_alpha(canvas, r_hand, skin_hi)

    # --- Legs (Continuous smooth anatomical paths — ZERO knee notches or flat caps!) ---
    # Viewer's RIGHT leg (planted strong, sculpted quad, knee, calf, tapered ankle)
    r_hip = (10.8, 130.0)
    r_knee = (14.4, 194.5)
    r_ankle = (15.4, 251.2)
    draw_smooth_limb(
        canvas,
        [r_hip, (13.0, 162.0), r_knee, (16.4, 214.0), (15.8, 235.0), r_ankle],
        [14.2, 12.2, 8.7, 10.6, 7.1, 4.8],
        skin_hi,
        skin_sh,
        shade_side=-1,
    )

    # Viewer's LEFT leg (SINGLE continuous bent contrapposto leg + smooth round knee cap!)
    l_hip = (-10.2, 130.0)
    l_knee = (-31.6, 189.0)
    l_ankle = (-5.8, 241.0)
    draw_smooth_limb(
        canvas,
        [l_hip, (-23.6, 159.0), (-31.2, 186.0), (-29.8, 196.0), (-23.2, 214.0), (-13.6, 230.0), l_ankle],
        [14.2, 12.2, 8.9, 8.9, 10.1, 6.6, 4.7],
        skin_hi,
        skin_sh,
        shade_side=1,
    )
    # Round patella knee cap to guarantee silky smooth outer knee silhouette
    jj.fill_ellipse_alpha(canvas, -30.8, 189.8, 8.8, 9.2, skin_hi)

    # Sneakers
    draw_female_sneaker(canvas, r_ankle, toe_dir=1.0, angle_deg=3.0, heel_up=False)
    draw_female_sneaker(canvas, l_ankle, toe_dir=-1.0, angle_deg=-26.0, heel_up=True)

    # --- Torso: slender waist tucked strictly inside bra & shorts (zero beige sliver!) ---
    torso = jj.bezier_cubic((-16.0, 56.0), (-17.4, 70.0), (-16.2, 80.0), (-13.8, 92.0), 10)  # left waist in
    torso += jj.bezier_cubic((-13.8, 92.0), (-12.6, 102.0), (-16.2, 111.0), (-18.0, 120.0), 10)  # left hip tucked inside shorts
    torso += jj.bezier_quad((-18.0, 120.0), (0.0, 123.0), (18.0, 120.0), 10)
    torso += jj.bezier_cubic((18.0, 120.0), (16.2, 111.0), (12.6, 102.0), (13.8, 92.0), 10)  # right hip tucked inside shorts
    torso += jj.bezier_cubic((13.8, 92.0), (16.2, 80.0), (17.4, 70.0), (16.0, 56.0), 10)
    torso += jj.bezier_quad((16.0, 56.0), (0.0, 52.0), (-16.0, 56.0), 8)
    jj.fill_poly_alpha(canvas, torso, skin_hi)

    # Soft inner waist shadow clipped nicely inside torso
    abs_sh_l = jj.bezier_cubic((-12.8, 86.0), (-11.0, 94.0), (-12.0, 102.0), (-14.2, 111.0), 8)
    abs_sh_l += jj.bezier_quad((-14.2, 111.0), (-16.6, 102.0), (-15.8, 86.5), 8)
    jj.fill_poly_alpha(canvas, abs_sh_l, (232, 160, 132, 50))
    abs_sh_r = jj.bezier_cubic((12.8, 86.0), (11.0, 94.0), (12.0, 102.0), (14.2, 111.0), 8)
    abs_sh_r += jj.bezier_quad((14.2, 111.0), (16.6, 102.0), (15.8, 86.5), 8)
    jj.fill_poly_alpha(canvas, abs_sh_r, (232, 160, 132, 50))

    # --- High-waisted athletic shorts ---
    l_leg_s = jj.bezier_cubic((-21.0, 116.5), (-25.2, 128.0), (-30.0, 141.0), (-32.4, 149.2), 10)
    l_leg_s += jj.bezier_quad((-32.4, 149.2), (-20.4, 156.4), (-6.6, 153.2), 10)
    l_leg_s += jj.bezier_cubic((-6.6, 153.2), (-3.8, 145.0), (-2.0, 140.0), (0.0, 139.0), 8)
    l_leg_s += jj.bezier_quad((0.0, 139.0), (-11.0, 128.0), (-21.0, 116.5), 8)
    jj.fill_poly_vgrad(canvas, l_leg_s, shorts_top, shorts_bot)

    r_leg_s = jj.bezier_cubic((21.0, 116.5), (23.6, 128.0), (24.6, 141.0), (24.4, 152.0), 10)
    r_leg_s += jj.bezier_quad((24.4, 152.0), (12.4, 156.2), (1.0, 151.0), 10)
    r_leg_s += jj.bezier_cubic((1.0, 151.0), (0.4, 144.0), (0.0, 140.0), (0.0, 139.0), 8)
    r_leg_s += jj.bezier_quad((0.0, 139.0), (11.0, 128.0), (21.0, 116.5), 8)
    jj.fill_poly_vgrad(canvas, r_leg_s, shorts_top, shorts_bot)

    pelvis = jj.bezier_quad((-19.0, 114.2), (0.0, 117.4), (19.0, 114.2), 10)
    pelvis += jj.bezier_cubic((19.0, 114.2), (22.6, 122.0), (24.0, 130.0), (24.2, 139.0), 10)
    pelvis += jj.bezier_quad((24.2, 139.0), (12.0, 144.0), (0.0, 140.2), 8)
    pelvis += jj.bezier_quad((0.0, 140.2), (-12.0, 144.0), (-24.8, 137.0), 8)
    pelvis += jj.bezier_cubic((-24.8, 137.0), (-22.4, 127.0), (-20.8, 120.5), (-19.0, 114.2), 10)
    jj.fill_poly_vgrad(canvas, pelvis, shorts_top, shorts_bot)
    wb = jj.bezier_quad((-18.8, 114.2), (0.0, 117.4), (18.8, 114.2), 10)
    wb += jj.bezier_quad((18.8, 119.0), (0.0, 122.0), (-19.4, 119.0), 10)
    jj.fill_poly_alpha(canvas, wb, rgba("#25303F"))

    # --- Neck, smooth sloping shoulders, collarbone, sleek head ---
    neck_sh_poly = [(-7.4, 28.0), (7.4, 28.0)]
    neck_sh_poly += jj.bezier_cubic((7.4, 28.0), (7.2, 36.2), (8.2, 41.2), (14.4, 44.6), 8)
    neck_sh_poly += jj.bezier_cubic((14.4, 44.6), (20.4, 46.6), (23.8, 50.0), (24.8, 56.5), 10)
    neck_sh_poly += [(16.0, 62.0), (-16.0, 62.0)]
    neck_sh_poly += jj.bezier_cubic((-24.8, 56.5), (-23.8, 50.0), (-20.4, 46.6), (-14.4, 44.6), 10)
    neck_sh_poly += jj.bezier_cubic((-14.4, 44.6), (-8.2, 41.2), (-7.2, 36.2), (-7.4, 28.0), 8)
    jj.fill_poly_alpha(canvas, neck_sh_poly, skin_hi)

    # Very subtle chin-to-neck depth shadow
    neck_s = jj.bezier_quad((-7.2, 30.0), (0.0, 34.0), (7.2, 30.0), 8)
    neck_s += jj.bezier_quad((7.2, 30.0), (7.4, 38.0), (8.0, 41.0), 6)
    neck_s += jj.bezier_quad((8.0, 41.0), (0.0, 45.2), (-8.0, 41.0), 8)
    neck_s += jj.bezier_quad((-8.0, 41.0), (-7.4, 38.0), (-7.2, 30.0), 6)
    jj.fill_poly_alpha(canvas, neck_s, (230, 158, 130, 108))

    jj.fill_ellipse_alpha(canvas, -10.8, 22.0, 1.9, 3.6, skin_mid, angle_deg=-6.0)
    jj.fill_ellipse_alpha(canvas, 10.8, 22.0, 1.9, 3.6, skin_mid, angle_deg=6.0)

    head = jj.bezier_cubic((-10.6, 13.0), (-10.4, 3.8), (-6.2, 1.4), (0.0, 1.4), 10)
    head += jj.bezier_cubic((0.0, 1.4), (6.2, 1.4), (10.4, 3.8), (10.6, 13.0), 10)
    head += jj.bezier_cubic((10.6, 13.0), (11.0, 22.0), (8.6, 29.8), (4.6, 33.4), 10)
    head += jj.bezier_quad((4.6, 33.4), (0.0, 35.8), (-4.6, 33.4), 10)
    head += jj.bezier_cubic((-4.6, 33.4), (-8.6, 29.8), (-11.0, 22.0), (-10.6, 13.0), 10)
    jj.fill_poly_alpha(canvas, head, skin_hi)

    hair = jj.bezier_cubic((-11.0, 15.2), (-11.8, 2.2), (-6.8, -0.4), (0.0, -0.4), 12)
    hair += jj.bezier_cubic((0.0, -0.4), (6.8, -0.4), (11.8, 2.2), (11.2, 15.2), 12)
    hair += [(10.8, 20.6), (9.8, 19.6)]
    hair += jj.bezier_cubic((9.8, 19.6), (9.5, 13.2), (8.6, 8.8), (5.5, 7.6), 8)
    hair += jj.bezier_quad((5.5, 7.6), (0.0, 6.2), (-5.5, 7.6), 10)
    hair += jj.bezier_cubic((-5.5, 7.6), (-8.6, 8.8), (-9.5, 13.2), (-9.8, 19.6), 8)
    hair += [(-10.8, 20.6), (-11.0, 15.2)]
    jj.fill_poly_vgrad(canvas, hair, hair_top, hair_bot)

    # --- Front/Left Arm (drawn BEFORE bra so shoulder flows seamlessly into strap!) ---
    l_sh = (-20.2, 54.5)
    l_elbow = (-32.4, 86.2)
    l_wrist = (-19.2, 117.0)
    jj.fill_ellipse_alpha(canvas, l_sh[0], l_sh[1], 7.4, 7.6, skin_hi, angle_deg=-25.0)
    draw_smooth_limb(
        canvas,
        [l_sh, (-28.2, 70.5), l_elbow, (-27.0, 102.0), l_wrist],
        [7.2, 6.2, 5.4, 4.9, 3.6],
        skin_hi,
        skin_sh,
        shade_side=-1,
    )
    jj.fill_ellipse_alpha(canvas, l_elbow[0], l_elbow[1], 5.6, 5.5, skin_hi)
    l_hand = jj.bezier_cubic((-21.0, 115.6), (-18.0, 120.0), (-16.2, 124.2), (-14.0, 125.0), 8)
    l_hand += jj.bezier_cubic((-14.0, 125.0), (-13.2, 122.4), (-16.2, 118.4), (-17.4, 114.6), 8)
    jj.fill_poly_alpha(canvas, l_hand, skin_hi)

    # --- Fitted black sports bra with crisp white side/strap athletic trim ---
    bra = jj.bezier_quad((-16.2, 46.2), (-14.2, 45.2), (-11.6, 46.0), 6)
    bra += jj.bezier_cubic((-11.6, 46.0), (-9.4, 57.5), (-5.0, 63.2), (0.0, 63.2), 12)
    bra += jj.bezier_cubic((0.0, 63.2), (5.0, 63.2), (9.4, 57.5), (11.6, 46.0), 12)
    bra += jj.bezier_quad((11.6, 46.0), (14.2, 45.2), (16.2, 46.2), 6)
    bra += jj.bezier_cubic((16.2, 46.2), (17.2, 57.5), (19.6, 68.0), (18.8, 84.5), 10)
    bra += jj.bezier_quad((18.8, 84.5), (0.0, 86.4), (-18.8, 84.5), 12)
    bra += jj.bezier_cubic((-18.8, 84.5), (-19.6, 68.0), (-17.2, 57.5), (-16.2, 46.2), 10)
    jj.fill_poly_vgrad(canvas, bra, bra_top, bra_bot)

    l_trim = jj.bezier_cubic((-16.2, 46.6), (-17.0, 58.0), (-19.0, 68.2), (-18.2, 84.2), 8)
    l_trim += jj.bezier_cubic((-15.0, 84.5), (-15.8, 69.2), (-14.6, 58.0), (-14.2, 46.6), 8)
    jj.fill_poly_alpha(canvas, l_trim, trim_col)
    r_trim = jj.bezier_cubic((16.2, 46.6), (17.0, 58.0), (19.0, 68.2), (18.2, 84.2), 8)
    r_trim += jj.bezier_cubic((15.0, 84.5), (15.8, 69.2), (14.6, 58.0), (14.2, 46.6), 8)
    jj.fill_poly_alpha(canvas, r_trim, trim_col)
    jj.fill_poly_alpha(canvas, [(-18.6, 79.8), (18.6, 79.8), (18.8, 84.4), (-18.8, 84.4)], rgba("#0F141B"))

    anchors_u = {
        "Arm": (-28.6, 74.5),     # viewer-left upper arm
        "Chest": (-1.5, 74.5),    # center sports bra chest
        "Abs": (0.0, 101.0),      # exposed toned midriff/abs
        "Leg": (-24.0, 210.0),    # viewer-left bent shin/calf
    }
    return canvas, anchors_u


def fit_and_crop(
    canvas: np.ndarray,
    anchors_u: dict[str, tuple[float, float]],
    out_path: Path,
) -> dict[str, list[float]]:
    """Crop tightly to hair top & shoe sole baseline (excluding empty air) and
    place centered on a uniform 520x1040 RGBA canvas so Male & Female share
    EXACTLY the same vertical height and ground baseline."""
    # Exact pixel positions of hair_top (u=0.0) and shoe_bottom (u=273.0)
    _, py_top_ref = jj.to_px(0.0, 0.0)
    _, py_bot_ref = jj.to_px(0.0, 273.0)

    # Check horizontal bounds from visible body pixels (ignore faint shadow edges < alpha 40)
    alpha = canvas[:, :, 3]
    ys, xs = np.where(alpha > 12)
    x_min, x_max = int(xs.min()), int(xs.max())
    y_min, y_max = int(ys.min()), int(ys.max())

    # Use uniform scale determined by exact anatomical height (hair top -> sole bottom)
    body_h_src = py_bot_ref - py_top_ref
    target_body_h = SHOE_BOT_PX - HEAD_TOP_PX
    scale = target_body_h / body_h_src

    # Check if horizontal width would exceed canvas; shrink slightly if ever needed
    body_w_src = (x_max - x_min + 1)
    max_w_allowed = TARGET_W - 24
    if body_w_src * scale > max_w_allowed:
        scale = max_w_allowed / body_w_src

    # Compute source crop centered horizontally around the athlete's visual center x_mid
    # (keep torso center aligned near canvas center so left/right balance feels natural!)
    x_center_src = (x_min + x_max) * 0.5
    crop_w_src = TARGET_W / scale
    crop_h_src = TARGET_H / scale
    src_x0 = x_center_src - crop_w_src * 0.5
    src_y0 = py_top_ref - HEAD_TOP_PX / scale

    # Paste safely using PIL with high-quality Lanczos resampling
    src_img = Image.fromarray(canvas, mode="RGBA")
    sx0 = int(round(src_x0))
    sy0 = int(round(src_y0))
    sx1 = int(round(src_x0 + crop_w_src))
    sy1 = int(round(src_y0 + crop_h_src))

    # Pad if crop box extends past canvas edges
    pad_l = max(0, -sx0)
    pad_t = max(0, -sy0)
    pad_r = max(0, sx1 - canvas.shape[1])
    pad_b = max(0, sy1 - canvas.shape[0])
    if any((pad_l, pad_t, pad_r, pad_b)):
        padded = Image.new("RGBA", (canvas.shape[1] + pad_l + pad_r, canvas.shape[0] + pad_t + pad_b), (0, 0, 0, 0))
        padded.paste(src_img, (pad_l, pad_t))
        cropped = padded.crop((sx0 + pad_l, sy0 + pad_t, sx1 + pad_l, sy1 + pad_t))
    else:
        cropped = src_img.crop((sx0, sy0, sx1, sy1))

    final_img = cropped.resize((TARGET_W, TARGET_H), resample=Image.Resampling.LANCZOS)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    final_img.save(out_path, format="PNG", optimize=True)

    # Convert unit-space landmarks to normalized [0..1] fractions inside final 520x1040 PNG
    norm_anchors: dict[str, list[float]] = {}
    for name, (ux, uy) in anchors_u.items():
        px, py = jj.to_px(ux, uy)
        fx = (px - src_x0) / crop_w_src
        fy = (py - src_y0) / crop_h_src
        norm_anchors[name] = [round(fx, 4), round(fy, 4)]

    print(f"Saved {out_path.name} ({TARGET_W}x{TARGET_H}, {out_path.stat().st_size / 1024:.1f} KB)")
    print(f"  src bbox x=[{x_min},{x_max}] y=[{y_min},{y_max}], body_h_src={body_h_src:.1f}, scale={scale:.4f}")
    print(f"  anchors={json.dumps(norm_anchors)}")
    return norm_anchors


def build_verify_sheet(
    male_path: Path,
    female_path: Path,
    male_anchors: dict[str, list[float]],
    female_anchors: dict[str, list[float]],
    out_path: Path,
) -> None:
    """Create side-by-side white preview + leader-dot alignment check."""
    male = Image.open(male_path).convert("RGBA")
    female = Image.open(female_path).convert("RGBA")

    sheet_w = 2200
    sheet_h = 1140
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (255, 255, 255, 255))
    draw = ImageDraw.Draw(sheet)

    # Subtle baseline guides to confirm identical hair-top & shoe-bottom alignment!
    y_off = 50
    draw.line([(20, y_off + HEAD_TOP_PX), (sheet_w - 20, y_off + HEAD_TOP_PX)], fill=(200, 220, 255, 255), width=2)
    draw.line([(20, y_off + SHOE_BOT_PX), (sheet_w - 20, y_off + SHOE_BOT_PX)], fill=(200, 220, 255, 255), width=2)

    # Left half: clean Gender picker comparison (Male | Female)
    sheet.alpha_composite(male, (40, y_off))
    sheet.alpha_composite(female, (560, y_off))
    draw.line([(1100, 20), (1100, sheet_h - 20)], fill=(220, 224, 232, 255), width=3)

    # Right half: Focus area dot verification overlay
    def draw_dots(img_x: int, img: Image.Image, anchors: dict[str, list[float]], tag: str) -> None:
        sheet.alpha_composite(img, (img_x, y_off))
        for k, (fx, fy) in anchors.items():
            cx = img_x + int(round(fx * TARGET_W))
            cy = y_off + int(round(fy * TARGET_H))
            # Draw horizontal leader line from left edge simulating Focus card connector
            draw.line([(img_x - 30, cy), (cx, cy)], fill=(175, 182, 195, 255), width=3)
            draw.ellipse([cx - 10, cy - 10, cx + 10, cy + 10], fill=(255, 255, 255, 255))
            draw.ellipse([cx - 6, cy - 6, cx + 6, cy + 6], fill=(16, 21, 33, 255))
            draw.text((img_x - 75, cy - 8), k, fill=(16, 21, 33, 255))
        draw.text((img_x + TARGET_W // 2 - 40, 18), tag, fill=(13, 114, 255, 255))

    draw_dots(1180, male, male_anchors, "MALE DOTS")
    draw_dots(1690, female, female_anchors, "FEMALE DOTS")
    draw.text((250, 18), "MALE", fill=(16, 21, 33, 255))
    draw.text((770, 18), "FEMALE", fill=(16, 21, 33, 255))

    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.convert("RGB").save(out_path, format="PNG", optimize=True)
    print(f"Saved verification sheet: {out_path}")


def main() -> None:
    male_canvas, male_anchors_u = render_hi_canvas_male()
    male_out = DRAWABLE_DIR / "onb_male_standing.png"
    male_anchors = fit_and_crop(male_canvas, male_anchors_u, male_out)

    female_canvas, female_anchors_u = render_hi_canvas_female()
    female_out = DRAWABLE_DIR / "onb_female_standing.png"
    female_anchors = fit_and_crop(female_canvas, female_anchors_u, female_out)

    build_verify_sheet(
        male_out,
        female_out,
        male_anchors,
        female_anchors,
        SCRATCH_DIR / "onb_figures_verify.png",
    )


if __name__ == "__main__":
    main()
