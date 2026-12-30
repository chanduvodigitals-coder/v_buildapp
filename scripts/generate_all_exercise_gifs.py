"""Generate crisp transparent animated GIFs (res/raw/anim_*.gif) and static
hero thumbnails (res/drawable-nodpi/thumb_ex_*.png) for ALL 21 ExerciseAnimType
values in the Android Home Workout app, using the exact sculpted v3 athlete style.
"""

from __future__ import annotations

import math
import subprocess
import sys
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import generate_jumping_jacks as jj

ROOT = Path(__file__).resolve().parent.parent
RAW_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "raw"
THUMB_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"

GIF_SIZE = 440
THUMB_SIZE = 240
FPS = 24
FRAMES_PER_LOOP = 36  # 1.5 s seamless loop per exercise (lightweight & silky smooth)

MAT_TOP = jj.rgba("#DDF3FA")
MAT_EDGE = jj.rgba("#BEE4F1")
DB_COLOR = jj.rgba("#272D36")
DB_SHINE = jj.rgba("#464F5E")

# Local supersampled canvas tuned for crisp fast batch export (880x880 -> 440x440)
CANVAS = 880
SCALE_FACTOR = CANVAS / jj.CANVAS_SIZE  # 0.55 relative to 1600px base


def make_canvas() -> np.ndarray:
    return np.zeros((CANVAS, CANVAS, 4), dtype=np.uint8)


def setup_jj_viewport(scale_mult: float = 1.0, ground_y_frac: float = 0.882) -> None:
    """Temporarily map jj's coordinate helpers onto our 880x880 canvas."""
    jj.CANVAS_SIZE = CANVAS
    jj.CENTER_X = CANVAS * 0.5
    jj.GROUND_Y = CANVAS * ground_y_frac
    jj.CHAR_SCALE = 1.84 * (CANVAS / 800.0) * scale_mult


def lerp(a: float, b: float, t: float) -> float:
    return a + (b - a) * t


def smooth_wave(t: float) -> float:
    """Periodic 0 -> 1 -> 0 cosine curve over t in [0, 1)."""
    return 0.5 - 0.5 * math.cos(2.0 * math.pi * t)


def draw_mat(canvas: np.ndarray, y: float = 224.0, half_w: float = 112.0) -> None:
    pts = [
        (-half_w, y - 6.0),
        (half_w, y - 6.0),
        (half_w + 18.0, y + 18.0),
        (-half_w - 18.0, y + 18.0),
    ]
    jj.fill_poly_alpha(canvas, pts, MAT_TOP)
    edge = [
        (-half_w - 18.0, y + 16.0),
        (half_w + 18.0, y + 16.0),
        (half_w + 18.0, y + 20.0),
        (-half_w - 18.0, y + 20.0),
    ]
    jj.fill_poly_alpha(canvas, edge, MAT_EDGE)


def draw_segment(
    canvas: np.ndarray,
    p0: tuple[float, float],
    p1: tuple[float, float],
    r0: float,
    r1: float,
    color: tuple[int, int, int, int],
    shade_color: tuple[int, int, int, int] | None = None,
) -> None:
    dx, dy = p1[0] - p0[0], p1[1] - p0[1]
    ux, uy = jj.unit_vec(dx, dy)
    nx, ny = -uy, ux
    poly = [
        (p0[0] + nx * r0, p0[1] + ny * r0),
        (p1[0] + nx * r1, p1[1] + ny * r1),
        (p1[0] - nx * r1, p1[1] - ny * r1),
        (p0[0] - nx * r0, p0[1] - ny * r0),
    ]
    jj.fill_poly_alpha(canvas, poly, color)
    jj.fill_ellipse_alpha(canvas, p0[0], p0[1], r0, r0, color)
    jj.fill_ellipse_alpha(canvas, p1[0], p1[1], r1, r1, color)
    if shade_color is not None:
        s_poly = [
            (p0[0] - nx * r0 * 0.25, p0[1] - ny * r0 * 0.25),
            (p1[0] - nx * r1 * 0.25, p1[1] - ny * r1 * 0.25),
            (p1[0] - nx * r1 * 0.96, p1[1] - ny * r1 * 0.96),
            (p0[0] - nx * r0 * 0.96, p0[1] - ny * r0 * 0.96),
        ]
        jj.fill_poly_alpha(canvas, s_poly, shade_color)


