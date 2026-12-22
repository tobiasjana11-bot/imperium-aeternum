#!/usr/bin/env python3
"""
IMPERIUM: AETERNUM — AAA Asset, 3D GeckoLib Model & 1.21.4 Datapack Generator.
Generates crisp 16x16 pixel-art textures, 1.21.4 client item definitions,
1.21.4 equipment assets, Blockbench/GeckoLib .geo.json & .animation.json models,
DE/EN translations, recipes, loot tables, and the 11-biome Antiquity dimension.
"""

import json
import math
import os
import random
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path("/home/antigravity/imperium-aeternum")
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/imperium"
DATA = RES / "data/imperium"
KEY_ART = Path("/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/679ddc6f-a89e-4575-b868-991d81485d42/imperium_romanum_key_art_1797980093004.jpg")

random.seed(44)  # 44 BC — deterministic reproducible pixel art


def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


def save_img(path: Path, img: Image.Image):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "PNG")


def clamp(v):
    return max(0, min(255, int(v)))


def shade(rgb, delta):
    return (clamp(rgb[0] + delta), clamp(rgb[1] + delta), clamp(rgb[2] + delta), 255)


# ---------------------------------------------------------------------------
# 1. MOD ICON (from Nano Banana Key-Art)
# ---------------------------------------------------------------------------
def generate_mod_icon():
    if KEY_ART.exists():
        im = Image.open(KEY_ART).convert("RGBA")
        w, h = im.size
        s = min(w, h)
        left = (w - s) // 2
        top = (h - s) // 2
        im = im.crop((left, top, left + s, top + s)).resize((256, 256), Image.Resampling.LANCZOS)
        # Add subtle golden Roman border
        draw = ImageDraw.Draw(im)
        for i in range(6):
            draw.rectangle([i, i, 255 - i, 255 - i], outline=(212, 168, 67, 255))
        save_img(ASSETS / "icon.png", im)


# ---------------------------------------------------------------------------
# 2. BLOCK TEXTURES (16x16 textured pixel art)
# ---------------------------------------------------------------------------
def make_stone_tex(base, noise=12, strata=False, bricks=False, veins=None):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        row_shift = int(math.sin(y * 0.9) * 8) if strata else 0
        for x in range(16):
            d = random.randint(-noise, noise) + row_shift
            c = shade(base, d)
            if bricks:
                if y in (0, 8) or (y < 8 and x == 0) or (y >= 8 and x == 8):
                    c = shade(base, -34)
                elif y in (1, 9):
                    c = shade(base, 18)
            if veins and ((x * 3 + y * 5) % 17 == 0 or (x + y * 2) % 19 == 0):
                c = shade(veins, random.randint(-10, 10))
            px[x, y] = c
    return img


