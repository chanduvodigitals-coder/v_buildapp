"""Export the full Android app catalog (50 core exercises + 450 extra exercises
= 500 exercises, ALL workouts + exercise mappings, ALL challenge plans) into
backend/db/full_app_catalog.json so MySQL matches the Android app 1:1.
"""

from __future__ import annotations

import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOCAL_CATALOG_KT = ROOT / "android" / "app" / "src" / "main" / "java" / "com" / "homeworkout" / "clone" / "data" / "catalog" / "LocalCatalog.kt"
EXTRA_JSON = ROOT / "android" / "app" / "src" / "main" / "res" / "raw" / "exercises_extra.json"
OUT_JSON = ROOT / "backend" / "db" / "full_app_catalog.json"

FOCUS_SLUG_MAP = {
    "Abs": "abs",
    "Arm": "arm",
    "Forearm": "forearm",
    "Chest": "chest",
    "Leg": "leg",
    "Butt": "butt",
    "Shoulder & Back": "shoulder-back",
    "Back": "back",
    "Full Body": "full-body",
    "Stretch": "stretch",
}


def split_top_level_calls(block: str, ctor_name: str) -> list[str]:
    """Extract balanced-paren argument strings for every ctor_name(...) occurrence."""
    out: list[str] = []
    idx = 0
    needle = f"{ctor_name}("
    while True:
        pos = block.find(needle, idx)
        if pos == -1:
            break
        start = pos + len(needle)
        depth = 1
        in_str = False
        esc = False
        i = start
        while i < len(block) and depth > 0:
            ch = block[i]
            if in_str:
                if esc:
                    esc = False
                elif ch == "\\":
                    esc = True
                elif ch == '"':
                    in_str = False
            else:
                if ch == '"':
                    in_str = True
                elif ch == "(":
                    depth += 1
                elif ch == ")":
                    depth -= 1
            i += 1
        if depth == 0:
            out.append(block[start:i - 1])
        idx = i
    return out


def split_args(arg_str: str) -> list[str]:
    parts: list[str] = []
    cur: list[str] = []
    depth = 0
    in_str = False
    esc = False
    for ch in arg_str:
        if in_str:
            cur.append(ch)
            if esc:
                esc = False
            elif ch == "\\":
                esc = True
            elif ch == '"':
                in_str = False
        else:
            if ch == '"':
                in_str = True
                cur.append(ch)
            elif ch in "([{":
                depth += 1
                cur.append(ch)
            elif ch in ")]}":
                depth -= 1
                cur.append(ch)
            elif ch == "," and depth == 0:
                parts.append("".join(cur).strip())
                cur = []
            else:
                cur.append(ch)
    tail = "".join(cur).strip()
    if tail:
        parts.append(tail)
    return parts


def unquote(s: str) -> str:
    s = s.strip()
    if s.startswith('"') and s.endswith('"'):
        return s[1:-1].replace('\\"', '"').replace("\\n", "\n")
    return s


def parse_str_list(expr: str) -> list[str]:
    return [m.replace('\\"', '"') for m in re.findall(r'"((?:\\.|[^"\\])*)"', expr)]