def draw_side_hand(
    canvas: np.ndarray,
    wrist: tuple[float, float],
    dir_x: float,
    dir_y: float,
    scale: float = 1.0,
) -> None:
    ux, uy = jj.unit_vec(dir_x, dir_y)
    nx, ny = -uy, ux
    pts = [
        (wrist[0] - nx * 3.8 * scale, wrist[1] - ny * 3.8 * scale),
        (wrist[0] + ux * 11.0 * scale - nx * 4.5 * scale, wrist[1] + uy * 11.0 * scale - ny * 4.5 * scale),
        (wrist[0] + ux * 18.0 * scale, wrist[1] + uy * 18.0 * scale),
        (wrist[0] + ux * 11.0 * scale + nx * 4.0 * scale, wrist[1] + uy * 11.0 * scale + ny * 4.0 * scale),
        (wrist[0] + nx * 3.6 * scale, wrist[1] + ny * 3.6 * scale),
    ]
    jj.fill_poly_alpha(canvas, pts, jj.SKIN_HI)


def draw_side_shoe(
    canvas: np.ndarray,
    ankle: tuple[float, float],
    dir_x: float = 1.0,
    tilt_deg: float = 0.0,
    scale: float = 1.0,
) -> None:
    rad = math.radians(tilt_deg)
    ca, sa = math.cos(rad), math.sin(rad)

    def spt(lx: float, ly: float) -> tuple[float, float]:
        ox = lx * dir_x * scale
        oy = ly * scale
        return (ankle[0] + ox * ca - oy * sa, ankle[1] + ox * sa + oy * ca)

    sole = jj.bezier_cubic(spt(-7.0, 11.5), spt(-7.5, 16.5), spt(2.0, 16.8), spt(21.0, 16.2), 8)
    sole += jj.bezier_cubic(spt(21.0, 16.2), spt(23.5, 15.5), spt(23.2, 11.5), spt(20.0, 10.5), 6)
    sole += [spt(-7.0, 10.5)]
    jj.fill_poly_alpha(canvas, sole, jj.SHOE_SOLE)

    upper = jj.bezier_cubic(spt(-6.2, 1.0), spt(-7.4, 8.0), spt(-7.2, 12.6), spt(-1.0, 13.5), 8)
    upper += jj.bezier_quad(spt(-1.0, 13.5), spt(11.0, 13.8), spt(20.5, 12.4), 8)
    upper += jj.bezier_cubic(spt(20.5, 12.4), spt(19.0, 7.0), spt(11.0, 4.0), spt(5.8, 0.5), 8)
    upper += [spt(-6.2, 1.0)]
    jj.fill_poly_vgrad(canvas, upper, jj.rgba("#5B5D63"), jj.SHOE_SHADE)
    jj.fill_ellipse_alpha(canvas, spt(0.0, 1.2)[0], spt(0.0, 1.2)[1], 5.8 * scale, 1.8 * scale, jj.SHOE_COLLAR)


def draw_side_head(canvas: np.ndarray, head_c: tuple[float, float], facing_right: bool = True) -> None:
    d = 1.0 if facing_right else -1.0
    cx, cy = head_c
    # Subtle neck stub connecting seamlessly to head
    jj.fill_ellipse_alpha(canvas, cx - d * 1.5, cy + 14.5, 7.5, 8.5, jj.SKIN_HI)
    jj.fill_ellipse_alpha(canvas, cx - d * 1.5, cy + 15.5, 6.2, 5.2, (238, 165, 138, 130))
    # Head oval + athletic chin
    jj.fill_ellipse_alpha(canvas, cx, cy, 12.4, 15.2, jj.SKIN_HI)
    # Soft nose silhouette hint (clean faceless athletic profile)
    nose = [(cx + d * 11.2, cy - 2.5), (cx + d * 14.4, cy + 2.2), (cx + d * 11.0, cy + 4.8)]
    jj.fill_poly_alpha(canvas, nose, jj.SKIN_HI)
    # Hair cap matching front athlete charcoal tone
    hair = jj.bezier_cubic((cx + d * 8.2, cy - 11.0), (cx - d * 14.0, cy - 19.0), (cx - d * 16.0, cy + 2.0), (cx - d * 11.5, cy + 10.2), 10)
    hair += jj.bezier_cubic((cx - d * 11.5, cy + 10.2), (cx - d * 5.0, cy + 12.0), (cx - d * 4.0, cy + 5.5), (cx - d * 3.8, cy - 2.0), 8)
    hair += jj.bezier_quad((cx - d * 3.8, cy - 2.0), (cx + d * 3.0, cy - 9.0), (cx + d * 8.2, cy - 11.0), 8)
    jj.fill_poly_vgrad(canvas, hair, jj.HAIR_COLOR, jj.HAIR_SHADE)
    # Tight ear
    jj.fill_ellipse_alpha(canvas, cx - d * 3.6, cy + 2.2, 2.4, 4.2, jj.SKIN_MID)