def generate_block_textures():
    blocks_dir = ASSETS / "textures/block"

    save_img(blocks_dir / "travertine.png", make_stone_tex((218, 203, 174), 10, strata=True))
    save_img(blocks_dir / "polished_travertine.png", make_stone_tex((229, 217, 192), 5, strata=False))
    save_img(blocks_dir / "travertine_bricks.png", make_stone_tex((214, 198, 169), 9, bricks=True))
    save_img(blocks_dir / "carrara_marble.png", make_stone_tex((241, 240, 238), 4, veins=(185, 192, 204)))
    save_img(blocks_dir / "arena_sand.png", make_stone_tex((214, 182, 122), 14))
    save_img(blocks_dir / "orichalcum_ore.png", make_stone_tex((56, 52, 58), 10, veins=(235, 168, 52)))
    save_img(blocks_dir / "orichalcum_block.png", make_stone_tex((214, 152, 48), 8, bricks=True))

    # Roman Pillar (fluted side + cap top)
    side = Image.new("RGBA", (16, 16))
    spx = side.load()
    for y in range(16):
        for x in range(16):
            if y in (0, 1, 14, 15):
                spx[x, y] = shade((232, 218, 188), 14 if y in (0, 14) else -18)
            else:
                flute = -20 if x % 4 == 0 else (12 if x % 4 == 1 else 0)
                spx[x, y] = shade((222, 208, 180), flute + random.randint(-4, 4))
    save_img(blocks_dir / "roman_pillar.png", side)

    top = Image.new("RGBA", (16, 16))
    tpx = top.load()
    for y in range(16):
        for x in range(16):
            dist = max(abs(x - 7.5), abs(y - 7.5))
            d = -18 if dist > 6.5 else (10 if dist < 3.5 else 0)
            tpx[x, y] = shade((226, 212, 184), d + random.randint(-4, 4))
    save_img(blocks_dir / "roman_pillar_top.png", top)

    # Terracotta Roof Tiles (Tegulae)
    terra = Image.new("RGBA", (16, 16))
    p = terra.load()
    for y in range(16):
        for x in range(16):
            ridge = -28 if x % 4 == 0 else (16 if x % 4 == 2 else 0)
            lap = -22 if y % 8 == 0 else 0
            p[x, y] = shade((184, 86, 54), ridge + lap + random.randint(-6, 6))
    save_img(blocks_dir / "terracotta_tiles.png", terra)

    # Opus Reticulatum (diamond masonry)
    opus = Image.new("RGBA", (16, 16))
    p = opus.load()
    for y in range(16):
        for x in range(16):
            diag = ((x + y) % 4 == 0) or ((x - y) % 4 == 0)
            p[x, y] = shade((168, 150, 126), -30 if diag else random.randint(-8, 10))
    save_img(blocks_dir / "opus_reticulatum.png", opus)

    # Mosaics (Eagle / Wave / Sun)
    for mname, fg, bg, acc in [
        ("roman_mosaic_eagle", (168, 32, 32), (234, 224, 200), (218, 174, 58)),
        ("roman_mosaic_wave", (38, 72, 118), (236, 228, 208), (194, 154, 62)),
        ("roman_mosaic_sun", (214, 158, 42), (228, 216, 190), (156, 38, 34)),
    ]:
        im = Image.new("RGBA", (16, 16))
        p = im.load()
        for y in range(16):
            for x in range(16):
                border = x in (0, 15) or y in (0, 15)
                inner = x in (2, 13) or y in (2, 13)
                cx, cy = abs(x - 7.5), abs(y - 7.5)
                if border:
                    c = shade(fg, random.randint(-6, 6))
                elif inner:
                    c = shade(acc, random.randint(-6, 6))
                elif cx + cy < 4.5 or (mname.endswith("sun") and (x == 7 or y == 7 or abs(cx - cy) < 0.8)):
                    c = shade(acc if (cx + cy < 2.2) else fg, random.randint(-6, 6))
                else:
                    c = shade(bg, random.randint(-5, 5))
                p[x, y] = c
        save_img(blocks_dir / f"{mname}.png", im)

    # Arena Altar (Ara Arenae)
    altar = make_stone_tex((232, 224, 210), 5)
    ap = altar.load()
    for y in range(16):
        for x in range(16):
            if y in (0, 1, 14, 15) or x in (0, 15):
                ap[x, y] = shade((212, 166, 52), random.randint(-8, 8))
            elif 5 <= x <= 10 and 5 <= y <= 10:
                ap[x, y] = shade((188, 26, 32), 25 if (6 <= x <= 9 and 6 <= y <= 9) else -10)
    save_img(blocks_dir / "arena_altar.png", altar)

    # Culina Press
    culina = make_stone_tex((148, 128, 102), 8, bricks=True)
    cp = culina.load()
    for y in range(4, 12):
        for x in range(4, 12):
            cp[x, y] = shade((104, 62, 34), random.randint(-8, 8))
    save_img(blocks_dir / "culina_press.png", culina)

    # Roman Brazier
    brazier = Image.new("RGBA", (16, 16))
    bp = brazier.load()
    for y in range(16):
        for x in range(16):
            if y < 5 and 2 <= x <= 13:
                bp[x, y] = shade((250, 138, 28), random.randint(-20, 20))
            elif 5 <= y <= 11:
                bp[x, y] = shade((126, 86, 42), random.randint(-10, 10))
            else:
                bp[x, y] = shade((68, 52, 38), random.randint(-8, 8))
    save_img(blocks_dir / "roman_brazier.png", brazier)

    # Amphora Block
    amph = make_stone_tex((176, 98, 64), 9)
    amp = amph.load()
    for x in range(16):
        amp[x, 3] = shade((92, 46, 28), 0)
        amp[x, 12] = shade((92, 46, 28), 0)
    save_img(blocks_dir / "amphora_block.png", amph)

    # Portal Block (golden-amber temporal shimmer)
    portal = Image.new("RGBA", (16, 16))
    pp = portal.load()
    for y in range(16):
        for x in range(16):
            wave = int(28 * math.sin((x + y) * 0.65))
            pp[x, y] = (clamp(235 + wave), clamp(175 + wave), clamp(58 + wave // 2), 210)
    save_img(blocks_dir / "antiquitas_portal.png", portal)


# ---------------------------------------------------------------------------
# 3. ITEM TEXTURES (16x16 pixel-art icons with clear silhouettes)
# ---------------------------------------------------------------------------
def draw_sword(blade, hilt, guard, curved=False, spear=False, axe=False, trident=False):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    if spear:
        for i in range(2, 13):
            px[i, 15 - i] = shade(hilt, random.randint(-8, 8))
        for dx, dy in [(13, 2), (14, 1), (12, 2), (13, 3), (14, 2)]:
            px[dx, dy] = shade(blade, 15)
        return img
    if trident:
        for i in range(2, 12):
            px[i, 15 - i] = shade(hilt, 0)
        for dx, dy in [(11, 2), (12, 1), (13, 3), (14, 2), (12, 4), (11, 3), (12, 3), (13, 4)]:
            px[dx, dy] = shade(blade, 12)
        return img
    if axe:
        for i in range(2, 13):
            px[i, 15 - i] = shade(hilt, 0)
        for x in range(9, 15):
            for y in range(1, 6):
                if (x - 11) ** 2 + (y - 3) ** 2 <= 7:
                    px[x, y] = shade(blade, 10 if y < 3 else -10)
        return img
    # Sword / Gladius / Falcata / Khopesh / Falx
    for i in range(6, 15):
        y = 15 - i
        x = i
        if curved and i >= 10:
            y = max(1, y - 1)
        px[x, y] = shade(blade, 18)
        if x - 1 >= 0 and y + 1 < 16:
            px[x - 1, y + 1] = shade(blade, -14)
        if x + 1 < 16 and y - 1 >= 0 and i < 14:
            px[x + 1, y - 1] = shade(blade, 6)
    # Guard
    for dx, dy in [(4, 9), (5, 10), (6, 11), (7, 12)]:
        px[dx, dy] = shade(guard, 10)
    # Hilt & Pommel
    for dx, dy in [(3, 12), (4, 11), (2, 13)]:
        px[dx, dy] = shade(hilt, 0)
    px[1, 14] = shade(guard, 22)
    return img


def draw_shield(bg, trim, emblem):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(1, 15):
        for x in range(3, 13):
            if x in (3, 12) or y in (1, 14):
                px[x, y] = shade(trim, 12)
            elif (x in (7, 8) and 5 <= y <= 10) or (y in (7, 8) and 5 <= x <= 10):
                px[x, y] = shade(emblem, 15)
            else:
                px[x, y] = shade(bg, random.randint(-8, 8))
    return img


def draw_armor_icon(slot, primary, trim):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    if slot == "helmet":
        for y in range(4, 13):
            for x in range(3, 13):
                if y > 8 and 5 <= x <= 10:
                    continue
                px[x, y] = shade(primary, 10 if y < 6 else -8)
        for x in range(5, 11):
            px[x, 2] = shade(trim, 15)
            px[x, 3] = shade(trim, 0)
    elif slot == "chestplate":
        for y in range(2, 14):
            for x in range(2, 14):
                if y < 5 and 6 <= x <= 9:
                    continue
                if y > 7 and (x < 4 or x > 11):
                    continue
                px[x, y] = shade(trim if y % 3 == 0 else primary, 8)
    elif slot == "leggings":
        for y in range(2, 14):
            for x in range(4, 12):
                if y > 6 and x in (7, 8):
                    continue
                px[x, y] = shade(trim if y == 2 else primary, 5)
    elif slot == "boots":
        for y in range(6, 14):
            for x in range(2, 14):
                if x in (7, 8):
                    continue
                px[x, y] = shade(trim if y == 6 else primary, 5)
    return img


def draw_coin(color):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(3, 13):
        for x in range(3, 13):
            d = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d <= 22:
                px[x, y] = shade(color, 20 if d < 6 else (-15 if d > 15 else 0))
    return img


def draw_food(primary, secondary, cup=False):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    if cup:
        for y in range(3, 13):
            for x in range(5, 11):
                if y in (3, 4) and 6 <= x <= 9:
                    px[x, y] = shade(secondary, 15)
                elif y >= 10 and x in (5, 10):
                    continue
                else:
                    px[x, y] = shade(primary, 10 if x < 7 else -12)
        for x in range(4, 12):
            px[x, 13] = shade(primary, -18)
    else:
        for y in range(4, 13):
            for x in range(3, 13):
                if (x - 7.5) ** 2 + (y - 8) ** 2 <= 21:
                    px[x, y] = shade(secondary if (x + y) % 4 == 0 else primary, random.randint(-10, 10))
    return img


def draw_scroll_or_book(bg, accent):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(2, 14):
        for x in range(3, 13):
            if y in (2, 13) or x in (3, 12):
                px[x, y] = shade(accent, 10)
            elif y in (5, 7, 9) and 5 <= x <= 10:
                px[x, y] = shade(accent, -30)
            else:
                px[x, y] = shade(bg, random.randint(-5, 5))
    return img


def draw_spawn_egg(base, spots):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(2, 15):
        for x in range(3, 13):
            rx = (x - 7.5) / (4.4 if y > 7 else 3.6)
            ry = (y - 8.5) / 6.0
            if rx * rx + ry * ry <= 1.0:
                is_spot = ((x * 5 + y * 3) % 11 == 0)
                px[x, y] = shade(spots if is_spot else base, 12 if x < 7 else -12)
    return img


# ---------------------------------------------------------------------------
# 4. 1.21.4 WORN ARMOR EQUIPMENT TEXTURES (64x32 humanoid sheets)
# ---------------------------------------------------------------------------
def generate_equipment_armor(name, primary, trim):
    for layer in ("humanoid", "humanoid_leggings"):
        img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        px = img.load()
        for y in range(32):
            for x in range(64):
                # Fill UV regions cleanly
                if (y < 16 and x < 32) or (y >= 16 and x < 56):
                    band = (y % 4 == 0)
                    px[x, y] = shade(trim if band else primary, random.randint(-8, 8))
        save_img(ASSETS / f"textures/entity/equipment/{layer}/{name}.png", img)

    write_json(ASSETS / f"equipment/{name}.json", {
        "layers": {
            "humanoid": [{"texture": f"imperium:{name}"}],
            "humanoid_leggings": [{"texture": f"imperium:{name}"}]
        }
    })


# ---------------------------------------------------------------------------
# 5. GECKOLIB 4 3D MODELS (.geo.json + .animation.json + UV textures)
# ---------------------------------------------------------------------------
def generate_geckolib_models():
    # --- A. CARTHAGINIAN WAR ELEPHANT (3D Blockbench/GeckoLib Model) ---
    war_elephant_geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.war_elephant",
                "texture_width": 128,
                "texture_height": 128,
                "visible_bounds_width": 5,
                "visible_bounds_height": 5,
                "visible_bounds_offset": [0, 2.2, 0]
            },
            "bones": [
                {
                    "name": "root",
                    "pivot": [0, 0, 0]
                },
                {
                    "name": "body",
                    "parent": "root",
                    "pivot": [0, 24, 0],
                    "cubes": [
                        {"origin": [-14, 16, -20], "size": [28, 22, 38], "uv": [0, 0]},
                        # Punic crimson-gold war blanket
                        {"origin": [-15, 22, -12], "size": [30, 17, 24], "uv": [0, 60]}
                    ]
                },
                {
                    "name": "howdah",
                    "parent": "body",
                    "pivot": [0, 38, -2],
                    "cubes": [
                        # Wooden battle tower platform & crenellated walls
                        {"origin": [-12, 38, -11], "size": [24, 3, 22], "uv": [0, 102]},
                        {"origin": [-12, 41, -11], "size": [24, 11, 2], "uv": [76, 60]},
                        {"origin": [-12, 41, 9], "size": [24, 11, 2], "uv": [76, 74]},
                        {"origin": [-12, 41, -9], "size": [2, 11, 18], "uv": [88, 0]},
                        {"origin": [10, 41, -9], "size": [2, 11, 18], "uv": [88, 30]}
                    ]
                },
                {
                    "name": "head",
                    "parent": "body",
                    "pivot": [0, 30, -20],
                    "cubes": [
                        {"origin": [-10, 20, -34], "size": [20, 18, 16], "uv": [0, 0]},
                        # Bronze armored forehead plate
                        {"origin": [-9, 25, -35], "size": [18, 12, 2], "uv": [92, 92]}
                    ]
                },
                {
                    "name": "trunk",
                    "parent": "head",
                    "pivot": [0, 24, -34],
                    "cubes": [
                        {"origin": [-3.5, 8, -39], "size": [7, 17, 6], "uv": [94, 106]}
                    ]
                },
                {
                    "name": "tusks",
                    "parent": "head",
                    "pivot": [0, 22, -33],
                    "cubes": [
                        {"origin": [-8, 17, -48], "size": [3, 3, 16], "uv": [60, 106]},
                        {"origin": [5, 17, -48], "size": [3, 3, 16], "uv": [60, 106]}
                    ]
                },
                {
                    "name": "left_ear",
                    "parent": "head",
                    "pivot": [10, 30, -24],
                    "cubes": [
                        {"origin": [10, 20, -26], "size": [2, 16, 12], "uv": [0, 0]}
                    ]
                },
                {
                    "name": "right_ear",
                    "parent": "head",
                    "pivot": [-10, 30, -24],
                    "cubes": [
                        {"origin": [-12, 20, -26], "size": [2, 16, 12], "uv": [0, 0]}
                    ]
                },
                {
                    "name": "leg_fl",
                    "parent": "root",
                    "pivot": [9, 16, -13],
                    "cubes": [{"origin": [5, 0, -17], "size": [8, 17, 8], "uv": [0, 0]}]
                },
                {
                    "name": "leg_fr",
                    "parent": "root",
                    "pivot": [-9, 16, -13],
                    "cubes": [{"origin": [-13, 0, -17], "size": [8, 17, 8], "uv": [0, 0]}]
                },
                {
                    "name": "leg_bl",
                    "parent": "root",
                    "pivot": [9, 16, 11],
                    "cubes": [{"origin": [5, 0, 7], "size": [8, 17, 8], "uv": [0, 0]}]
                },
                {
                    "name": "leg_br",
                    "parent": "root",
                    "pivot": [-9, 16, 11],
                    "cubes": [{"origin": [-13, 0, 7], "size": [8, 17, 8], "uv": [0, 0]}]
                }
            ]
        }]
    }
    write_json(ASSETS / "geo/war_elephant.geo.json", war_elephant_geo)

    war_elephant_anim = {
        "format_version": "1.8.0",
        "animations": {
            "animation.war_elephant.idle": {
                "loop": True,
                "animation_length": 2.0,
                "bones": {
                    "trunk": {"rotation": {"0.0": [0, 0, 0], "1.0": [-10, 0, 6], "2.0": [0, 0, 0]}},
                    "left_ear": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 14, 0], "2.0": [0, 0, 0]}},
                    "right_ear": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, -14, 0], "2.0": [0, 0, 0]}}
                }
            },
            "animation.war_elephant.walk": {
                "loop": True,
                "animation_length": 1.2,
                "bones": {
                    "leg_fl": {"rotation": {"0.0": [22, 0, 0], "0.6": [-22, 0, 0], "1.2": [22, 0, 0]}},
                    "leg_br": {"rotation": {"0.0": [22, 0, 0], "0.6": [-22, 0, 0], "1.2": [22, 0, 0]}},
                    "leg_fr": {"rotation": {"0.0": [-22, 0, 0], "0.6": [22, 0, 0], "1.2": [-22, 0, 0]}},
                    "leg_bl": {"rotation": {"0.0": [-22, 0, 0], "0.6": [22, 0, 0], "1.2": [-22, 0, 0]}},
                    "trunk": {"rotation": {"0.0": [-8, 0, 0], "0.6": [12, 0, 0], "1.2": [-8, 0, 0]}}
                }
            },
            "animation.war_elephant.attack": {
                "loop": False,
                "animation_length": 0.8,
                "bones": {
                    "head": {"rotation": {"0.0": [0, 0, 0], "0.35": [-28, 0, 0], "0.65": [18, 0, 0], "0.8": [0, 0, 0]}},
                    "trunk": {"rotation": {"0.0": [0, 0, 0], "0.35": [-45, 0, 0], "0.65": [35, 0, 0], "0.8": [0, 0, 0]}}
                }
            }
        }
    }
    write_json(ASSETS / "animations/war_elephant.animation.json", war_elephant_anim)

    # War Elephant 128x128 texture (grey hide, crimson-gold Punic blanket, wood howdah, ivory tusks, bronze plate)
    etex = Image.new("RGBA", (128, 128), (118, 114, 112, 255))
    ep = etex.load()
    for y in range(128):
        for x in range(128):
            if 60 <= y < 100 and x < 76:
                # Crimson-gold Punic blanket
                c = (212, 168, 52) if (y in (60, 61, 98, 99) or x % 12 == 0) else (142, 24, 34)
                ep[x, y] = shade(c, random.randint(-8, 8))
            elif y >= 100 and x < 60:
                # Wooden howdah
                ep[x, y] = shade((124, 82, 46), random.randint(-10, 10))
            elif y >= 104 and 60 <= x < 92:
                # Ivory tusks
                ep[x, y] = shade((242, 236, 218), random.randint(-5, 5))
            elif y >= 90 and x >= 92:
                # Bronze forehead armor
                ep[x, y] = shade((192, 140, 48), random.randint(-8, 8))
            else:
                ep[x, y] = shade((116, 112, 108), random.randint(-9, 9))
    save_img(ASSETS / "textures/entity/war_elephant.png", etex)

    # --- B. PRIMUS PALUS (3D GeckoLib Arena Boss) ---
    boss_geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.primus_palus",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 2.5,
                "visible_bounds_height": 3.2,
                "visible_bounds_offset": [0, 1.5, 0]
            },
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {
                    "name": "body", "parent": "root", "pivot": [0, 14, 0],
                    "cubes": [
                        {"origin": [-5, 14, -3], "size": [10, 14, 6], "uv": [16, 16]},
                        {"origin": [-5, 13, 3], "size": [10, 14, 1], "uv": [44, 32]}  # Crimson cape
                    ]
                },
                {
                    "name": "head", "parent": "body", "pivot": [0, 28, 0],
                    "cubes": [
                        {"origin": [-4.5, 28, -4.5], "size": [9, 9, 9], "uv": [0, 0]},
                        {"origin": [-1, 37, -5], "size": [2, 5, 10], "uv": [36, 0]}  # Red Galea Plume
                    ]
                },
                {
                    "name": "right_arm", "parent": "body", "pivot": [-6, 26, 0],
                    "cubes": [
                        {"origin": [-10, 14, -2.5], "size": [5, 14, 5], "uv": [40, 16]},
                        {"origin": [-8.5, 14, -14], "size": [1.5, 2.5, 13], "uv": [0, 44]}  # Golden Gladius
                    ]
                },
                {
                    "name": "left_arm", "parent": "body", "pivot": [6, 26, 0],
                    "cubes": [
                        {"origin": [5, 14, -2.5], "size": [5, 14, 5], "uv": [40, 16]},
                        {"origin": [9, 12, -6], "size": [2, 16, 10], "uv": [0, 20]}  # 3D Scutum
                    ]
                },
                {
                    "name": "right_leg", "parent": "root", "pivot": [-2.5, 14, 0],
                    "cubes": [{"origin": [-5, 0, -2.5], "size": [5, 14, 5], "uv": [0, 16]}]
                },
                {
                    "name": "left_leg", "parent": "root", "pivot": [2.5, 14, 0],
                    "cubes": [{"origin": [0, 0, -2.5], "size": [5, 14, 5], "uv": [0, 16]}]
                }
            ]
        }]
    }
    write_json(ASSETS / "geo/primus_palus.geo.json", boss_geo)

    boss_anim = {
        "format_version": "1.8.0",
        "animations": {
            "animation.primus_palus.idle": {
                "loop": True,
                "animation_length": 2.0,
                "bones": {
                    "right_arm": {"rotation": {"0.0": [0, 0, 0], "1.0": [-6, 0, 4], "2.0": [0, 0, 0]}},
                    "left_arm": {"rotation": {"0.0": [0, 0, 0], "1.0": [4, 0, -4], "2.0": [0, 0, 0]}}
                }
            },
            "animation.primus_palus.walk": {
                "loop": True,
                "animation_length": 0.9,
                "bones": {
                    "right_leg": {"rotation": {"0.0": [32, 0, 0], "0.45": [-32, 0, 0], "0.9": [32, 0, 0]}},
                    "left_leg": {"rotation": {"0.0": [-32, 0, 0], "0.45": [32, 0, 0], "0.9": [-32, 0, 0]}},
                    "right_arm": {"rotation": {"0.0": [-24, 0, 0], "0.45": [20, 0, 0], "0.9": [-24, 0, 0]}}
                }
            },
            "animation.primus_palus.attack": {
                "loop": False,
                "animation_length": 0.55,
                "bones": {
                    "right_arm": {"rotation": {"0.0": [0, 0, 0], "0.2": [-95, 0, 15], "0.4": [35, 0, -25], "0.55": [0, 0, 0]}},
                    "body": {"rotation": {"0.0": [0, 0, 0], "0.25": [0, -20, 0], "0.45": [0, 25, 0], "0.55": [0, 0, 0]}}
                }
            }
        }
    }
    write_json(ASSETS / "animations/primus_palus.animation.json", boss_anim)

    btex = Image.new("RGBA", (64, 64), (206, 160, 52, 255))
    bp = btex.load()
    for y in range(64):
        for x in range(64):
            if y < 14 and x >= 34:
                bp[x, y] = shade((192, 24, 28), random.randint(-10, 10))  # Plume
            elif y >= 30 and x >= 42:
                bp[x, y] = shade((166, 22, 28), random.randint(-8, 8))  # Cape
            elif y >= 42 and x < 24:
                bp[x, y] = shade((238, 224, 152), random.randint(-8, 8))  # Golden Gladius
            else:
                bp[x, y] = shade((204, 156, 48), random.randint(-10, 10))
    save_img(ASSETS / "textures/entity/primus_palus.png", btex)

    # Humanoid faction entity skins (64x64 standard biped)
    faction_skins = {
        "roman_legionary": ((166, 28, 30), (192, 196, 204), (218, 174, 62)),
        "roman_centurion": ((184, 22, 26), (214, 172, 54), (235, 220, 180)),
        "gladiator": ((154, 108, 62), (186, 146, 74), (168, 32, 34)),
        "punic_spearman": ((118, 32, 128), (212, 174, 68), (222, 206, 176)),
        "germanic_berserker": ((96, 68, 46), (134, 102, 74), (176, 44, 38)),
        "celtic_warrior": ((38, 96, 138), (58, 122, 78), (212, 176, 74)),
        "celtic_druid": ((42, 104, 62), (226, 222, 206), (212, 182, 68)),
        "parthian_cataphract": ((182, 148, 64), (156, 36, 44), (222, 196, 118)),
        "egyptian_guardian": ((214, 174, 54), (34, 116, 158), (238, 228, 202)),
        "greek_hoplite": ((42, 84, 158), (206, 152, 52), (232, 226, 214)),
        "dacian_falxman": ((124, 54, 42), (174, 166, 152), (188, 146, 62)),
        "rebel_legionary": ((58, 24, 42), (88, 86, 94), (182, 42, 48)),
        "numidian_skirmisher": ((208, 168, 102), (152, 62, 34), (226, 214, 186)),
        "arena_lion": ((198, 146, 68), (124, 72, 28), (226, 188, 112)),
    }
    for ename, (primary, secondary, accent) in faction_skins.items():
        im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        p = im.load()
        for y in range(64):
            for x in range(64):
                if y < 16 and x < 32:
                    # Head / helmet
                    c = accent if y < 6 else ((218, 178, 142) if (10 <= y <= 13 and 9 <= x <= 14) else secondary)
                    p[x, y] = shade(c, random.randint(-7, 7))
                elif 16 <= y < 48 and x < 56:
                    c = primary if (y % 5 != 0) else accent
                    p[x, y] = shade(c, random.randint(-8, 8))
        save_img(ASSETS / f"textures/entity/{ename}.png", im)


