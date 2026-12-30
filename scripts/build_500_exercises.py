"""Build res/raw/exercises_extra.json with 450 real, deduplicated, home-workout
exercises from hasaneyldrm/exercises-dataset so LocalCatalog reaches EXACTLY 500
exercises (50 existing core exercises + 450 real exercises with live GIF URLs).

Note on licensing (stored in JSON header):
  - Text/JSON structure: MIT License (hasaneyldrm/exercises-dataset)
  - GIF media URLs: © Gym visual (https://gymvisual.com/) via static.exercisedb.dev
    Intended for personal/prototype use unless commercially licensed.
"""

from __future__ import annotations

import json
import re
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOCAL_CATALOG_KT = ROOT / "android" / "app" / "src" / "main" / "java" / "com" / "homeworkout" / "clone" / "data" / "catalog" / "LocalCatalog.kt"
SRC_JSON = Path(r"C:\Users\pc\.gemini\antigravity\brain\be670e3f-370a-43f6-b5b5-79d33b56515c\scratch\hasaneyldrm_exercises.json")
OUT_JSON = ROOT / "android" / "app" / "src" / "main" / "res" / "raw" / "exercises_extra.json"

TARGET_EXTRA = 450  # 50 existing + 450 = 500 exact total!

EQUIP_PRIORITY = {
    "body weight": 0,
    "assisted": 1,
    "band": 2,
    "resistance band": 2,
    "dumbbell": 3,
    "kettlebell": 4,
    "stability ball": 5,
    "medicine ball": 6,
    "weighted": 7,
    "bosu ball": 8,
    "roller": 9,
    "foam roller": 9,
    "rope": 10,
}


def norm(s: str) -> str:
    return re.sub(r"[^a-z0-9]+", " ", s.lower()).strip()