def draw_side_torso(canvas: np.ndarray, hip: tuple[float, float], shoulder: tuple[float, float], thick: float = 15.8) -> None:
    draw_segment(canvas, hip, shoulder, thick * 0.92, thick * 1.06, jj.SHIRT_MAIN, (24, 134, 184, 95))
    jj.fill_ellipse_alpha(canvas, hip[0], hip[1], thick * 0.94, thick * 0.90, jj.SHORTS_MAIN)


def draw_dumbbell(canvas: np.ndarray, center: tuple[float, float], angle_deg: float = 0.0) -> None:
    rad = math.radians(angle_deg)
    ca, sa = math.cos(rad), math.sin(rad)

    def dpt(lx: float, ly: float) -> tuple[float, float]:
        return (center[0] + lx * ca - ly * sa, center[1] + lx * sa + ly * ca)

    # Bar
    draw_segment(canvas, dpt(-14.0, 0.0), dpt(14.0, 0.0), 2.3, 2.3, DB_SHINE)
    # Plates
    for sx in (-12.5, 12.5):
        p = [dpt(sx - 3.6, -7.8), dpt(sx + 3.6, -7.8), dpt(sx + 3.6, 7.8), dpt(sx - 3.6, 7.8)]
        jj.fill_poly_alpha(canvas, p, DB_COLOR)


# ---------------------------------------------------------------------------
# Front-view sculpted base pose helper (for ARM_CIRCLE, HIGH_KNEES, CALF_RAISE,
# DUMBBELL_CURL, STRETCH_STANDING, BURPEE standing phase)
# ---------------------------------------------------------------------------
def draw_front_athlete_custom(
    canvas: np.ndarray,
    body_dy: float = 0.0,
    l_arm_deg: float = 7.0,
    r_arm_deg: float = 7.0,
    l_elbow: float = -2.0,
    r_elbow: float = -2.0,
    foot_x: float = 17.5,
    l_foot_lift: float = 0.0,
    r_foot_lift: float = 0.0,
    l_knee_raise: float = 0.0,
    r_knee_raise: float = 0.0,
    l_dumbbell: bool = False,
    r_dumbbell: bool = False,
    l_curl_phase: float = 0.0,
    r_curl_phase: float = 0.0,
    head_tilt_x: float = 0.0,
) -> None:
    avg_lift = (l_foot_lift + r_foot_lift) * 0.5
    jj.draw_shadow(canvas, foot_x, avg_lift)

    l_hip = (-15.0, 134.0 + body_dy)
    r_hip = (15.0, 134.0 + body_dy)

    # Legs (supports HIGH_KNEES lifting one thigh dynamically!)
    for side, hip, f_lift, k_raise in [(-1, l_hip, l_foot_lift, l_knee_raise), (1, r_hip, r_foot_lift, r_knee_raise)]:
        if k_raise > 0.02:
            knee = (hip[0] + side * 6.0, hip[1] + 54.0 - 44.0 * k_raise)
            ankle = (knee[0] + side * 2.0, knee[1] + 62.0 - 12.0 * k_raise)
            jj.draw_lower_leg(canvas, hip[0], hip[1], knee[0], knee[1], ankle[0], ankle[1], side=side)
            jj.draw_shoe(canvas, ankle[0], ankle[1], side=side, splay_deg=4.0)
        else:
            ankle = (side * foot_x, 251.5 - f_lift)
            knee = jj.solve_leg_joints(hip[0], hip[1], ankle[0], ankle[1], side=side, knee_out=0.0)
            jj.draw_lower_leg(canvas, hip[0], hip[1], knee[0], knee[1], ankle[0], ankle[1], side=side)
            jj.draw_shoe(canvas, ankle[0], ankle[1], side=side, splay_deg=2.0)

    l_k = (-15.0 - 6.0, l_hip[1] + 54.0 - 44.0 * l_knee_raise) if l_knee_raise > 0.02 else jj.solve_leg_joints(l_hip[0], l_hip[1], -foot_x, 251.5 - l_foot_lift, -1, 0.0)
    r_k = (15.0 + 6.0, r_hip[1] + 54.0 - 44.0 * r_knee_raise) if r_knee_raise > 0.02 else jj.solve_leg_joints(r_hip[0], r_hip[1], foot_x, 251.5 - r_foot_lift, 1, 0.0)
    jj.draw_shorts(canvas, body_dy, l_hip, r_hip, l_k, r_k)

    # Arms (supports dumbbell curls folding forearm smoothly toward shoulder!)
    sh_y = 56.6 + body_dy
    for side, deg, elb, has_db, c_phase in [
        (-1, l_arm_deg, l_elbow, l_dumbbell, l_curl_phase),
        (1, r_arm_deg, r_elbow, r_dumbbell, r_curl_phase),
    ]:
        if has_db:
            sh = (side * 28.0, sh_y)
            el = (side * 34.5, sh_y + 42.0)
            ang = lerp(math.radians(8.0), math.radians(156.0), c_phase)
            wr = (el[0] + side * 4.0 * math.sin(ang), el[1] + 35.0 * math.cos(ang))
            draw_segment(canvas, sh, el, 9.6, 7.2, jj.SKIN_HI, jj.SKIN_LIMB_SH)
            draw_segment(canvas, el, wr, 7.6, 4.8, jj.SKIN_HI, jj.SKIN_LIMB_SH)
            draw_dumbbell(canvas, wr, angle_deg=0.0)
            jj.fill_ellipse_alpha(canvas, wr[0], wr[1], 5.0, 4.8, jj.SKIN_HI)
        else:
            jj.draw_arm_and_hand(canvas, side=side, sh_x=side * 28.0, sh_y=sh_y, arm_deg=deg, elbow_bend_deg=elb)

    jj.draw_neck_and_head(canvas, body_dy)
    jj.draw_tank_top(canvas, body_dy, shoulder_lift=max(0.0, (max(l_arm_deg, r_arm_deg) - 90.0) * 0.05))