# ---------------------------------------------------------------------------
# 6. REGISTER ALL BLOCKS, ITEMS, 1.21.4 DEFINITIONS, RECIPES & LANG
# ---------------------------------------------------------------------------
BLOCKS = [
    ("travertine", "Travertin", "Travertine", "cube_all"),
    ("polished_travertine", "Polierter Travertin", "Polished Travertine", "cube_all"),
    ("travertine_bricks", "Travertinziegel", "Travertine Bricks", "cube_all"),
    ("roman_pillar", "Römische Säule", "Roman Pillar", "cube_column"),
    ("carrara_marble", "Carrara-Marmor", "Carrara Marble", "cube_all"),
    ("terracotta_tiles", "Terrakotta-Dachziegel", "Terracotta Roof Tiles", "cube_all"),
    ("roman_mosaic_eagle", "Römisches Adlermosaik", "Roman Eagle Mosaic", "cube_all"),
    ("roman_mosaic_wave", "Römisches Wellenmosaik", "Roman Wave Mosaic", "cube_all"),
    ("roman_mosaic_sun", "Römisches Sonnenmosaik", "Roman Sun Mosaic", "cube_all"),
    ("opus_reticulatum", "Opus Reticulatum", "Opus Reticulatum", "cube_all"),
    ("arena_sand", "Arena-Sand", "Arena Sand", "cube_all"),
    ("orichalcum_ore", "Orichalcum-Erz", "Orichalcum Ore", "cube_all"),
    ("orichalcum_block", "Orichalcum-Block", "Block of Orichalcum", "cube_all"),
    ("arena_altar", "Ara Arenae (Arena-Altar)", "Ara Arenae (Arena Altar)", "cube_all"),
    ("culina_press", "Culina (Amphoren-Kelter)", "Culina Press", "cube_all"),
    ("roman_brazier", "Bronzene Feuerschale", "Roman Bronze Brazier", "cube_all"),
    ("amphora_block", "Römische Amphore", "Roman Amphora", "cube_all"),
    ("antiquitas_portal", "Arcus-Temporis-Portal", "Arcus Temporis Portal", "cube_all"),
]