def slugify(s: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", s.lower()).strip("-")[:60]


def existing_exercise_names() -> tuple[set[str], int]:
    text = LOCAL_CATALOG_KT.read_text(encoding="utf-8")
    # Extract entries in val exercises: List<CatalogExercise> = listOf( ... )
    start = text.index("val exercises: List<CatalogExercise>")
    end = text.index("val exercisesById", start)
    block = text[start:end]
    names = set()
    max_id = 0
    for m in re.finditer(r'CatalogExercise\(\s*(\d+),\s*"([^"]+)",\s*"([^"]+)"', block):
        eid = int(m.group(1))
        name = m.group(3)
        max_id = max(max_id, eid)
        names.add(norm(name))
    return names, max_id


def map_focus_area(body_part: str, target: str, name: str) -> str:
    bp = body_part.lower()
    tg = target.lower()
    nl = name.lower()
    if "stretch" in nl or "pose" in nl or "mobility" in nl:
        return "Stretch"
    if bp == "waist" or tg in ("abs", "obliques"):
        return "Abs"
    if bp == "lower arms" or tg == "forearms" or "wrist" in nl or "forearm" in nl:
        return "Forearm"
    if bp == "upper arms" or tg in ("biceps", "triceps"):
        return "Arm"
    if bp == "chest" or tg == "pectorals":
        return "Chest"
    if tg == "glutes" or "glute" in nl or "bridge" in nl or "hip thrust" in nl or "donkey kick" in nl:
        return "Butt"
    if bp in ("upper legs", "lower legs") or tg in ("quads", "hamstrings", "calves", "adductors", "abductors"):
        return "Leg"
    if bp in ("back", "shoulders", "neck") or tg in ("lats", "traps", "delts", "upper back", "spine", "levator scapulae"):
        return "Shoulder & Back"
    if bp == "cardio" or tg == "cardiovascular system":
        return "Full Body"
    return "Full Body"


def map_anim_type(name: str, focus_area: str, equip: str) -> str:
    nl = name.lower()
    if "jumping jack" in nl or "star jump" in nl:
        return "JUMPING_JACKS"
    if "mountain climber" in nl:
        return "MOUNTAIN_CLIMBER"
    if "russian twist" in nl:
        return "RUSSIAN_TWIST"
    if "burpee" in nl:
        return "BURPEE"
    if "high knee" in nl or "run" in nl or "sprint" in nl or "march" in nl or "skip" in nl:
        return "HIGH_KNEES"
    if "plank" in nl:
        return "PLANK"
    if "push-up" in nl or "push up" in nl or "pushup" in nl:
        return "PUSH_UP"
    if "crunch" in nl or "sit-up" in nl or "sit up" in nl or "v-up" in nl or "dead bug" in nl:
        return "CRUNCHES"
    if "leg raise" in nl or "flutter" in nl or "scissor" in nl or "hollow" in nl or "bicycle" in nl:
        return "LEG_RAISE"
    if "bridge" in nl or "hip thrust" in nl or "kickback" in nl or "donkey" in nl:
        return "GLUTE_BRIDGE"
    if "wall sit" in nl:
        return "WALL_SIT"
    if "squat" in nl or "thruster" in nl:
        return "SQUAT"
    if "lunge" in nl or "split squat" in nl or "step-up" in nl or "step up" in nl:
        return "LUNGE"
    if "calf" in nl or "heel raise" in nl:
        return "CALF_RAISE"
    if "dip" in nl:
        return "DIP"
    if "superman" in nl or "bird dog" in nl or "back extension" in nl or "hyperextension" in nl:
        return "SUPERMAN"
    if "side bend" in nl or "side plank" in nl or "oblique" in nl:
        return "SIDE_BEND"
    if "curl" in nl or "press" in nl or "row" in nl or "fly" in nl or "extension" in nl or equip == "dumbbell":
        if focus_area in ("Arm", "Forearm"):
            return "DUMBBELL_CURL"
    if "circle" in nl or "raise" in nl:
        return "ARM_CIRCLE"
    if focus_area == "Stretch":
        return "STRETCH_FLOOR" if any(k in nl for k in ("lying", "seated", "cobra", "child", "cat", "floor", "bridge")) else "STRETCH_STANDING"
    if focus_area == "Abs":
        return "CRUNCHES"
    if focus_area == "Chest":
        return "PUSH_UP"
    if focus_area == "Butt":
        return "GLUTE_BRIDGE"
    if focus_area == "Leg":
        return "SQUAT"
    if focus_area == "Shoulder & Back":
        return "ARM_CIRCLE" if "shoulder" in nl or "lateral" in nl else "SUPERMAN"
    return "DUMBBELL_CURL" if equip in ("dumbbell", "kettlebell", "band") else "ARM_CIRCLE"


def pretty_muscle(s: str) -> str:
    return s.replace("-", " ").strip().title() if s else "Full Body"


def main() -> None:
    existing_names, max_id = existing_exercise_names()
    print(f"Existing LocalCatalog exercises: max_id={max_id}, unique_names={len(existing_names)}")

    raw = json.loads(SRC_JSON.read_text(encoding="utf-8"))
    candidates = []
    seen = set(existing_names)

    for item in raw:
        equip = str(item.get("equipment") or "").lower().strip()
        if equip not in EQUIP_PRIORITY:
            continue
        name = str(item.get("name") or "").strip()
        media_id = str(item.get("media_id") or "").strip()
        if not name or not media_id:
            continue
        key = norm(name)
        if key in seen:
            continue
        seen.add(key)

        instr_obj = item.get("instructions")
        instr = ""
        if isinstance(instr_obj, dict):
            instr = str(instr_obj.get("en") or "").strip()
        elif isinstance(instr_obj, str):
            instr = instr_obj.strip()
        if not instr:
            steps = item.get("instruction_steps")
            if isinstance(steps, dict) and isinstance(steps.get("en"), list):
                instr = " ".join(str(x).strip() for x in steps["en"] if x)
        if not instr:
            instr = f"Perform {name} with controlled form, steady breathing, and full range of motion."

        bp = str(item.get("body_part") or "")
        tg = str(item.get("target") or "")
        sec = [pretty_muscle(str(m)) for m in (item.get("secondary_muscles") or []) if m][:3]
        focus_area = map_focus_area(bp, tg, name)
        primary = pretty_muscle(tg or bp or focus_area)
        focus_muscles = [primary] + [m for m in sec if m.lower() != primary.lower()]
        anim_type = map_anim_type(name, focus_area, equip)

        is_timed = (
            focus_area == "Stretch"
            or "plank" in name.lower()
            or "hold" in name.lower()
            or "wall sit" in name.lower()
            or bp.lower() == "cardio"
            or "march" in name.lower()
            or "run" in name.lower()
            or "jump" in name.lower()
        )
        mode = "TIME" if is_timed else "REPS"
        default_val = 20 if mode == "TIME" else (12 if equip in ("dumbbell", "kettlebell", "band") else 10)
        met = 7.5 if bp.lower() == "cardio" else (2.5 if focus_area == "Stretch" else (5.0 if equip in ("dumbbell", "kettlebell") else 4.2))
        diff = 1 if equip == "body weight" and focus_area in ("Abs", "Stretch", "Full Body") else (3 if any(k in name.lower() for k in ("pistol", "handstand", "muscle-up", "one arm", "one-arm", "archer", "planche", "human flag")) else 2)

        candidates.append((
            EQUIP_PRIORITY[equip],
            name.lower(),
            {
                "name": name.upper(),
                "slug": f"{slugify(name)}-{item.get('id', '')}".strip("-"),
                "focusArea": focus_area,
                "primaryMuscle": primary,
                "focusMuscles": focus_muscles,
                "defaultMode": mode,
                "defaultValue": default_val,
                "secPerRep": 1.0 if mode == "TIME" else 2.5,
                "metValue": met,
                "difficulty": diff,
                "animType": anim_type,
                "equipment": equip.title(),
                "instructions": instr[:480],
                "gifUrl": f"https://static.exercisedb.dev/media/{media_id}.gif",
                "tips": [
                    "Control both the lifting and lowering phases without using momentum.",
                    "Stop immediately if you feel sharp joint pain and reduce range of motion."
                ],
                "breathing": [
                    "Exhale smoothly during the effort phase.",
                    "Inhale steadily as you return to the starting position."
                ],
            },
        ))

    # Sort by home-workout relevance (body weight first, then band, dumbbell, kettlebell, etc.)
    candidates.sort(key=lambda x: (x[0], x[1]))
    picked = [c[2] for c in candidates[:TARGET_EXTRA]]

    # Assign sequential IDs starting right after max_id (51..500)
    used_slugs = set()
    for idx, ex in enumerate(picked, start=max_id + 1):
        ex["id"] = idx
        base_slug = ex["slug"]
        if base_slug in used_slugs:
            ex["slug"] = f"{base_slug}-{idx}"
        used_slugs.add(ex["slug"])

    payload = {
        "attribution": "Exercise data (MIT): hasaneyldrm/exercises-dataset. GIF media: © Gym visual (https://gymvisual.com/) via static.exercisedb.dev (personal/prototype use only).",
        "count": len(picked),
        "exercises": picked,
    }
    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(json.dumps(payload, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")

    print(f"Wrote {len(picked)} exercises -> {OUT_JSON} ({OUT_JSON.stat().st_size / 1024:.1f} KB)")
    print("ID range:", picked[0]["id"], "..", picked[-1]["id"])
    print("Focus area distribution:", dict(Counter(x["focusArea"] for x in picked)))
    print("Equipment distribution:", dict(Counter(x["equipment"] for x in picked)))


if __name__ == "__main__":
    main()