# ---------------------------------------------------------------------------
# Individual exercise frame renderers (21 total)
# ---------------------------------------------------------------------------
def render_exercise_frame(name: str, t: float) -> Image.Image:
    canvas = make_canvas()
    w = smooth_wave(t)
    s = math.sin(2.0 * math.pi * t)

    if name == "jumping_jacks":
        setup_jj_viewport(1.0, 0.882)
        p = jj.pose_at_phase(t)
        body_dy = -p["body_lift"]
        jj.draw_shadow(canvas, p["foot_x"], (p["body_lift"] + p["foot_lift"]) * 0.5)
        l_hip = (-15.8, 134.0 + body_dy)
        r_hip = (15.8, 134.0 + body_dy)
        ay = 250.5 - p["foot_lift"]
        l_a, r_a = (-p["foot_x"], ay), (p["foot_x"], ay)
        l_k = jj.solve_leg_joints(*l_hip, *l_a, -1, p["knee_out"])
        r_k = jj.solve_leg_joints(*r_hip, *r_a, 1, p["knee_out"])
        jj.draw_lower_leg(canvas, *l_hip, *l_k, *l_a, -1)
        jj.draw_lower_leg(canvas, *r_hip, *r_k, *r_a, 1)
        jj.draw_shoe(canvas, *l_a, -1, p["foot_splay"])
        jj.draw_shoe(canvas, *r_a, 1, p["foot_splay"])
        jj.draw_shorts(canvas, body_dy, l_hip, r_hip, l_k, r_k)
        sh_y = 56.6 + body_dy - p["shoulder_lift"]
        jj.draw_arm_and_hand(canvas, -1, -28.0, sh_y, p["arm_deg"], p["elbow_bend_deg"])
        jj.draw_arm_and_hand(canvas, 1, 28.0, sh_y, p["arm_deg"], p["elbow_bend_deg"])
        jj.draw_neck_and_head(canvas, body_dy)
        jj.draw_tank_top(canvas, body_dy, p["shoulder_lift"])

    elif name == "arm_circle":
        setup_jj_viewport(0.95, 0.882)
        deg = 92.0 + 13.0 * s
        elb = 5.0 * math.cos(2.0 * math.pi * t)
        draw_front_athlete_custom(canvas, body_dy=-1.5 * math.cos(2.0 * math.pi * t), l_arm_deg=deg, r_arm_deg=deg, l_elbow=elb, r_elbow=elb)

    elif name == "high_knees":
        setup_jj_viewport(0.98, 0.882)
        lk = max(0.0, s)
        rk = max(0.0, -s)
        draw_front_athlete_custom(
            canvas,
            body_dy=-7.0 * abs(s),
            l_arm_deg=lerp(14.0, 56.0, rk),
            r_arm_deg=lerp(14.0, 56.0, lk),
            l_elbow=lerp(12.0, 48.0, rk),
            r_elbow=lerp(12.0, 48.0, lk),
            l_knee_raise=lk,
            r_knee_raise=rk,
            l_foot_lift=6.0 * rk,
            r_foot_lift=6.0 * lk,
        )

    elif name == "calf_raise":
        setup_jj_viewport(0.98, 0.882)
        lift = 14.0 * w
        draw_front_athlete_custom(canvas, body_dy=-lift, l_foot_lift=lift, r_foot_lift=lift, l_arm_deg=10.0 + 6.0 * w, r_arm_deg=10.0 + 6.0 * w)

    elif name == "dumbbell_curl":
        setup_jj_viewport(0.98, 0.882)
        draw_front_athlete_custom(
            canvas,
            l_dumbbell=True,
            r_dumbbell=True,
            l_curl_phase=w,
            r_curl_phase=1.0 - w,
        )

    elif name == "stretch_standing":
        setup_jj_viewport(0.96, 0.882)
        sway = 14.0 * s
        draw_front_athlete_custom(
            canvas,
            l_arm_deg=160.0 - sway * 0.8,
            r_arm_deg=160.0 + sway * 0.8,
            l_elbow=22.0,
            r_elbow=22.0,
            foot_x=22.0,
        )

    elif name == "side_bend":
        setup_jj_viewport(1.02, 0.82)
        draw_mat(canvas, 224.0, 96.0)
        bend = 24.0 * s
        hip = (0.0, 206.0)
        sh = (bend, 120.0)
        draw_segment(canvas, hip, (-48.0, 218.0), 13.5, 9.5, jj.SHORTS_MAIN)
        draw_segment(canvas, hip, (48.0, 218.0), 13.5, 9.5, jj.SHORTS_MAIN)
        draw_segment(canvas, (-48.0, 218.0), (-82.0, 218.0), 9.0, 6.2, jj.SKIN_HI)
        draw_segment(canvas, (48.0, 218.0), (82.0, 218.0), 9.0, 6.2, jj.SKIN_HI)
        draw_side_torso(canvas, hip, sh, thick=19.0)
        # Overhead reaching arm
        top_hand = (sh[0] + bend * 0.8 + 26.0, sh[1] - 58.0)
        draw_segment(canvas, (sh[0] - 12.0, sh[1] + 2.0), top_hand, 8.8, 5.2, jj.SKIN_HI)
        draw_side_hand(canvas, top_hand, top_hand[0] - sh[0], top_hand[1] - sh[1], 1.0)
        draw_segment(canvas, (sh[0] + 12.0, sh[1] + 4.0), (sh[0] + 42.0, sh[1] + 58.0), 8.8, 5.2, jj.SKIN_HI)
        draw_side_head(canvas, (sh[0] + bend * 0.15, sh[1] - 26.0), facing_right=(bend >= 0))

    elif name in ("squat", "wall_sit"):
        setup_jj_viewport(1.04, 0.88)
        d = 0.92 + 0.04 * s if name == "wall_sit" else w
        jj.fill_ellipse_alpha(canvas, 0.0, 270.0, 42.0, 8.5, (125, 130, 138, 65))
        if name == "wall_sit":
            jj.fill_poly_alpha(canvas, [(-68.0, 60.0), (-56.0, 60.0), (-56.0, 270.0), (-68.0, 270.0)], jj.rgba("#ECEFF4"))
        hip = (-12.0 - 34.0 * d, 138.0 + 42.0 * d)
        knee = (12.0 + 24.0 * d, 198.0 - 12.0 * d)
        ankle = (6.0, 254.0)
        sh = (hip[0] + 6.0 + 14.0 * d, hip[1] - 78.0 + 8.0 * d)
        draw_segment(canvas, hip, knee, 14.2, 10.6, jj.SHORTS_MAIN)
        draw_segment(canvas, knee, ankle, 10.2, 6.2, jj.SKIN_HI, (238, 165, 138, 110))
        draw_side_shoe(canvas, ankle, 1.0, 0.0)
        draw_side_torso(canvas, hip, sh, 16.5)
        hand = (sh[0] + lerp(14.0, 68.0, d), sh[1] + lerp(66.0, 8.0, d))
        draw_segment(canvas, (sh[0] + 2.0, sh[1] + 4.0), hand, 9.0, 5.2, jj.SKIN_HI)
        draw_side_hand(canvas, hand, hand[0] - sh[0], hand[1] - sh[1])
        draw_side_head(canvas, (sh[0] + 6.0, sh[1] - 28.0), True)

    elif name == "lunge":
        setup_jj_viewport(1.00, 0.88)
        d = w
        jj.fill_ellipse_alpha(canvas, 0.0, 270.0, 64.0, 8.5, (125, 130, 138, 65))
        dip = 32.0 * d
        hip = (0.0, 138.0 + dip)
        fk = (48.0, 192.0 + dip * 0.25)
        fa = (54.0, 254.0)
        bk = (-38.0, 204.0 + dip * 0.92)
        ba = (-78.0, 254.0)
        sh = (2.0, hip[1] - 78.0)
        draw_segment(canvas, hip, bk, 13.0, 9.6, jj.SHORTS_INNER)
        draw_segment(canvas, bk, ba, 9.5, 6.0, jj.SKIN_MID)
        draw_side_shoe(canvas, ba, 1.0, 15.0, 0.9)
        draw_segment(canvas, hip, fk, 14.5, 10.6, jj.SHORTS_MAIN)
        draw_segment(canvas, fk, fa, 10.2, 6.2, jj.SKIN_HI)
        draw_side_shoe(canvas, fa, 1.0, 0.0)
        draw_side_torso(canvas, hip, sh, 16.5)
        draw_segment(canvas, (sh[0], sh[1] + 4.0), (hip[0] + 4.0, hip[1] - 6.0), 8.6, 5.4, jj.SKIN_HI)
        draw_side_head(canvas, (sh[0] + 3.0, sh[1] - 28.0), True)

    elif name == "burpee":
        setup_jj_viewport(0.95, 0.88)
        # 0..0.35 jump up, 0.35..0.65 plank, 0.65..1.0 rise
        if t < 0.35:
            p = math.sin(math.pi * (t / 0.35))
            draw_front_athlete_custom(canvas, body_dy=-14.0 * p, l_foot_lift=12.0 * p, r_foot_lift=12.0 * p, l_arm_deg=lerp(18.0, 162.0, p), r_arm_deg=lerp(18.0, 162.0, p), l_elbow=lerp(4.0, 24.0, p), r_elbow=lerp(4.0, 24.0, p))
        else:
            p2 = (t - 0.35) / 0.65
            k = math.sin(math.pi * p2)
            draw_mat(canvas, 224.0, 96.0)
            sh = (lerp(10.0, 66.0, k), lerp(110.0, 164.0, k))
            hip = (lerp(-14.0, -14.0, k), lerp(175.0, 178.0, k))
            foot = (lerp(-20.0, -96.0, k), lerp(224.0, 218.0, k))
            hand = (lerp(28.0, 74.0, k), 224.0)
            draw_segment(canvas, hip, ((hip[0] + foot[0]) * 0.5, (hip[1] + foot[1]) * 0.5), 13.0, 9.5, jj.SHORTS_MAIN)
            draw_segment(canvas, ((hip[0] + foot[0]) * 0.5, (hip[1] + foot[1]) * 0.5), foot, 9.4, 5.8, jj.SKIN_HI)
            draw_side_shoe(canvas, foot, -1.0, 65.0 * k, 0.85)
            draw_side_torso(canvas, hip, sh, 15.0)
            draw_segment(canvas, sh, hand, 8.8, 5.4, jj.SKIN_HI)
            draw_side_head(canvas, (sh[0] + 22.0, sh[1] - 12.0), True)

    elif name in ("crunches", "leg_raise"):
        setup_jj_viewport(1.06, 0.80)
        draw_mat(canvas, 224.0, 108.0)
        hip = (-10.0, 208.0)
        if name == "leg_raise":
            knee = (lerp(48.0, 14.0, w), lerp(200.0, 140.0, w))
            ankle = (lerp(96.0, 32.0, w), lerp(204.0, 86.0, w))
            sh = (-72.0, 202.0)
            head_c = (-94.0, 194.0)
        else:
            knee = (48.0, 152.0)
            ankle = (88.0, 214.0)
            curl = 34.0 * w
            sh = (-68.0 + curl * 0.65, 202.0 - curl)
            head_c = (sh[0] - 20.0, sh[1] - 14.0 - curl * 0.1)
        draw_segment(canvas, hip, knee, 13.8, 10.2, jj.SHORTS_MAIN)
        draw_segment(canvas, knee, ankle, 9.6, 5.8, jj.SKIN_HI, (238, 165, 138, 105))
        draw_side_shoe(canvas, ankle, 1.0, 0.0, 0.90)
        draw_side_torso(canvas, hip, sh, 15.5)
        hand = (sh[0] + lerp(42.0, 74.0, w), sh[1] - lerp(12.0, 36.0, w)) if name == "crunches" else (-90.0, 212.0)
        draw_segment(canvas, (sh[0] + 4.0, sh[1] - 2.0), hand, 8.2, 4.8, jj.SKIN_HI)
        draw_side_hand(canvas, hand, hand[0] - sh[0], hand[1] - sh[1], 0.9)
        draw_side_head(canvas, head_c, True)

    elif name == "russian_twist":
        setup_jj_viewport(1.06, 0.80)
        draw_mat(canvas, 224.0, 104.0)
        sw = 24.0 * s
        hip = (-8.0, 204.0)
        knee = (40.0, 156.0)
        ankle = (74.0, 198.0)
        sh = (-42.0, 144.0)
        draw_segment(canvas, (hip[0] + 6.0, hip[1]), (knee[0] + 12.0, knee[1] + 4.0), 13.0, 9.8, jj.SHORTS_INNER)
        draw_segment(canvas, (knee[0] + 12.0, knee[1] + 4.0), (ankle[0] + 12.0, ankle[1] - 2.0), 9.4, 5.8, jj.SKIN_MID)
        draw_side_shoe(canvas, (ankle[0] + 12.0, ankle[1] - 2.0), -1.0, -45.0, 0.86)
        draw_segment(canvas, hip, knee, 13.8, 10.2, jj.SHORTS_MAIN)
        draw_segment(canvas, knee, ankle, 9.6, 5.8, jj.SKIN_HI)
        draw_side_shoe(canvas, ankle, -1.0, -45.0, 0.86)
        draw_side_torso(canvas, hip, sh, 16.5)
        clasp = (-2.0 + sw, 174.0)
        el_l = (sh[0] - 6.0 + sw * 0.4, sh[1] + 28.0)
        el_r = (sh[0] + 16.0 + sw * 0.5, sh[1] + 24.0)
        draw_segment(canvas, sh, el_l, 8.6, 6.6, jj.SKIN_MID)
        draw_segment(canvas, el_l, clasp, 6.6, 5.0, jj.SKIN_MID)
        draw_segment(canvas, (sh[0] + 10.0, sh[1] + 2.0), el_r, 8.8, 6.8, jj.SKIN_HI)
        draw_segment(canvas, el_r, clasp, 6.8, 5.2, jj.SKIN_HI)
        jj.fill_ellipse_alpha(canvas, clasp[0], clasp[1], 6.5, 6.0, jj.SKIN_HI)
        draw_side_head(canvas, (sh[0] - 8.0, sh[1] - 26.0), True)

    elif name in ("mountain_climber", "plank", "push_up"):
        setup_jj_viewport(1.06, 0.80)
        draw_mat(canvas, 224.0, 114.0)
        dip = 26.0 * w if name == "push_up" else (1.5 * s if name == "plank" else 0.0)
        drive = w if name == "mountain_climber" else 0.0
        hand = (80.0, 214.0)
        sh = (66.0, 146.0 + dip)
        el = (74.0 + dip * 0.45, (sh[1] + hand[1]) * 0.5)
        hip = (-16.0, 162.0 + dip * 0.55)
        b_knee = (-58.0, 188.0 + dip * 0.28)
        b_foot = (-98.0, 214.0)
        draw_segment(canvas, hip, b_knee, 13.0, 9.6, jj.SHORTS_INNER)
        draw_segment(canvas, b_knee, b_foot, 9.4, 5.8, jj.SKIN_MID)
        draw_side_shoe(canvas, b_foot, -1.0, 68.0, 0.82)
        if name == "mountain_climber":
            mk = (lerp(-18.0, 32.0, drive), lerp(194.0, 178.0, drive))
            mf = (mk[0] - 18.0, lerp(214.0, 206.0, drive))
            draw_segment(canvas, hip, mk, 13.8, 10.2, jj.SHORTS_MAIN)
            draw_segment(canvas, mk, mf, 9.6, 5.8, jj.SKIN_HI)
            draw_side_shoe(canvas, mf, -1.0, 56.0, 0.82)
        draw_side_torso(canvas, hip, sh, 15.2)
        draw_segment(canvas, sh, el, 9.0, 7.0, jj.SKIN_HI)
        draw_segment(canvas, el, hand, 7.0, 5.0, jj.SKIN_HI)
        draw_side_hand(canvas, hand, 1.0, 0.0, 0.9)
        draw_side_head(canvas, (sh[0] + 24.0, sh[1] - 6.0), True)

    elif name in ("glute_bridge", "stretch_floor", "superman"):
        setup_jj_viewport(1.06, 0.80)
        draw_mat(canvas, 224.0, 112.0)
        lift = 30.0 * w
        if name == "glute_bridge":
            sh, hip, knee, foot = (-66.0, 210.0), (4.0, 206.0 - lift), (54.0, 166.0 - lift * 0.2), (88.0, 214.0)
        elif name == "stretch_floor":
            sh, hip, knee, foot = (-42.0, 202.0 - lift * 1.15), (6.0, 210.0), (54.0, 210.0), (96.0, 212.0)
        else:
            sh, hip, knee, foot = (-50.0, 204.0 - lift * 0.7), (0.0, 210.0), (52.0, 206.0 - lift * 0.4), (96.0, 208.0 - lift * 0.9)
        draw_segment(canvas, hip, knee, 13.4, 9.8, jj.SHORTS_MAIN)
        draw_segment(canvas, knee, foot, 9.4, 5.8, jj.SKIN_HI)
        draw_side_shoe(canvas, foot, 1.0, 0.0, 0.86)
        draw_side_torso(canvas, hip, sh, 15.2)
        if name == "superman":
            hand = (sh[0] - 44.0, sh[1] - 14.0 - lift * 0.3)
        elif name == "stretch_floor":
            hand = (sh[0] + 10.0, 214.0)
        else:
            hand = (sh[0] + 44.0, 214.0)
        draw_segment(canvas, sh, hand, 8.2, 4.8, jj.SKIN_HI)
        draw_side_head(canvas, (sh[0] - 20.0, sh[1] - (18.0 if name == "stretch_floor" else 8.0)), True)

    elif name == "dip":
        setup_jj_viewport(1.06, 0.80)
        draw_mat(canvas, 224.0, 108.0)
        d = w
        hip = (-10.0, 180.0 + 22.0 * d)
        knee = (42.0, 174.0)
        ankle = (76.0, 214.0)
        sh = (-46.0, 128.0 + 22.0 * d)
        hand = (-72.0, 214.0)
        el = (-66.0 - 10.0 * d, 168.0 + 12.0 * d)
        draw_segment(canvas, hip, knee, 13.8, 10.2, jj.SHORTS_MAIN)
        draw_segment(canvas, knee, ankle, 9.6, 5.8, jj.SKIN_HI)
        draw_side_shoe(canvas, ankle, 1.0, 0.0, 0.88)
        draw_side_torso(canvas, hip, sh, 15.8)
        draw_segment(canvas, sh, el, 8.8, 6.8, jj.SKIN_HI)
        draw_segment(canvas, el, hand, 6.8, 5.0, jj.SKIN_HI)
        draw_side_head(canvas, (sh[0] + 4.0, sh[1] - 26.0), True)

    else:
        raise ValueError(f"Unknown exercise: {name}")

    return Image.fromarray(canvas, mode="RGBA").resize((GIF_SIZE, GIF_SIZE), Image.Resampling.LANCZOS)