def register_block_assets(lang_de, lang_en):
    for bid, de, en, btype in BLOCKS:
        lang_de[f"block.imperium.{bid}"] = de
        lang_en[f"block.imperium.{bid}"] = en
        lang_de[f"item.imperium.{bid}"] = de
        lang_en[f"item.imperium.{bid}"] = en

        write_json(ASSETS / f"blockstates/{bid}.json", {
            "variants": {"": {"model": f"imperium:block/{bid}"}}
        })

        if btype == "cube_column":
            write_json(ASSETS / f"models/block/{bid}.json", {
                "parent": "minecraft:block/cube_column",
                "textures": {
                    "end": f"imperium:block/{bid}_top",
                    "side": f"imperium:block/{bid}"
                }
            })
        else:
            write_json(ASSETS / f"models/block/{bid}.json", {
                "parent": "minecraft:block/cube_all",
                "textures": {"all": f"imperium:block/{bid}"}
            })

        write_json(ASSETS / f"models/item/{bid}.json", {
            "parent": f"imperium:block/{bid}"
        })
        # CRITICAL 1.21.4 Client Item Definition!
        write_json(ASSETS / f"items/{bid}.json", {
            "model": {"type": "minecraft:model", "model": f"imperium:item/{bid}"}
        })

        # Block loot table (1.21+ singular loot_table)
        if bid != "antiquitas_portal":
            drop_item = "imperium:raw_orichalcum" if bid == "orichalcum_ore" else f"imperium:{bid}"
            write_json(DATA / f"loot_table/blocks/{bid}.json", {
                "type": "minecraft:block",
                "pools": [{
                    "rolls": 1,
                    "entries": [{"type": "minecraft:item", "name": drop_item}],
                    "conditions": [{"condition": "minecraft:survives_explosion"}]
                }]
            })


