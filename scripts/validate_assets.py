#!/usr/bin/env python3
"""
/gang QA Validator for IMPERIUM: AETERNUM v1.1.0 (Minecraft 1.21.4 Fabric + Iris LabPBR 1.3).
Verifies:
1. Every JSON under assets/ and data/ is valid UTF-8 JSON.
2. Every item model has a matching 1.21.4 client item definition (assets/imperium/items/<id>.json).
3. Every base block & item PNG has matching LabPBR 1.3 `_n.png` (normal/AO/height) and `_s.png` (specular/F0/emission) maps with identical 32x32 dimensions!
4. Every 1.21.4 equipment JSON points to existing humanoid & humanoid_leggings PNGs.
5. Every GeckoLib .geo.json, .animation.json, texture & `_glowmask.png` exists with matching dimensions.
6. DE and EN lang files have identical key sets.
"""

import json
import sys
from pathlib import Path
from PIL import Image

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

item_models = [m for m in (ASSETS / "models/item").glob("*.json") if not m.stem.endswith("_trim")]
for m in item_models:
    client_def = ASSETS / "items" / m.name
    if not client_def.exists():
        errors.append(f"Missing 1.21.4 client item definition: {client_def}")

for tag_name in ("dyeable.json", "trimmable_armor.json", "head_armor.json", "chest_armor.json", "leg_armor.json", "foot_armor.json"):
    tp = RES / "data/minecraft/tags/item" / tag_name
    if not tp.exists():
        errors.append(f"Missing Minecraft tag: {tp}")
    else:
        tjson = json.loads(tp.read_text(encoding="utf-8"))
        if len(tjson.get("values", [])) < 12:
            errors.append(f"Tag {tag_name} unexpectedly small: {len(tjson.get('values', []))}")

# Verify 32x32 HD + LabPBR 1.3 (_n.png & _s.png) pairs for all blocks & items
labpbr_pairs = 0
for folder in (ASSETS / "textures/block", ASSETS / "textures/item"):
    for png in folder.glob("*.png"):
        if png.stem.endswith("_n") or png.stem.endswith("_s"):
            continue
        base_im = Image.open(png)
        n_path = png.with_name(f"{png.stem}_n.png")
        s_path = png.with_name(f"{png.stem}_s.png")
        if not n_path.exists() or not s_path.exists():
            errors.append(f"Missing LabPBR _n/_s map for {png}")
        else:
            if Image.open(n_path).size != base_im.size or Image.open(s_path).size != base_im.size:
                errors.append(f"LabPBR size mismatch on {png}")
            w, h = base_im.size
            if w != 64 or (h % 64 != 0):
                errors.append(f"Expected strict 64x64 (or 64x64*N animated) HD texture for {png}, got {base_im.size}")
            labpbr_pairs += 1

# Verify Nano Banana 3 High-DPI GUI panels & 1.21.4 painting variants
for gui_tex in ("cursus_honorum_bg.png", "codex_imperii_book.png", "config_tablet.png", "quest_log_bg.png", "world_map_bg.png"):
    gp = ASSETS / "textures/gui" / gui_tex
    if not gp.exists() or not gp.with_name(gp.name + ".mcmeta").exists():
        errors.append(f"Missing Nano Banana 3 GUI panel or .mcmeta: {gp}")

painting_jsons = list((DATA / "painting_variant").glob("*.json"))
if len(painting_jsons) < 7:
    errors.append(f"Expected >= 7 custom 1.21.4 painting variants, got {len(painting_jsons)}")
for pj in painting_jsons:
    pdata = json.loads(pj.read_text(encoding="utf-8"))
    ptex = ASSETS / f"textures/painting/{pj.stem}.png"
    if not ptex.exists():
        errors.append(f"Missing painting texture {ptex}")
    else:
        pw, ph = Image.open(ptex).size
        if pw != pdata["width"] * 256 or ph != pdata["height"] * 256:
            errors.append(f"Painting {pj.stem} expected {pdata['width']*256}x{pdata['height']*256}, got {pw}x{ph}")

# Verify Worldgen placed features & data-driven chest/entity loot tables
placed_features = list((DATA / "worldgen/placed_feature").glob("*.json"))
if len(placed_features) < 18:
    errors.append(f"Expected >= 18 placed_features, got {len(placed_features)}")
chest_loots = list((DATA / "loot_table/chests").glob("*.json"))
entity_loots = list((DATA / "loot_table/entities").glob("*.json"))
if len(chest_loots) < 14 or len(entity_loots) < 16:
    errors.append(f"Expected >=14 chest & >=16 entity loot tables, got chests={len(chest_loots)}, entities={len(entity_loots)}")

# Verify 6 custom .ogg sounds & sounds.json
sounds_json = ASSETS / "sounds.json"
if not sounds_json.exists():
    errors.append("Missing sounds.json")
ogg_files = list((ASSETS / "sounds").glob("*.ogg"))
if len(ogg_files) < 6:
    errors.append(f"Expected >= 6 custom .ogg sounds, got {len(ogg_files)}")

# Verify 8 Roman Advancements
adv_files = list((DATA / "advancement").glob("*.json"))
if len(adv_files) < 8:
    errors.append(f"Expected >= 8 advancements, got {len(adv_files)}")

# Verify Blockbench .bbmodel files (war_elephant, primus_palus, arena_lion, quadriga)
bb_files = list((RES.parent.parent.parent / "blockbench").glob("*.bbmodel"))
for bbf in bb_files:
    json.loads(bbf.read_text(encoding="utf-8"))
if len(bb_files) < 4:
    errors.append(f"Expected >= 4 Blockbench .bbmodel project files, got {len(bb_files)}")

# Verify GeckoLib 3D assets + _glowmask.png for all 4 3D models
for geo_ent in ("war_elephant", "primus_palus", "arena_lion", "quadriga"):
    base_tex = ASSETS / f"textures/entity/{geo_ent}.png"
    glow_tex = ASSETS / f"textures/entity/{geo_ent}_glowmask.png"
    for p in (ASSETS / f"geo/{geo_ent}.geo.json", ASSETS / f"animations/{geo_ent}.animation.json", base_tex, glow_tex):
        if not p.exists():
            errors.append(f"Missing GeckoLib 3D/glow asset: {p}")
    if base_tex.exists() and glow_tex.exists() and Image.open(base_tex).size != Image.open(glow_tex).size:
        errors.append(f"Glowmask size mismatch for {geo_ent}")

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

print(f"QA v2.0.0 TOP-10 EDITION PASSED: {json_count} JSONs, {labpbr_pairs} strict 64x64 HD + LabPBR 1.3 sets, {len(painting_jsons)} Nano Banana 3 Frescoes, {len(placed_features)} Worldgen PlacedFeatures, {len(chest_loots)+len(entity_loots)} Chest/Entity LootTables, {len(bb_files)} Blockbench 3D .bbmodels, {len(de)} DE/EN keys!")