EXERCISES = [
    ("jumping_jacks", 0.00),
    ("crunches", 0.50),
    ("russian_twist", 0.25),
    ("mountain_climber", 0.50),
    ("plank", 0.00),
    ("push_up", 0.50),
    ("squat", 0.50),
    ("lunge", 0.50),
    ("glute_bridge", 0.50),
    ("burpee", 0.20),
    ("arm_circle", 0.25),
    ("high_knees", 0.25),
    ("stretch_standing", 0.25),
    ("stretch_floor", 0.50),
    ("leg_raise", 0.50),
    ("calf_raise", 0.50),
    ("superman", 0.50),
    ("dip", 0.50),
    ("dumbbell_curl", 0.35),
    ("wall_sit", 0.00),
    ("side_bend", 0.25),
]


def main() -> None:
    RAW_DIR.mkdir(parents=True, exist_ok=True)
    THUMB_DIR.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        for name, thumb_phase in EXERCISES:
            ex_dir = tmp_path / name
            ex_dir.mkdir()
            for i in range(FRAMES_PER_LOOP):
                t = i / FRAMES_PER_LOOP
                img = render_exercise_frame(name, t)
                img.save(ex_dir / f"f_{i:03d}.png", format="PNG")

            # Save crisp static thumbnail PNG at best hero phase
            thumb_img = render_exercise_frame(name, thumb_phase).resize((THUMB_SIZE, THUMB_SIZE), Image.Resampling.LANCZOS)
            thumb_img.save(THUMB_DIR / f"thumb_ex_{name}.png", format="PNG", optimize=True)

            # Encode compact looping transparent GIF via ffmpeg
            out_gif = RAW_DIR / f"anim_{name}.gif"
            fc = (
                "[0:v]split[s0][s1];"
                "[s0]palettegen=max_colors=128:reserve_transparent=1:stats_mode=full[p];"
                "[s1][p]paletteuse=alpha_threshold=128:dither=none"
            )
            res = subprocess.run(
                [
                    "ffmpeg", "-y", "-framerate", str(FPS),
                    "-i", str(ex_dir / "f_%03d.png"),
                    "-filter_complex", fc,
                    "-loop", "0",
                    str(out_gif),
                ],
                capture_output=True,
                text=True,
            )
            if res.returncode != 0:
                raise RuntimeError(f"ffmpeg failed on {name}:\n{res.stderr}")
            kb = out_gif.stat().st_size / 1024.0
            print(f"  {name:18s} -> {out_gif.name} ({kb:5.1f} KB)")

    total_raw = sum(p.stat().st_size for p in RAW_DIR.glob("anim_*.gif")) / (1024 * 1024)
    total_th = sum(p.stat().st_size for p in THUMB_DIR.glob("thumb_ex_*.png")) / 1024
    print(f"ALL {len(EXERCISES)} DONE! raw GIFs={total_raw:.2f} MB, thumbnails={total_th:.1f} KB")


if __name__ == "__main__":
    main()