def register_item_assets(lang_de, lang_en):
    items_dir = ASSETS / "textures/item"

    # (id, de, en, category, draw_fn)
    item_specs = [
        # Roman Weapons
        ("gladius", "Römischer Gladius", "Roman Gladius", "handheld", lambda: draw_sword((214, 220, 228), (118, 66, 36), (218, 174, 58))),
        ("primus_palus_gladius", "Gladius des Primus Palus", "Gladius of the Primus Palus", "handheld", lambda: draw_sword((245, 208, 72), (146, 24, 28), (255, 232, 128))),
        ("pilum", "Römisches Pilum (Wurfspeer)", "Roman Pilum", "handheld", lambda: draw_sword((196, 202, 210), (132, 84, 46), (200, 158, 56), spear=True)),
        ("spatha", "Römische Spatha", "Roman Spatha", "handheld", lambda: draw_sword((206, 212, 222), (98, 56, 34), (192, 152, 58))),
        ("hasta", "Römische Hasta", "Roman Hasta", "handheld", lambda: draw_sword((204, 210, 218), (108, 68, 38), (212, 168, 56), spear=True)),
        ("scutum", "Römisches Scutum (Großschild)", "Roman Scutum", "generated", lambda: draw_shield((168, 26, 30), (218, 174, 54), (242, 208, 78))),

        # Gladiator Weapons
        ("tridens", "Tridens (Gladiatoren-Dreizack)", "Gladiator Tridens", "handheld", lambda: draw_sword((188, 204, 214), (126, 86, 48), (196, 152, 58), trident=True)),
        ("rete", "Rete (Gladiatoren-Wurfnetz)", "Gladiator Rete (Net)", "generated", lambda: draw_scroll_or_book((186, 164, 126), (116, 92, 62))),
        ("sica", "Thraex-Sica", "Thraex Sica", "handheld", lambda: draw_sword((204, 208, 214), (112, 68, 42), (186, 146, 56), curved=True)),

        # Carthaginian
        ("falcata", "Karthagische Falcata", "Carthaginian Falcata", "handheld", lambda: draw_sword((214, 218, 224), (124, 46, 128), (218, 176, 62), curved=True)),
        ("punic_shield", "Punischer Rundschild", "Punic Shield", "generated", lambda: draw_shield((112, 32, 126), (218, 176, 58), (235, 214, 118))),
        ("carthage_war_horn", "Kriegshorn von Karthago", "War Horn of Carthage", "generated", lambda: draw_food((218, 176, 62), (126, 32, 134), cup=True)),

        # Germanic
        ("framea", "Germanische Framea", "Germanic Framea", "handheld", lambda: draw_sword((184, 190, 198), (94, 62, 38), (138, 112, 74), spear=True)),
        ("francisca", "Germanische Francisca (Wurfaxt)", "Germanic Francisca", "handheld", lambda: draw_sword((182, 188, 196), (102, 66, 38), (146, 118, 82), axe=True)),
        ("seax", "Germanischer Seax", "Germanic Seax", "handheld", lambda: draw_sword((192, 196, 204), (88, 58, 36), (164, 136, 86))),

        # Celtic / Parthian / Egyptian / Greek / Dacian
        ("celtic_longsword", "Keltisches Langschwert", "Celtic Longsword", "handheld", lambda: draw_sword((198, 208, 216), (42, 108, 136), (212, 174, 62))),
        ("carnyx", "Keltisches Carnyx-Kriegshorn", "Celtic Carnyx Horn", "generated", lambda: draw_food((196, 152, 54), (42, 112, 92), cup=True)),
        ("parthian_bow", "Parthischer Kompositbogen", "Parthian Composite Bow", "generated", lambda: draw_sword((206, 162, 68), (146, 34, 42), (228, 192, 94), curved=True)),
        ("akinakes", "Parthischer Akinakes", "Parthian Akinakes", "handheld", lambda: draw_sword((216, 218, 224), (154, 34, 42), (222, 182, 68))),
        ("khopesh", "Ägyptisches Khopesh", "Egyptian Khopesh", "handheld", lambda: draw_sword((224, 188, 72), (34, 116, 156), (238, 204, 86), curved=True)),
        ("xiphos", "Griechisches Xiphos", "Greek Xiphos", "handheld", lambda: draw_sword((208, 162, 68), (42, 82, 154), (218, 174, 64))),
        ("hoplite_aspis", "Griechischer Hopliten-Aspis", "Greek Hoplite Aspis", "generated", lambda: draw_shield((198, 152, 54), (226, 188, 78), (42, 82, 154))),
        ("dacian_falx", "Dakische Zweihand-Falx", "Dacian Falx", "handheld", lambda: draw_sword((194, 198, 206), (118, 52, 42), (178, 146, 74), curved=True)),

        # Special & Edicts
        ("ignis_vestae", "Ignis Vestae (Portal-Flamme)", "Ignis Vestae (Portal Igniter)", "handheld", lambda: draw_food((248, 158, 34), (255, 228, 112), cup=True)),
        ("tabula_honorum", "Tabula Honorum (Talentbaum)", "Tabula Honorum (Talent Tree)", "generated", lambda: draw_scroll_or_book((236, 226, 198), (206, 162, 48))),
        ("codex_imperii", "Codex Imperii (Handbuch)", "Codex Imperii (Guidebook)", "generated", lambda: draw_scroll_or_book((156, 28, 34), (222, 182, 62))),
        ("edict_bronze", "Bronze-Gladiatoren-Edikt", "Bronze Gladiator Edict", "generated", lambda: draw_scroll_or_book((224, 206, 172), (176, 112, 54))),
        ("edict_silver", "Silber-Gladiatoren-Edikt", "Silver Gladiator Edict", "generated", lambda: draw_scroll_or_book((232, 228, 218), (176, 184, 196))),
        ("edict_gold", "Gold-Gladiatoren-Edikt (Elefanten-Boss)", "Gold Gladiator Edict (War Elephant)", "generated", lambda: draw_scroll_or_book((242, 226, 176), (228, 180, 42))),

        # Currency & Materials
        ("coin_as", "Römischer As (Bronze)", "Roman As (Bronze)", "generated", lambda: draw_coin((176, 112, 56))),
        ("coin_sestertius", "Römischer Sestertius (Messing)", "Roman Sestertius", "generated", lambda: draw_coin((208, 174, 68))),
        ("coin_denarius", "Römischer Denarius (Silber)", "Roman Denarius (Silver)", "generated", lambda: draw_coin((212, 218, 226))),
        ("coin_aureus", "Römischer Aureus (Gold)", "Roman Aureus (Gold)", "generated", lambda: draw_coin((242, 196, 48))),
        ("raw_orichalcum", "Rohes Orichalcum", "Raw Orichalcum", "generated", lambda: draw_food((216, 148, 44), (242, 196, 86))),
        ("orichalcum_ingot", "Orichalcum-Barren", "Orichalcum Ingot", "generated", lambda: draw_scroll_or_book((226, 162, 46), (252, 214, 92))),
        ("tyrian_purple", "Karthagischer Purpur", "Tyrian Purple Dye", "generated", lambda: draw_food((126, 28, 134), (176, 54, 186))),
        ("baltic_amber", "Germanischer Bernstein", "Baltic Amber", "generated", lambda: draw_coin((232, 142, 32))),

        # Roman & Ancient Cuisine
        ("puls", "Puls (Römischer Getreidebrei)", "Puls (Roman Porridge)", "generated", lambda: draw_food((212, 188, 134), (156, 114, 68))),
        ("panis_quadratus", "Panis Quadratus (Pompeji-Brot)", "Panis Quadratus", "generated", lambda: draw_food((196, 136, 68), (146, 92, 42))),
        ("garum", "Garum (Römische Fischsoße)", "Garum Sauce", "generated", lambda: draw_food((154, 92, 48), (196, 142, 72), cup=True)),
        ("moretum", "Moretum (Kräuter-Käse-Paste)", "Moretum Herb Cheese", "generated", lambda: draw_food((226, 222, 196), (76, 148, 62))),
        ("lucanica", "Lucanica (Römische Gewürzwurst)", "Lucanica Sausage", "generated", lambda: draw_food((164, 58, 42), (124, 38, 28))),
        ("globuli", "Globuli (Honig-Mohn-Bällchen)", "Globuli Honey Fritters", "generated", lambda: draw_food((232, 182, 62), (62, 48, 38))),
        ("mulsum", "Mulsum (Römischer Honigwein)", "Mulsum (Honeyed Wine)", "generated", lambda: draw_food((212, 152, 42), (168, 32, 46), cup=True)),
        ("posca", "Posca (Legionärs-Essigwasser)", "Posca (Legionary Drink)", "generated", lambda: draw_food((184, 118, 64), (218, 182, 118), cup=True)),
        ("falernian_wine", "Falerner Jahrgangswein", "Falernian Vintage Wine", "generated", lambda: draw_food((148, 22, 38), (224, 178, 56), cup=True)),
        ("olives", "Oliven", "Olives", "generated", lambda: draw_food((98, 126, 52), (56, 78, 34))),
        ("grapes", "Antike Weintrauben", "Ancient Grapes", "generated", lambda: draw_food((108, 42, 138), (74, 24, 96))),
        ("pomegranate", "Granatapfel", "Pomegranate", "generated", lambda: draw_food((188, 36, 46), (224, 82, 78))),
        ("dates", "Punische Datteln", "Punic Dates", "generated", lambda: draw_food((138, 72, 36), (176, 104, 54))),
        ("date_honey_flatbread", "Ägyptischer Dattel-Honig-Fladen", "Egyptian Date-Honey Flatbread", "generated", lambda: draw_food((216, 168, 78), (154, 88, 36))),
    ]

    # Armor items + 1.21.4 equipment assets
    armor_sets = [
        ("lorica_segmentata", "Lorica Segmentata", "Lorica Segmentata", (196, 202, 212), (178, 28, 32)),
        ("lorica_musculata", "Lorica Musculata", "Lorica Musculata", (222, 178, 54), (172, 24, 28)),
        ("sacred_band", "Heilige-Schar", "Sacred Band", (118, 34, 132), (218, 178, 62)),
        ("berserker", "Berserker", "Berserker", (104, 72, 46), (168, 46, 38)),
    ]
    slot_names = [
        ("helmet", "Helm", "Helmet"),
        ("chestplate", "Brustpanzer", "Chestplate"),
        ("leggings", "Beinschienen", "Leggings"),
        ("boots", "Caligae (Stiefel)", "Boots"),
    ]
    for mat_id, de_prefix, en_prefix, pri, tri in armor_sets:
        generate_equipment_armor(mat_id, pri, tri)
        for s_id, s_de, s_en in slot_names:
            item_specs.append((
                f"{mat_id}_{s_id}",
                f"{de_prefix}-{s_de}",
                f"{en_prefix} {s_en}",
                "generated",
                lambda s=s_id, p=pri, t=tri: draw_armor_icon(s, p, t)
            ))

    # Corona Aurea (single golden laurel crown helmet)
    generate_equipment_armor("corona_aurea", (242, 198, 52), (196, 32, 34))
    item_specs.append(("corona_aurea", "Corona Aurea (Goldener Lorbeerkranz)", "Corona Aurea (Golden Crown)", "generated", lambda: draw_armor_icon("helmet", (242, 198, 52), (186, 28, 32))))

    # Spawn eggs for all 16 mobs
    spawn_eggs = [
        ("legionary_spawn_egg", "Römischer Legionär", "Roman Legionary", (166, 28, 30), (206, 210, 218)),
        ("centurion_spawn_egg", "Römischer Zenturio", "Roman Centurion", (184, 22, 26), (228, 184, 54)),
        ("gladiator_spawn_egg", "Gladiator", "Gladiator", (164, 114, 62), (186, 34, 34)),
        ("primus_palus_spawn_egg", "Boss: Maximus (Primus Palus)", "Boss: Maximus (Primus Palus)", (226, 178, 48), (186, 22, 26)),
        ("war_elephant_spawn_egg", "Boss: Karthagischer Kriegselefant", "Boss: Carthaginian War Elephant", (118, 114, 110), (146, 28, 134)),
        ("punic_spearman_spawn_egg", "Karthagischer Speerkämpfer", "Carthaginian Spearman", (118, 32, 132), (218, 178, 58)),
        ("germanic_berserker_spawn_egg", "Germanischer Berserker", "Germanic Berserker", (98, 68, 44), (182, 42, 36)),
        ("celtic_warrior_spawn_egg", "Keltischer Schwertkämpfer", "Celtic Warrior", (38, 98, 138), (214, 178, 62)),
        ("celtic_druid_spawn_egg", "Keltischer Druide", "Celtic Druid", (42, 112, 62), (232, 226, 206)),
        ("parthian_cataphract_spawn_egg", "Parthischer Kataphrakt", "Parthian Cataphract", (196, 158, 58), (158, 34, 42)),
        ("egyptian_guardian_spawn_egg", "Ägyptischer Khopesh-Wächter", "Egyptian Khopesh Guardian", (218, 178, 54), (34, 118, 162)),
        ("greek_hoplite_spawn_egg", "Griechischer Hoplit", "Greek Hoplite", (42, 84, 158), (212, 162, 54)),
        ("dacian_falxman_spawn_egg", "Dakischer Falx-Krieger", "Dacian Falxman", (128, 56, 42), (192, 186, 172)),
        ("rebel_legionary_spawn_egg", "Bürgerkriegs-Rebellen-Legionär", "Civil War Rebel Legionary", (56, 24, 42), (186, 36, 42)),
        ("numidian_skirmisher_spawn_egg", "Numidischer Speerwerfer", "Numidian Skirmisher", (212, 172, 102), (154, 62, 34)),
        ("arena_lion_spawn_egg", "Arena-Löwe", "Arena Lion", (202, 148, 64), (124, 72, 28)),
    ]
    for eid, de_name, en_name, c1, c2 in spawn_eggs:
        item_specs.append((eid, f"Spawn-Ei: {de_name}", f"{en_name} Spawn Egg", "generated", lambda a=c1, b=c2: draw_spawn_egg(a, b)))

    for iid, de, en, parent_type, fn in item_specs:
        lang_de[f"item.imperium.{iid}"] = de
        lang_en[f"item.imperium.{iid}"] = en
        save_img(items_dir / f"{iid}.png", fn())
        write_json(ASSETS / f"models/item/{iid}.json", {
            "parent": f"minecraft:item/{parent_type}",
            "textures": {"layer0": f"imperium:item/{iid}"}
        })
        # CRITICAL 1.21.4 Client Item Definition!
        write_json(ASSETS / f"items/{iid}.json", {
            "model": {"type": "minecraft:model", "model": f"imperium:item/{iid}"}
        })