def parse_core_exercises(text: str) -> list[dict]:
    start = text.index("baseExercises: List<CatalogExercise>")
    end = text.index("var exercises: List<CatalogExercise>", start)
    block = text[start:end]
    out = []
    for raw in split_top_level_calls(block, "CatalogExercise"):
        args = split_args(raw)
        if len(args) < 15:
            continue
        rec = any("recommended = true" in a for a in args)
        focus_area = unquote(args[3])
        muscles = parse_str_list(args[5])
        primary = unquote(args[4])
        secondary = [m for m in muscles if m.lower() != primary.lower()]
        anim = args[11].strip().split(".")[-1]
        instr = unquote(args[12])
        mistakes_raw = re.findall(r'"((?:\\.|[^"\\])*)"\s+to\s+"((?:\\.|[^"\\])*)"', args[13])
        mistakes_text = " | ".join(f"{a}: {b}" for a, b in mistakes_raw)
        breathing = " ".join(parse_str_list(args[14]))
        slug = unquote(args[1])
        out.append({
            "appId": int(args[0].strip()),
            "slug": slug,
            "name": unquote(args[2]),
            "focusSlug": FOCUS_SLUG_MAP.get(focus_area, "full-body"),
            "primaryMuscle": primary,
            "secondaryMuscles": secondary,
            "defaultMode": unquote(args[6]),
            "defaultValue": int(args[7].strip()),
            "secPerRep": float(args[8].strip()),
            "metValue": float(args[9].strip()),
            "difficulty": int(args[10].strip()),
            "equipment": "Dumbbell" if "dumbbell" in slug else "Body Weight",
            "equipmentRequired": 1 if "dumbbell" in slug else 0,
            "isUnilateral": 1 if ("left" in slug or "right" in slug) else 0,
            "isJumping": 1 if any(k in slug for k in ("jump", "burpee", "high-knee", "climber", "plyo")) else 0,
            "isRecommended": 1 if rec else 0,
            "animType": anim,
            "animationUrl": f"/media/exercises/{slug}.svg",
            "thumbnailUrl": f"/media/exercises/{slug}.svg",
            "gifUrl": None,
            "tips": instr[:250],
            "commonMistakes": mistakes_text[:500] or None,
            "breathingGuide": breathing[:255] or None,
            "steps": [s.strip() for s in instr.split(". ") if s.strip()][:6],
        })
    return out


def parse_named_triple_lists(text: str) -> dict[str, list[dict]]:
    lists: dict[str, list[dict]] = {}
    for m in re.finditer(r"private\s+val\s+(\w+)\s*=\s*listOf\(", text):
        name = m.group(1)
        start = m.end() - 1
        depth = 0
        in_str = False
        esc = False
        i = start
        while i < len(text):
            ch = text[i]
            if in_str:
                if esc:
                    esc = False
                elif ch == "\\":
                    esc = True
                elif ch == '"':
                    in_str = False
            else:
                if ch == '"':
                    in_str = True
                elif ch == "(":
                    depth += 1
                elif ch == ")":
                    depth -= 1
                    if depth == 0:
                        break
            i += 1
        body = text[start:i + 1]
        triples = re.findall(r'Triple\(\s*"([^"]+)"\s*,\s*"([^"]+)"\s*,\s*(\d+)\s*\)', body)
        if triples:
            lists[name] = [{"slug": s, "mode": md, "value": int(v), "restSec": 25} for s, md, v in triples]
    return lists


def parse_workouts(text: str) -> list[dict]:
    named_lists = parse_named_triple_lists(text)
    start = text.index("val workouts: List<CatalogWorkout>")
    end = text.index("val workoutsById", start)
    block = text[start:end]
    out = []
    for order_idx, raw in enumerate(split_top_level_calls(block, "CatalogWorkout")):
        args = split_args(raw)
        if len(args) < 10:
            continue
        wid = int(args[0].strip())
        slug = unquote(args[1])
        title = unquote(args[2])
        subtitle = unquote(args[3])
        focus_area = unquote(args[4])
        cats = parse_str_list(args[5])
        diff = int(args[6].strip())
        dur_mins = int(args[7].strip())
        image_key = unquote(args[9])
        # Find items=... named arg or positional listOf(...)
        items: list[dict] = []
        items_expr = None
        for a in args:
            if re.match(r"^items\s*=", a):
                items_expr = a.split("=", 1)[1].strip()
                break
        if items_expr is None:
            for a in args[10:]:
                if "listOf(" in a or a.strip() in named_lists:
                    items_expr = a.strip()
                    break
        if items_expr:
            if items_expr in named_lists:
                items = list(named_lists[items_expr])
            elif "listOf(" in items_expr:
                triples = re.findall(r'Triple\(\s*"([^"]+)"\s*,\s*"([^"]+)"\s*,\s*(\d+)\s*\)', items_expr)
                items = [{"slug": s, "mode": m, "value": int(v), "restSec": 25} for s, m, v in triples]
            elif "+" in items_expr:
                for tok in [t.strip() for t in items_expr.split("+")]:
                    if tok in named_lists:
                        items.extend(named_lists[tok])
        out.append({
            "appId": wid,
            "slug": slug,
            "title": title,
            "subtitle": subtitle,
            "focusSlug": FOCUS_SLUG_MAP.get(focus_area, "full-body"),
            "categories": cats,
            "difficulty": diff,
            "durationSec": dur_mins * 60,
            "imageKey": image_key,
            "sortOrder": order_idx + 1,
            "items": items,
        })
    return out


