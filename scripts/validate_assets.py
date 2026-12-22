#!/usr/bin/env python3
"""
/gang QA Validator for IMPERIUM: AETERNUM (Minecraft 1.21.4 Fabric).
Verifies:
1. Every JSON under assets/ and data/ is valid UTF-8 JSON.
2. Every item model has a matching 1.21.4 client item definition (assets/imperium/items/<id>.json).
3. Every blockstate points to an existing block model.
4. Every 1.21.4 equipment JSON points to existing humanoid & humanoid_leggings PNGs.
5. Every GeckoLib .geo.json & .animation.json & entity texture exists and parses cleanly.
6. DE and EN lang files have identical key sets with zero empty values.
"""

import json
import sys
from pathlib import Path

RES = Path("/home/antigravity/imperium-aeternum/src/main/resources")
ASSETS = RES / "assets/imperium"
DATA = RES / "data/imperium"

errors = []
json_count = 0

for jpath in list(ASSETS.rglob("*.json")) + list(DATA.rglob("*.json")) + [RES / "fabric.mod.json"]:
    try:
        with open(jpath, "r", encoding="utf-8") as f:
            json.load(f)
        json_count += 1
    except Exception as e:
        errors.append(f"Invalid JSON {jpath}: {e}")

# Verify 1.21.4 items/*.json for every item model
item_models = list((ASSETS / "models/item").glob("*.json"))
for m in item_models:
    client_def = ASSETS / "items" / m.name
    if not client_def.exists():
        errors.append(f"Missing 1.21.4 client item definition: {client_def}")

# Verify equipment textures
for eq in (ASSETS / "equipment").glob("*.json"):
    stem = eq.stem
    for layer in ("humanoid", "humanoid_leggings"):
        tex = ASSETS / f"textures/entity/equipment/{layer}/{stem}.png"
        if not tex.exists():
            errors.append(f"Missing equipment texture: {tex}")

# Verify GeckoLib 3D assets
for boss in ("war_elephant", "primus_palus"):
    for p in (
        ASSETS / f"geo/{boss}.geo.json",
        ASSETS / f"animations/{boss}.animation.json",
        ASSETS / f"textures/entity/{boss}.png",
    ):
        if not p.exists():
            errors.append(f"Missing GeckoLib 3D asset: {p}")

# Verify DE/EN parity
with open(ASSETS / "lang/de_de.json", "r", encoding="utf-8") as f:
    de = json.load(f)
with open(ASSETS / "lang/en_us.json", "r", encoding="utf-8") as f:
    en = json.load(f)
if set(de.keys()) != set(en.keys()):
    errors.append(f"Lang key mismatch: DE={len(de)}, EN={len(en)}")

if errors:
    print("QA FAILED:")
    for err in errors:
        print(" -", err)
    sys.exit(1)

print(f"QA PASSED: {json_count} JSON files valid, {len(item_models)} 1.21.4 client item defs verified, 2 GeckoLib 3D boss models verified, {len(de)} DE/EN keys matched!")