# ---------------------------------------------------------------------------
# 7. DIMENSION (`imperium:antiquitas`) & 11 HISTORICAL BIOMES
# ---------------------------------------------------------------------------
BIOMES = [
    # (id, de, en, temp, downfall, sky, fog, water, grass, foliage, mobs)
    ("latium_plains", "Latium-Ebenen (Rom)", "Latium Plains (Rome)", 0.85, 0.4, 0x78B6FF, 0xDCEAFF, 0x2B8CD6, 0x8CB850, 0x6AA33E, [("imperium:roman_legionary", 14), ("imperium:roman_centurion", 4)]),
    ("tuscan_cypress_hills", "Toskanische Zypressenhügel", "Tuscan Cypress Hills", 0.8, 0.45, 0x7AB8FF, 0xE2EEFF, 0x2E90D8, 0x7BA648, 0x4E7A38, [("imperium:roman_legionary", 10), ("imperium:gladiator", 4)]),
    ("vesuvius_basalt_peaks", "Vesuv-Basaltgipfel", "Vesuvius Basalt Peaks", 1.2, 0.1, 0x8A6F63, 0x70584E, 0x3A5468, 0x7A7452, 0x625D44, [("imperium:gladiator", 8), ("imperium:arena_lion", 6)]),
    ("punic_dunes", "Punische Küstendünen (Karthago)", "Punic Dunes (Carthage)", 1.9, 0.05, 0x94C8FF, 0xF5DFB5, 0x1F94CC, 0xC4B462, 0xA89C4E, [("imperium:punic_spearman", 16), ("imperium:war_elephant", 2), ("imperium:arena_lion", 6)]),
    ("mare_nostrum", "Mare Nostrum (Mittelmeer)", "Mare Nostrum", 0.9, 0.6, 0x70B4FF, 0xCFE6FF, 0x1478C8, 0x86B658, 0x689C44, [("imperium:punic_spearman", 6)]),
    ("teutoburg_forest", "Teutoburger Urwald (Germania)", "Teutoburg Forest (Germania)", 0.45, 0.85, 0x64788C, 0x8899A8, 0x285672, 0x4E7842, 0x3A6132, [("imperium:germanic_berserker", 16)]),
    ("celtic_highlands", "Keltisches Hochland (Gallia)", "Celtic Highlands (Gallia)", 0.55, 0.75, 0x7496B8, 0xB8CCDC, 0x2D6D94, 0x5C9448, 0x467A38, [("imperium:celtic_warrior", 14), ("imperium:celtic_druid", 6)]),
    ("parthian_steppe", "Parthische Steppen (Ost-Imperium)", "Parthian Steppe (Eastern Empire)", 1.55, 0.15, 0xA8C8E8, 0xE8D2A8, 0x2E80A8, 0xBDA654, 0x9E8C42, [("imperium:parthian_cataphract", 14)]),
    ("nile_delta", "Nildelta-Oase (Ägypten)", "Nile Delta Oasis (Egypt)", 1.75, 0.3, 0x88C6FF, 0xF2E2B8, 0x1E98B4, 0x76B848, 0x569C38, [("imperium:egyptian_guardian", 15)]),
    ("aegean_coast", "Ägäische Kalksteinküste (Hellas)", "Aegean Limestone Coast (Hellas)", 0.95, 0.35, 0x6CB4FF, 0xD6EEFF, 0x1888D8, 0x96BA58, 0x729C44, [("imperium:greek_hoplite", 14)]),
    ("dacian_peaks", "Karpatische Daker-Gipfel (Dacia)", "Carpathian Dacian Peaks (Dacia)", 0.35, 0.65, 0x6F88A8, 0xA4B4C8, 0x2E6288, 0x64884E, 0x4E703E, [("imperium:dacian_falxman", 14)]),
    ("rubicon_battlefield", "Rubikon-Schlachtfeld (Bürgerkrieg)", "Rubicon Battlefield (Civil War)", 0.75, 0.5, 0x8C7E78, 0xB6A49A, 0x4A5866, 0x8C8254, 0x726A44, [("imperium:rebel_legionary", 16), ("imperium:roman_legionary", 10)]),
    ("numidian_savanna", "Numidische Savanne", "Numidian Savanna", 1.65, 0.12, 0x9EC6EE, 0xECD6A6, 0x2888A8, 0xC6AC52, 0xA89242, [("imperium:numidian_skirmisher", 16), ("imperium:arena_lion", 6)]),
]