def parse_challenges(text: str) -> list[dict]:
    m = re.search(r"val challenges\s*:\s*List<ChallengeItem>\s*=\s*listOf\(", text)
    if not m:
        return []
    start = m.start()
    end = text.find("\n    fun ", start)
    if end == -1:
        end = len(text)
    block = text[start:end]
    out = []
    for raw in split_top_level_calls(block, "ChallengeItem"):
        args = split_args(raw)
        if len(args) < 10:
            continue
        def pick(pos: int, key: str, default: str = "") -> str:
            for a in args:
                if re.match(rf"^{key}\s*=", a):
                    return a.split("=", 1)[1].strip()
            return args[pos].strip() if pos < len(args) else default
        out.append({
            "slug": unquote(pick(1, "slug")),
            "title": unquote(pick(4, "title")),
            "description": unquote(pick(5, "description")),
            "totalDays": int(re.sub(r"[^0-9]", "", pick(3, "totalDays", "30")) or "30"),
            "level": unquote(pick(7, "level", "Beginner")),
            "imageKey": unquote(pick(11, "imageKey", "")),
            "linkedWorkoutAppId": int(re.sub(r"[^0-9]", "", pick(14, "linkedWorkoutId", "0")) or "0"),
        })
    return out


def main() -> None:
    text = LOCAL_CATALOG_KT.read_text(encoding="utf-8")
    core = parse_core_exercises(text)
    extra_raw = json.loads(EXTRA_JSON.read_text(encoding="utf-8"))["exercises"]

    extras = []
    for o in extra_raw:
        fm = o.get("focusMuscles") or []
        primary = o.get("primaryMuscle") or o.get("focusArea") or "Full Body"
        sec = [m for m in fm if m.lower() != primary.lower()]
        equip = o.get("equipment") or "Body Weight"
        instr = o.get("instructions") or ""
        tips_list = o.get("tips") or []
        br_list = o.get("breathing") or []
        extras.append({
            "appId": int(o["id"]),
            "slug": o["slug"],
            "name": o["name"],
            "focusSlug": FOCUS_SLUG_MAP.get(o.get("focusArea", ""), "full-body"),
            "primaryMuscle": primary,
            "secondaryMuscles": sec,
            "defaultMode": o.get("defaultMode", "REPS"),
            "defaultValue": int(o.get("defaultValue", 10)),
            "secPerRep": float(o.get("secPerRep", 2.5)),
            "metValue": float(o.get("metValue", 4.0)),
            "difficulty": int(o.get("difficulty", 2)),
            "equipment": equip,
            "equipmentRequired": 0 if equip.lower() in ("body weight", "assisted") else 1,
            "isUnilateral": 1 if ("left" in o["name"].lower() or "right" in o["name"].lower() or "one arm" in o["name"].lower()) else 0,
            "isJumping": 1 if any(k in o["name"].lower() for k in ("jump", "burpee", "hop", "skip", "plyo")) else 0,
            "isRecommended": 0,
            "animType": o.get("animType", "ARM_CIRCLE"),
            "animationUrl": o.get("gifUrl"),
            "thumbnailUrl": o.get("gifUrl"),
            "gifUrl": o.get("gifUrl"),
            "tips": " ".join(tips_list)[:250] or instr[:250],
            "commonMistakes": " | ".join(tips_list)[:500] or None,
            "breathingGuide": " ".join(br_list)[:255] or None,
            "steps": [s.strip() for s in re.split(r"(?<=[.!?])\s+", instr) if s.strip()][:8] or [instr],
        })

    workouts = parse_workouts(text)
    challenges = parse_challenges(text)

    payload = {
        "focusAreas": [
            {"slug": "forearm", "name": "Forearm", "description": "Build grip strength and sculpted forearms.", "sortOrder": 10},
        ],
        "exercises": core + extras,
        "workouts": workouts,
        "challenges": challenges,
    }
    OUT_JSON.write_text(json.dumps(payload, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"Exported: {len(core)} core + {len(extras)} extra = {len(core)+len(extras)} exercises, {len(workouts)} workouts, {len(challenges)} challenges -> {OUT_JSON} ({OUT_JSON.stat().st_size / 1024:.1f} KB)")


if __name__ == "__main__":
    main()