def generate_dimension_and_biomes(lang_de, lang_en):
    # Dimension Type
    write_json(DATA / "dimension_type/antiquitas.json", {
        "ultrawarm": False,
        "natural": True,
        "piglin_safe": False,
        "respawn_anchor_works": False,
        "bed_works": True,
        "has_raids": True,
        "has_skylight": True,
        "has_ceiling": False,
        "coordinate_scale": 1.0,
        "ambient_light": 0.05,
        "logical_height": 384,
        "infiniburn": "#minecraft:infiniburn_overworld",
        "min_y": -64,
        "height": 384,
        "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7},
        "monster_spawn_block_light_limit": 0
    })

    # Multi-noise biome entries covering climate space cleanly across all 13 biomes!
    biome_entries = []
    n = len(BIOMES)
    for idx, (bid, de, en, temp, down, sky, fog, water, grass, foliage, mobs) in enumerate(BIOMES):
        lang_de[f"biome.imperium.{bid}"] = de
        lang_en[f"biome.imperium.{bid}"] = en

        spawners = {
            "monster": [
                {"type": mtype, "weight": w, "minCount": 1, "maxCount": 3}
                for mtype, w in mobs
            ],
            "creature": [
                {"type": "minecraft:sheep", "weight": 8, "minCount": 2, "maxCount": 4},
                {"type": "minecraft:horse", "weight": 6, "minCount": 1, "maxCount": 3}
            ],
            "ambient": [],
            "axolotls": [],
            "underground_water_creature": [],
            "water_creature": [],
            "water_ambient": [],
            "misc": []
        }

        write_json(DATA / f"worldgen/biome/{bid}.json", {
            "has_precipitation": down > 0.15,
            "temperature": temp,
            "downfall": down,
            "effects": {
                "sky_color": sky,
                "fog_color": fog,
                "water_color": water,
                "water_fog_color": 0x14385C,
                "grass_color": grass,
                "foliage_color": foliage
            },
            "spawners": spawners,
            "spawn_costs": {},
            "carvers": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"],
            "features": [
                [],
                ["minecraft:lake_lava_underground"],
                [],
                [],
                [],
                [],
                ["minecraft:ore_coal_upper", "minecraft:ore_iron_middle", "minecraft:ore_gold", "minecraft:ore_copper", "minecraft:ore_diamond"],
                [],
                [],
                ["minecraft:trees_plains" if down > 0.25 else "minecraft:patch_dead_bush", "minecraft:patch_grass_plain"]
            ]
        })

        # Spread evenly across temperature/humidity so every biome generates reliably
        t_val = -0.9 + (1.8 * idx / max(1, n - 1))
        h_val = -0.6 if idx % 2 == 0 else 0.6
        biome_entries.append({
            "biome": f"imperium:{bid}",
            "parameters": {
                "temperature": round(t_val, 3),
                "humidity": h_val,
                "continentalness": 0.2,
                "erosion": 0.0,
                "weirdness": 0.0,
                "depth": 0.0,
                "offset": 0.0
            }
        })

    write_json(DATA / "dimension/antiquitas.json", {
        "type": "imperium:antiquitas",
        "generator": {
            "type": "minecraft:noise",
            "settings": "minecraft:overworld",
            "biome_source": {
                "type": "minecraft:multi_noise",
                "biomes": biome_entries
            }
        }
    })


# ---------------------------------------------------------------------------
# 8. RECIPES (1.21+ format in data/imperium/recipe/)
# ---------------------------------------------------------------------------
def generate_recipes():
    recipes = {
        "ignis_vestae": {
            "type": "minecraft:crafting_shaped",
            "pattern": [" G ", "BFB", " S "],
            "key": {"G": "minecraft:gold_ingot", "B": "minecraft:blaze_powder", "F": "minecraft:flint_and_steel", "S": "minecraft:stick"},
            "result": {"id": "imperium:ignis_vestae", "count": 1}
        },
        "tabula_honorum": {
            "type": "minecraft:crafting_shaped",
            "pattern": ["GGG", "GBG", "GGG"],
            "key": {"G": "minecraft:gold_nugget", "B": "minecraft:book"},
            "result": {"id": "imperium:tabula_honorum", "count": 1}
        },
        "gladius": {
            "type": "minecraft:crafting_shaped",
            "pattern": [" I ", " I ", "GOG"],
            "key": {"I": "minecraft:iron_ingot", "G": "minecraft:gold_ingot", "O": "minecraft:stick"},
            "result": {"id": "imperium:gladius", "count": 1}
        },
        "pilum": {
            "type": "minecraft:crafting_shaped",
            "pattern": ["  I", " S ", "S  "],
            "key": {"I": "minecraft:iron_ingot", "S": "minecraft:stick"},
            "result": {"id": "imperium:pilum", "count": 2}
        },
        "scutum": {
            "type": "minecraft:crafting_shaped",
            "pattern": ["RGR", "RSR", "RGR"],
            "key": {"R": "minecraft:red_wool", "G": "minecraft:gold_ingot", "S": "minecraft:shield"},
            "result": {"id": "imperium:scutum", "count": 1}
        },
        "arena_altar": {
            "type": "minecraft:crafting_shaped",
            "pattern": ["GGG", "TDT", "TTT"],
            "key": {"G": "minecraft:gold_ingot", "T": "imperium:travertine", "D": "minecraft:diamond"},
            "result": {"id": "imperium:arena_altar", "count": 1}
        },
        "edict_bronze": {
            "type": "minecraft:crafting_shaped",
            "pattern": [" C ", "CPC", " C "],
            "key": {"C": "minecraft:copper_ingot", "P": "minecraft:paper"},
            "result": {"id": "imperium:edict_bronze", "count": 1}
        },
        "edict_silver": {
            "type": "minecraft:crafting_shaped",
            "pattern": [" I ", "IPI", " I "],
            "key": {"I": "minecraft:iron_ingot", "P": "imperium:edict_bronze"},
            "result": {"id": "imperium:edict_silver", "count": 1}
        },
        "edict_gold": {
            "type": "minecraft:crafting_shaped",
            "pattern": [" G ", "GPG", " G "],
            "key": {"G": "minecraft:gold_ingot", "P": "imperium:edict_silver"},
            "result": {"id": "imperium:edict_gold", "count": 1}
        },
        "travertine_from_sandstone": {
            "type": "minecraft:crafting_shaped",
            "pattern": ["SC", "CS"],
            "key": {"S": "minecraft:sandstone", "C": "minecraft:calcite"},
            "result": {"id": "imperium:travertine", "count": 4}
        },
        "travertine_bricks": {
            "type": "minecraft:crafting_shaped",
            "pattern": ["TT", "TT"],
            "key": {"T": "imperium:travertine"},
            "result": {"id": "imperium:travertine_bricks", "count": 4}
        },
        "roman_pillar": {
            "type": "minecraft:crafting_shaped",
            "pattern": ["T", "T", "T"],
            "key": {"T": "imperium:travertine"},
            "result": {"id": "imperium:roman_pillar", "count": 3}
        },
        "panis_quadratus": {
            "type": "minecraft:crafting_shaped",
            "pattern": ["WW", "WW"],
            "key": {"W": "minecraft:wheat"},
            "result": {"id": "imperium:panis_quadratus", "count": 2}
        },
        "mulsum": {
            "type": "minecraft:crafting_shapeless",
            "ingredients": ["minecraft:honey_bottle", "minecraft:sweet_berries", "minecraft:glass_bottle"],
            "result": {"id": "imperium:mulsum", "count": 1}
        },
        "orichalcum_ingot_smelting": {
            "type": "minecraft:smelting",
            "ingredient": "imperium:raw_orichalcum",
            "result": {"id": "imperium:orichalcum_ingot"},
            "experience": 1.2,
            "cookingtime": 200
        },
        "khopesh": {
            "type": "minecraft:crafting_shaped",
            "pattern": [" GG", "  G", " S "],
            "key": {"G": "minecraft:gold_ingot", "S": "minecraft:stick"},
            "result": {"id": "imperium:khopesh", "count": 1}
        },
        "dacian_falx": {
            "type": "minecraft:crafting_shaped",
            "pattern": [" II", " I ", "S  "],
            "key": {"I": "minecraft:iron_ingot", "S": "minecraft:stick"},
            "result": {"id": "imperium:dacian_falx", "count": 1}
        },
    }
    for rname, rdata in recipes.items():
        write_json(DATA / f"recipe/{rname}.json", rdata)


def main():
    lang_de = {
        "itemGroup.imperium.main": "IMPERIUM: AETERNUM",
        "key.categories.imperium": "IMPERIUM: AETERNUM",
        "key.imperium.cursus_honorum": "Cursus Honorum (Talentbaum öffnen)",
        "gui.imperium.cursus_honorum.title": "CURSUS HONORUM — Römisches Talentsystem",
        "gui.imperium.gloria": "Gloria-XP",
        "gui.imperium.points": "Talentpunkte",
        "gui.imperium.rank": "Rang",
        "entity.imperium.roman_legionary": "Römischer Legionär",
        "entity.imperium.roman_centurion": "Römischer Zenturio",
        "entity.imperium.gladiator": "Gladiator",
        "entity.imperium.primus_palus": "Maximus, Primus Palus",
        "entity.imperium.war_elephant": "Karthagischer Kriegselefant",
        "entity.imperium.punic_spearman": "Karthagischer Speerkämpfer",
        "entity.imperium.germanic_berserker": "Germanischer Berserker",
        "entity.imperium.celtic_warrior": "Keltischer Schwertkämpfer",
        "entity.imperium.celtic_druid": "Keltischer Druide",
        "entity.imperium.parthian_cataphract": "Parthischer Kataphrakt",
        "entity.imperium.egyptian_guardian": "Ägyptischer Khopesh-Wächter",
        "entity.imperium.greek_hoplite": "Griechischer Hoplit",
        "entity.imperium.dacian_falxman": "Dakischer Falx-Krieger",
        "entity.imperium.rebel_legionary": "Bürgerkriegs-Rebellen-Legionär",
        "entity.imperium.numidian_skirmisher": "Numidischer Speerwerfer",
        "entity.imperium.arena_lion": "Arena-Löwe",
        "entity.minecraft.villager.imperium.fabrus": "Römischer Waffenschmied (Fabrus)",
        "entity.minecraft.villager.imperium.lanista": "Gladiatoren-Trainer (Lanista)",
        "entity.minecraft.villager.imperium.popinarius": "Weinhändler & Koch (Popinarius)",
        "entity.minecraft.villager.imperium.mercator": "Fernhändler (Mercator)",
        "entity.minecraft.villager.imperium.praetor": "Römischer Praetor",
    }
    lang_en = {
        "itemGroup.imperium.main": "IMPERIUM: AETERNUM",
        "key.categories.imperium": "IMPERIUM: AETERNUM",
        "key.imperium.cursus_honorum": "Open Cursus Honorum (Talent Tree)",
        "gui.imperium.cursus_honorum.title": "CURSUS HONORUM — Roman Talent Tree",
        "gui.imperium.gloria": "Gloria XP",
        "gui.imperium.points": "Talent Points",
        "gui.imperium.rank": "Rank",
        "entity.imperium.roman_legionary": "Roman Legionary",
        "entity.imperium.roman_centurion": "Roman Centurion",
        "entity.imperium.gladiator": "Gladiator",
        "entity.imperium.primus_palus": "Maximus, Primus Palus",
        "entity.imperium.war_elephant": "Carthaginian War Elephant",
        "entity.imperium.punic_spearman": "Carthaginian Spearman",
        "entity.imperium.germanic_berserker": "Germanic Berserker",
        "entity.imperium.celtic_warrior": "Celtic Warrior",
        "entity.imperium.celtic_druid": "Celtic Druid",
        "entity.imperium.parthian_cataphract": "Parthian Cataphract",
        "entity.imperium.egyptian_guardian": "Egyptian Khopesh Guardian",
        "entity.imperium.greek_hoplite": "Greek Hoplite",
        "entity.imperium.dacian_falxman": "Dacian Falxman",
        "entity.imperium.rebel_legionary": "Civil War Rebel Legionary",
        "entity.imperium.numidian_skirmisher": "Numidian Skirmisher",
        "entity.imperium.arena_lion": "Arena Lion",
        "entity.minecraft.villager.imperium.fabrus": "Roman Weaponsmith (Fabrus)",
        "entity.minecraft.villager.imperium.lanista": "Gladiator Trainer (Lanista)",
        "entity.minecraft.villager.imperium.popinarius": "Vintner & Chef (Popinarius)",
        "entity.minecraft.villager.imperium.mercator": "Merchant (Mercator)",
        "entity.minecraft.villager.imperium.praetor": "Roman Praetor",
    }

    generate_mod_icon()
    generate_block_textures()
    generate_geckolib_models()
    register_block_assets(lang_de, lang_en)
    register_item_assets(lang_de, lang_en)
    generate_dimension_and_biomes(lang_de, lang_en)
    generate_recipes()

    write_json(ASSETS / "lang/de_de.json", lang_de)
    write_json(ASSETS / "lang/en_us.json", lang_en)
    print(f"SUCCESS: Generated all IMPERIUM: AETERNUM assets ({len(lang_de)} DE / {len(lang_en)} EN keys, {len(BIOMES)} biomes, 3D GeckoLib models, 1.21.4 item & equipment defs)!")


if __name__ == "__main__":
    main()
