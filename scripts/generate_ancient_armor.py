#!/usr/bin/env python3
"""
IMPERIUM: AETERNUM v1.3.0 — AAA Ancient Armor, 128x64 HD UV Humanoid Atlas,
Native Minecraft 1.21.4 Dyeable Overlays (#minecraft:dyeable) & Full 11-Material
Armor Trim Support (#minecraft:trimmable_armor) Generator!

Generates 12 complete historical ancient armor sets (48 pieces) + Corona Aurea (49 pieces total):
- True 128x64 HD UV-mapped worn armor textures (`humanoid` & `humanoid_leggings`) with:
  * Base metal/fur/scale/chainmail/visor layer (`<set>.png`) — gleaming un-tinted metal!
  * Grayscale dyeable cloth/plume/tunic/cape layer (`<set>_dye.png`) — tints in ANY of 16M+ Minecraft dye colors!
- True 32x32 HD layered inventory item icons (`layer0` = dyeable cloth, `layer1` = crisp metallic armor)
  + LabPBR 1.3 `_n.png` & `_s.png` Iris Shader maps
  + All 11 vanilla 1.21.4 Armor Trim item models (`quartz, iron, netherite, redstone, copper, gold, emerald, diamond, lapis, amethyst, resin`)!
- Official Minecraft tags: `dyeable.json`, `trimmable_armor.json`, `head_armor.json`, `chest_armor.json`, `leg_armor.json`, `foot_armor.json`.
- Crafting recipes & full DE/EN translations!
"""

import json
import math
import random
from pathlib import Path
from PIL import Image

ROOT = Path("/home/antigravity/imperium-aeternum")
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/imperium"
DATA = RES / "data/imperium"
MC_TAGS = RES / "data/minecraft/tags/item"

random.seed(130)

TRIM_MATERIALS = [
    "quartz", "iron", "netherite", "redstone", "copper",
    "gold", "emerald", "diamond", "lapis", "amethyst", "resin"
]


def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


def save_img(path: Path, img: Image.Image):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "PNG")


def clamp(v, lo=0, hi=255):
    return max(lo, min(hi, int(round(v))))


def shade(rgb, delta, a=255):
    return (clamp(rgb[0] + delta), clamp(rgb[1] + delta), clamp(rgb[2] + delta), a)


def rgb_to_signed_int(rgb):
    """Convert (r, g, b) to signed 32-bit ARGB int for Minecraft 1.21.4 dye defaults."""
    val = (0xFF << 24) | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2]
    return val - 0x100000000 if val >= 0x80000000 else val


# ---------------------------------------------------------------------------
# 12 AUTHENTIC ANCIENT ARMOR SETS
# ---------------------------------------------------------------------------
# (id, de_prefix, en_prefix, style, metal_rgb, trim_rgb, default_dye_rgb, f0_metal, craft_mat)
ARMOR_SETS = [
    ("lorica_segmentata", "Lorica Segmentata", "Lorica Segmentata", "segmentata",
     (198, 206, 218), (222, 178, 58), (184, 28, 32), 230, "minecraft:iron_ingot"),
    ("lorica_hamata", "Lorica Hamata (Kettenhemd)", "Lorica Hamata (Chainmail)", "hamata",
     (168, 174, 184), (206, 152, 54), (168, 36, 36), 230, "minecraft:chain"),
    ("lorica_squamata", "Lorica Squamata (Schuppen)", "Lorica Squamata (Scale)", "squamata",
     (214, 164, 58), (242, 204, 86), (164, 28, 34), 238, "minecraft:copper_ingot"),
    ("lorica_musculata", "Lorica Musculata (Kaiser)", "Lorica Musculata (Imperial)", "musculata",
     (234, 188, 58), (255, 224, 108), (156, 20, 48), 255, "minecraft:gold_ingot"),
    ("praetorian_guard", "Prätorianer-Garde", "Praetorian Guard", "praetorian",
     (54, 52, 62), (236, 190, 56), (124, 24, 146), 236, "imperium:orichalcum_ingot"),
    ("gladiator_murmillo", "Murmillo-Gladiator", "Murmillo Gladiator", "murmillo",
     (196, 148, 62), (228, 190, 92), (186, 46, 32), 238, "minecraft:copper_ingot"),
    ("sacred_band", "Karthagische Heilige Schar", "Carthaginian Sacred Band", "punic",
     (208, 162, 66), (238, 204, 96), (132, 28, 148), 238, "imperium:tyrian_purple"),
    ("greek_hoplite", "Griechischer Hoplit", "Greek Hoplite", "hoplite",
     (216, 166, 56), (244, 210, 96), (34, 88, 176), 238, "minecraft:copper_ingot"),
    ("parthian_cataphract", "Parthischer Kataphrakt", "Parthian Cataphract", "cataphract",
     (194, 186, 168), (226, 182, 58), (176, 36, 44), 232, "minecraft:iron_ingot"),
    ("berserker", "Germanischer Berserker", "Germanic Berserker", "berserker",
     (108, 76, 48), (168, 174, 184), (146, 38, 34), 230, "minecraft:leather"),
    ("celtic_chieftain", "Keltischer Häuptling", "Celtic Chieftain", "celtic",
     (192, 152, 64), (226, 190, 82), (38, 118, 158), 238, "minecraft:copper_ingot"),
    ("egyptian_pharaoh", "Ägyptischer Pharao-Wächter", "Egyptian Pharaoh Guard", "egyptian",
     (242, 198, 56), (255, 228, 110), (30, 126, 178), 255, "minecraft:gold_ingot"),
]

SLOTS = [
    ("helmet", "Helm", "Helmet"),
    ("chestplate", "Brustpanzer", "Chestplate"),
    ("leggings", "Beinschienen", "Leggings"),
    ("boots", "Caligae (Stiefel)", "Boots"),
]


# ---------------------------------------------------------------------------
# 1. TRUE 128x64 HD UV-MAPPED HUMANOID ARMOR SHEETS (METAL + DYEABLE OVERLAY!)
# ---------------------------------------------------------------------------
def fill_rect(px, x0, y0, w, h, fn):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            c = fn(x - x0, y - y0, w, h)
            if c is not None:
                px[x, y] = c


def paint_metal_pattern(style, metal, trim, lx, ly, w, h):
    """Authentic ancient metallurgical patterns: Segmentata plates, Hamata chainmail, Squamata scales, Musculata anatomy!"""
    if style == "segmentata":
        # Overlapping horizontal steel lames + brass rivets & vertical central clasp
        band = ly % 6
        if band == 0:
            return shade(metal, -42)  # Plate overlap shadow
        if band == 1:
            return shade(metal, 22)   # Highlight edge
        if abs(lx - w // 2) <= 1 and (ly % 6 in (2, 3)):
            return shade(trim, 18)    # Brass tie-hook / buckle!
        return shade(metal, random.randint(-5, 5))
    elif style == "hamata":
        # Interlocking chainmail rings + shoulder bronze doubler trim at top
        if ly < 4:
            return shade(trim, 12 if ly == 1 else -8)
        ring = ((lx + (ly // 2) * 2) % 4 == 0) or (ly % 2 == 0 and lx % 2 == 0)
        return shade(metal, 18 if ring else -24)
    elif style in ("squamata", "cataphract"):
        # Overlapping ancient bronze/steel fish scales!
        row = ly // 4
        sx = (lx + (2 if row % 2 else 0)) % 4
        sy = ly % 4
        if sy == 3 or (sy == 2 and sx in (0, 3)):
            return shade(metal, -38)
        if sy == 0 and sx in (1, 2):
            return shade(trim, 22)
        return shade(metal, 8 if sy == 1 else -4)
    elif style in ("musculata", "hoplite", "punic", "praetorian"):
        # Anatomical sculpted muscle cuirass (pectorals, sternum, abs, imperial emblem!)
        cx = lx - (w / 2.0)
        # Sculpted pectorals
        if 4 <= ly <= 10 and 1.5 <= abs(cx) <= 6.0:
            pec_bump = 24 if ly < 7 else (-22 if ly == 10 else 8)
            return shade(metal, pec_bump)
        # Central golden eagle / emblem on chest
        if 6 <= ly <= 12 and abs(cx) < 2.2:
            return shade(trim, 24)
        # Abdominal ridges
        if 12 <= ly <= 20 and abs(cx) <= 4.5:
            ridge = -24 if (ly % 4 == 0 or abs(cx) < 0.7) else 14
            return shade(metal, ridge)
        if ly in (0, 1, h - 2, h - 1):
            return shade(trim, 15)
        return shade(metal, random.randint(-5, 5))
    elif style == "egyptian":
        # Broad jeweled Wesekh golden collar + royal sun-disk rows
        if ly < 9:
            ring = (ly % 3 == 0)
            return shade(trim if ring else metal, 18 if (lx % 3 == 0) else -10)
        if ly % 5 == 0:
            return shade(trim, 20)
        return shade(metal, random.randint(-6, 6))
    elif style == "berserker":
        # Rugged bear/wolf pelt fur texture + iron boss studs
        fur = int(math.sin(lx * 1.1 + ly * 0.7) * 14) + random.randint(-10, 10)
        if ly in (4, 12) and lx % 5 == 2:
            return shade(trim, 22)  # Iron rivet stud
        return shade(metal, fur)
    elif style == "celtic":
        # La-Tene bronze spiral motifs + torc collar
        if ly in (1, 2):
            return shade(trim, 24)  # Golden Celtic Torc necklace!
        swirl = math.sin(lx * 0.65) * math.cos(ly * 0.65)
        return shade(trim if swirl > 0.65 else metal, int(swirl * 18))
    else:  # murmillo gladiator
        # Diagonal leather balteus strap + heavy bronze manica ribs
        if abs(lx - ly) <= 2:
            return shade((112, 62, 34), 10)
        if ly % 4 == 0:
            return shade(trim, 18)
        return shade(metal, random.randint(-7, 7))


def generate_hd_equipment_atlas(set_id, style, metal, trim, default_dye):
    """
    Creates 128x64 HD humanoid & humanoid_leggings sheets:
      - `<set_id>.png` (opaque gleaming metal / visor / greaves / belt)
      - `<set_id>_dye.png` (grayscale 200-255 dyeable tunic, crest plume, cape & Pteruges!)
    Minecraft Humanoid Armor Atlas UV layout (scaled 2x to 128x64):
      - Head (Helmet):       x=[0..64),   y=[0..32)   (Front face is x=[16..32), y=[16..32))
      - Hat/Crest Overlay:   x=[64..128), y=[0..32)   (Front crest x=[80..96), Top x=[80..96, y=0..16))
      - Boots/Lower Legs:    x=[0..32),   y=[32..64)  (Front shin x=[8..16), y=[40..64))
      - Body/Torso:          x=[32..80),  y=[32..64)  (Front chest x=[40..56), Back x=[64..80), y=[40..64))
      - Arms/Pauldrons:      x=[80..112), y=[32..64)  (Upper sleeves/pauldrons y=[40..54), wrists y=[54..64))
    """
    # --- LAYER 1: HUMANOID (Helmet, Chestplate, Boots) ---
    m_img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    d_img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    mpx, dpx = m_img.load(), d_img.load()

    # 1) HELMET BOWL (x=0..64, y=0..32)
    def helm_fn(lx, ly, w, h):
        # Leave top-left/top-right corners of UV unused (0..16,0..16 and 48..64,0..16)
        if ly < 16 and (lx < 16 or lx >= 48):
            return None
        # Front face (x=16..32, y=16..32): carve authentic open face / Corinthian T-visor / Murmillo grille!
        if 16 <= lx < 32 and 16 <= ly < 32:
            fx, fy = lx - 16, ly - 16
            if fy < 5:
                return shade(trim if fy == 4 else metal, 16)  # Brow ridge
            if style == "murmillo":
                # Perforated Gladiator visor grille!
                if 5 <= fy <= 13 and 2 <= fx <= 13 and (fx % 2 == 0 and fy % 2 == 0):
                    return (22, 18, 16, 255)
                return shade(metal, 10 if fx in (1, 14) else -4)
            elif style == "hoplite":
                # Iconic Corinthian T-shaped visor with central nasal guard!
                if (6 <= fy <= 8 and 2 <= fx <= 13 and not (7 <= fx <= 8)) or (fy >= 9 and 6 <= fx <= 9):
                    return None  # Open eye & mouth slit
                return shade(metal, 12 if fx in (7, 8) else 0)
            elif style == "egyptian":
                # Open face framed by golden royal cobra & Nemes side lappets
                if 6 <= fy <= 14 and 3 <= fx <= 12:
                    return None
                return shade(trim if fy % 2 == 0 else metal, 14)
            else:
                # Roman Galea / Celtic / Praetorian cheek guards + open face!
                if 5 <= fy <= 14 and 4 <= fx <= 11:
                    return None  # Visible player face!
                if fy >= 12 and (fx < 3 or fx > 12):
                    return shade(trim, 10)  # Cheek guard hinges
                return shade(metal, 8)
        # Sides, back & top of helmet
        if ly == 16 or ly == 30:
            return shade(trim, 16)
        return shade(metal, 12 if ly < 16 else random.randint(-6, 6))

    fill_rect(mpx, 0, 0, 64, 32, helm_fn)

    # 2) HELMET CREST / PLUME / HORNS / NEMES STRIPES on HAT OVERLAY (x=64..128, y=0..32) — DYEABLE!
    def crest_dye_fn(lx, ly, w, h):
        # Top of helmet crest (x=80..96 -> lx=16..32, ly=0..16): bold central horsehair plume!
        if 16 <= lx < 32 and 0 <= ly < 16:
            fx = lx - 16
            if style == "musculata":
                # Transverse Centurion Crest!
                if 5 <= ly <= 10:
                    return shade((238, 238, 238), 12 if fx % 2 == 0 else -12)
            elif style == "egyptian":
                # Striped Royal Nemes stripes (alternating dyeable blue/color stripes!)
                if ly % 4 in (0, 1):
                    return shade((235, 235, 235), 10)
            else:
                # Longitudinal Galea / Corinthian / Praetorian / Gladiator horsehair plume!
                if 6 <= fx <= 9:
                    return shade((240, 240, 240), 14 if ly % 2 == 0 else -14)
        # Front crest / brow plume (lx=16..32, ly=16..22)
        if 16 <= lx < 32 and 16 <= ly < 21:
            fx = lx - 16
            if 6 <= fx <= 9 or style == "musculata":
                return shade((242, 242, 242), 10)
        # Back flowing horsehair tail (lx=48..64, ly=16..30)
        if 48 <= lx < 64 and 16 <= ly < 30:
            bx = lx - 48
            if 6 <= bx <= 9 or style == "egyptian":
                return shade((226, 226, 226), 12 if ly % 2 == 0 else -12)
        return None

    fill_rect(dpx, 64, 0, 64, 32, crest_dye_fn)

    # Celtic Horns / Laurel Crown metal accents on hat overlay!
    if style == "celtic":
        fill_rect(mpx, 64 + 16, 16, 3, 6, lambda lx, ly, w, h: shade(trim, 20))
        fill_rect(mpx, 64 + 29, 16, 3, 6, lambda lx, ly, w, h: shade(trim, 20))

    # 3) CHESTPLATE TORSO (x=32..80, y=32..64)
    # Dyeable under-tunic + imperial back cape on d_img, gleaming armor cuirass on m_img!
    fill_rect(dpx, 32, 40, 48, 24, lambda lx, ly, w, h: shade((222, 222, 222), 10 if (lx + ly) % 3 == 0 else -8))
    fill_rect(mpx, 32, 40, 48, 22, lambda lx, ly, w, h: None if (ly >= 18 and 32 <= lx < 48) else paint_metal_pattern(style, metal, trim, lx, ly, w, h))
    # Golden Imperial Belt (Cingulum) at waist of chestplate
    fill_rect(mpx, 32, 58, 48, 4, lambda lx, ly, w, h: shade(trim, 20 if lx % 4 == 1 else -10))

    # 4) ARMS / PAULDRONS + DYEABLE TUNIC SLEEVES (x=80..112, y=32..64)
    fill_rect(dpx, 80, 40, 32, 22, lambda lx, ly, w, h: shade((224, 224, 224), 8 if ly % 2 == 0 else -10))
    # Layered Roman shoulder pauldrons (top half of sleeves) + bronze wrist vambraces (bottom)!
    fill_rect(mpx, 80, 40, 32, 11, lambda lx, ly, w, h: paint_metal_pattern(style, metal, trim, lx, ly, w, h))
    fill_rect(mpx, 80, 56, 32, 6, lambda lx, ly, w, h: shade(trim if ly == 0 else metal, 10))

    # 5) BOOTS / CALIGAE SANDALS & BRONZE GREAVES (x=0..32, y=32..64)
    def boots_fn(lx, ly, w, h):
        if ly < 12:
            return None  # Leave upper leg clear for leggings!
        if ly == 12:
            return shade(trim, 18)  # Knee greave rim
        if 13 <= ly <= 18:
            # Laced Roman Caligae straps or bronze shin greaves!
            return shade(metal, 14 if (lx % 4 in (1, 2)) else -18)
        # Hobnailed leather sole & toe cap
        return shade((88, 52, 30), 14 if ly == 22 else -10)

    fill_rect(mpx, 0, 40, 32, 24, boots_fn)
    # Dyeable leg wraps under Caligae straps
    fill_rect(dpx, 0, 52, 32, 10, lambda lx, ly, w, h: shade((215, 215, 215), 8 if ly % 2 == 0 else -8))

    save_img(ASSETS / f"textures/entity/equipment/humanoid/{set_id}.png", m_img)
    save_img(ASSETS / f"textures/entity/equipment/humanoid/{set_id}_dye.png", d_img)

    # --- LAYER 2: HUMANOID LEGGINGS (Tunic + Pteruges Battle Skirt + Belt) ---
    lm_img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    ld_img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    lmpx, ldpx = lm_img.load(), ld_img.load()

    # Dyeable Roman Tunic / Celtic Braccae / Egyptian Shendyt across waist & upper legs!
    fill_rect(ldpx, 32, 48, 48, 16, lambda lx, ly, w, h: shade((232, 232, 232), 10 if lx % 3 == 0 else -8))
    fill_rect(ldpx, 0, 40, 32, 20, lambda lx, ly, w, h: shade((228, 228, 228), 14 if (style == "celtic" and (lx // 3 + ly // 3) % 2 == 0) else -6))

    # Metal Cingulum Waist Belt + Hanging Leather/Bronze Pteruges Strips!
    fill_rect(lmpx, 32, 50, 48, 5, lambda lx, ly, w, h: shade(trim if ly in (0, 4) else (106, 62, 34), 16 if lx % 4 == 0 else -8))
    fill_rect(lmpx, 0, 40, 32, 13, lambda lx, ly, w, h: (
        shade(trim if ly == 12 else (118, 72, 38), 14 if lx % 4 == 1 else -14)
        if (lx % 4 != 0) else None  # Gaps show dyeable tunic beneath!
    ))

    save_img(ASSETS / f"textures/entity/equipment/humanoid_leggings/{set_id}.png", lm_img)
    save_img(ASSETS / f"textures/entity/equipment/humanoid_leggings/{set_id}_dye.png", ld_img)

    # --- 1.21.4 EQUIPMENT ASSET JSON (DYEABLE LAYER + UN-TINTED METALLIC LAYER!) ---
    def_dye_int = rgb_to_signed_int(default_dye)
    write_json(ASSETS / f"equipment/{set_id}.json", {
        "layers": {
            "humanoid": [
                {"dyeable": {"color_when_undyed": def_dye_int}, "texture": f"imperium:{set_id}_dye"},
                {"texture": f"imperium:{set_id}"}
            ],
            "humanoid_leggings": [
                {"dyeable": {"color_when_undyed": def_dye_int}, "texture": f"imperium:{set_id}_dye"},
                {"texture": f"imperium:{set_id}"}
            ]
        }
    })


# ---------------------------------------------------------------------------
# 2. 32x32 HD LAYERED DYEABLE + METALLIC ITEM ICONS + LABPBR 1.3 + 11 TRIMS!
# ---------------------------------------------------------------------------
def save_labpbr_pair(base_path: Path, albedo: Image.Image, sm=215, f0=235):
    save_img(base_path, albedo)
    w, h = albedo.size
    apx = albedo.load()
    n_img = Image.new("RGBA", (w, h))
    s_img = Image.new("RGBA", (w, h))
    npx, spx = n_img.load(), s_img.load()

    hmap = [[0.0 if apx[x, y][3] < 16 else (0.25 + 0.75 * (0.3 * apx[x, y][0] + 0.59 * apx[x, y][1] + 0.11 * apx[x, y][2]) / 255.0)
             for x in range(w)] for y in range(h)]
    for y in range(h):
        for x in range(w):
            if apx[x, y][3] < 16:
                npx[x, y] = (128, 128, 255, 1)
                spx[x, y] = (0, 0, 0, 255)
                continue
            dx = (hmap[y][(x - 1) % w] - hmap[y][(x + 1) % w]) * 2.5
            dy = (hmap[(y - 1) % h][x] - hmap[(y + 1) % h][x]) * 2.5
            inv = 1.0 / math.sqrt(dx * dx + dy * dy + 1.0)
            npx[x, y] = (clamp((dx * inv * 0.5 + 0.5) * 255), clamp((dy * inv * 0.5 + 0.5) * 255), 240, clamp(hmap[y][x] * 254 + 1, 1, 255))
            spx[x, y] = (sm, f0, 8, 255)
    save_img(base_path.with_name(f"{base_path.stem}_n.png"), n_img)
    save_img(base_path.with_name(f"{base_path.stem}_s.png"), s_img)


def draw_ancient_armor_item_pair(slot, style, metal, trim):
    """Returns (dye_layer_32x32, metal_layer_32x32) with rich ancient silhouettes!"""
    dye = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    met = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    dpx, mpx = dye.load(), met.load()

    if slot == "helmet":
        # Dyeable horsehair crest / plume / Nemes stripes on layer0
        for y in range(2, 11):
            for x in range(7, 25):
                if style == "musculata":
                    if 4 <= y <= 9:
                        dpx[x, y] = shade((238, 238, 238), 14 if x % 2 == 0 else -12)
                elif style == "egyptian":
                    if 5 <= y <= 10 and (y % 2 == 0):
                        dpx[x, y] = shade((236, 236, 236), 10)
                else:
                    arc = ((x - 15.5) ** 2) / 64.0 + ((y - 9.0) ** 2) / 48.0
                    if arc <= 1.0 and y <= 9:
                        dpx[x, y] = shade((240, 240, 240), 16 if (x + y) % 3 == 0 else -12)
        # Sculpted metallic helmet bowl + cheek guards / visor / horns on layer1
        for y in range(9, 27):
            for x in range(6, 26):
                # Face cutout
                if y >= 17 and 11 <= x <= 20:
                    if style == "murmillo" and (x % 2 == 0 or y % 2 == 0):
                        mpx[x, y] = shade(metal, -20)
                    elif style == "hoplite" and x in (15, 16) and y <= 23:
                        mpx[x, y] = shade(trim, 12)  # Nasal guard!
                    continue
                if y == 9 and (x < 9 or x > 22):
                    continue
                if y == 10 and (x < 7 or x > 24):
                    continue
                is_rim = (y in (15, 16) or x in (6, 25) or y == 26)
                mpx[x, y] = shade(trim if is_rim else metal, 18 if x < 14 else -12)
        if style == "celtic":
            for i in range(6):
                mpx[5 - i // 2, 10 - i] = shade(trim, 22)
                mpx[26 + i // 2, 10 - i] = shade(trim, 22)

    elif slot == "chestplate":
        # Dyeable Roman tunic sleeves + hem on layer0
        for y in range(6, 29):
            for x in range(3, 29):
                if y < 10 and 12 <= x <= 19:
                    continue
                if y > 16 and (x < 8 or x > 23):
                    continue
                dpx[x, y] = shade((228, 228, 228), 10 if x < 15 else -12)
        # Sculpted metallic cuirass & shoulder pauldrons on layer1
        for y in range(5, 26):
            for x in range(5, 27):
                if y < 9 and 12 <= x <= 19:
                    continue
                if y > 14 and (x < 8 or x > 23):
                    continue
                mpx[x, y] = paint_metal_pattern(style, metal, trim, x - 5, y - 5, 22, 21)

    elif slot == "leggings":
        # Dyeable tunic under-skirt on layer0
        for y in range(6, 28):
            for x in range(8, 24):
                if y > 16 and x in (15, 16):
                    continue
                dpx[x, y] = shade((232, 232, 232), 10 if x < 16 else -10)
        # Belt + leather/bronze Pteruges battle strips on layer1
        for y in range(5, 20):
            for x in range(7, 25):
                if y <= 8:
                    mpx[x, y] = shade(trim if y in (5, 8) else metal, 14 if x % 3 == 0 else -8)
                elif x % 3 != 0:
                    mpx[x, y] = shade(trim if y == 19 else (120, 74, 40), 12 if x < 16 else -10)

    elif slot == "boots":
        # Dyeable ankle wrap on layer0
        for y in range(13, 25):
            for x in range(6, 26):
                if 14 <= x <= 17:
                    continue
                dpx[x, y] = shade((226, 226, 226), 8)
        # Laced Caligae & bronze shin greaves on layer1
        for y in range(12, 29):
            for x in range(5, 27):
                if 14 <= x <= 17:
                    continue
                if y in (12, 13):
                    mpx[x, y] = shade(trim, 16)
                elif y >= 24:
                    mpx[x, y] = shade((92, 54, 30), 10 if y == 24 else -14)
                elif y % 3 != 0:
                    mpx[x, y] = shade(metal, 14 if x < 14 else -10)

    return dye, met


def write_dyeable_trimmable_item_defs(item_id, slot, default_dye_rgb):
    """Writes base model + 11 trim models + 1.21.4 select items/<id>.json with dye tint & trim_material!"""
    def_dye_int = rgb_to_signed_int(default_dye_rgb)
    tints = [{"type": "minecraft:dye", "default": def_dye_int}]

    # Base model (layer0 = dyeable cloth, layer1 = gleaming metal)
    write_json(ASSETS / f"models/item/{item_id}.json", {
        "parent": "minecraft:item/generated",
        "textures": {
            "layer0": f"imperium:item/{item_id}_dye",
            "layer1": f"imperium:item/{item_id}"
        }
    })

    # 11 Trim material variant models
    cases = []
    for tmat in TRIM_MATERIALS:
        trim_model_id = f"imperium:item/{item_id}_{tmat}_trim"
        write_json(ASSETS / f"models/item/{item_id}_{tmat}_trim.json", {
            "parent": "minecraft:item/generated",
            "textures": {
                "layer0": f"imperium:item/{item_id}_dye",
                "layer1": f"imperium:item/{item_id}",
                "layer2": f"minecraft:trims/items/{slot}_trim_{tmat}"
            }
        })
        cases.append({
            "model": {"type": "minecraft:model", "model": trim_model_id, "tints": tints},
            "when": f"minecraft:{tmat}"
        })

    # 1.21.4 Client Item Definition selecting trim_material + applying dye tint!
    write_json(ASSETS / f"items/{item_id}.json", {
        "model": {
            "type": "minecraft:select",
            "property": "minecraft:trim_material",
            "cases": cases,
            "fallback": {
                "type": "minecraft:model",
                "model": f"imperium:item/{item_id}",
                "tints": tints
            }
        }
    })


def generate_armor_recipes(set_id, craft_mat):
    patterns = {
        "helmet": ["MMM", "M M"],
        "chestplate": ["M M", "MMM", "MMM"],
        "leggings": ["MMM", "M M", "M M"],
        "boots": ["M M", "M M"],
    }
    for slot, pat in patterns.items():
        # Include leather/wool distinction only for shared materials so recipes never collide!
        if set_id in ("lorica_segmentata", "lorica_musculata", "praetorian_guard", "sacred_band", "berserker", "parthian_cataphract", "egyptian_pharaoh"):
            # Distinct secondary Roman binder so every single set is uniquely craftable!
            sec_map = {
                "lorica_segmentata": "minecraft:red_wool",
                "lorica_musculata": "minecraft:gold_nugget",
                "praetorian_guard": "minecraft:purple_wool",
                "sacred_band": "imperium:tyrian_purple",
                "berserker": "minecraft:iron_nugget",
                "parthian_cataphract": "minecraft:gold_ingot",
                "egyptian_pharaoh": "minecraft:lapis_lazuli",
            }
            sec = sec_map[set_id]
            key = {"M": craft_mat, "S": sec}
            if slot == "helmet":
                pat = ["MSM", "M M"]
            elif slot == "chestplate":
                pat = ["M M", "MSM", "MMM"]
            elif slot == "leggings":
                pat = ["MSM", "M M", "M M"]
            else:
                pat = ["M M", "MSM"]
            write_json(DATA / f"recipe/{set_id}_{slot}.json", {
                "type": "minecraft:crafting_shaped",
                "pattern": pat,
                "key": key,
                "result": {"id": f"imperium:{set_id}_{slot}", "count": 1}
            })
        else:
            sec_map2 = {
                "lorica_hamata": "minecraft:iron_ingot",
                "lorica_squamata": "minecraft:gold_nugget",
                "gladiator_murmillo": "minecraft:leather",
                "greek_hoplite": "minecraft:blue_wool",
                "celtic_chieftain": "minecraft:cyan_wool",
            }
            sec = sec_map2[set_id]
            if slot == "helmet":
                pat = ["MSM", "M M"]
            elif slot == "chestplate":
                pat = ["M M", "MSM", "MMM"]
            elif slot == "leggings":
                pat = ["MSM", "M M", "M M"]
            else:
                pat = ["M M", "MSM"]
            write_json(DATA / f"recipe/{set_id}_{slot}.json", {
                "type": "minecraft:crafting_shaped",
                "pattern": pat,
                "key": {"M": craft_mat, "S": sec},
                "result": {"id": f"imperium:{set_id}_{slot}", "count": 1}
            })


def main():
    lang_de = json.loads((ASSETS / "lang/de_de.json").read_text(encoding="utf-8"))
    lang_en = json.loads((ASSETS / "lang/en_us.json").read_text(encoding="utf-8"))

    all_armor_ids = []
    head_ids, chest_ids, leg_ids, foot_ids = [], [], [], []
    items_dir = ASSETS / "textures/item"

    for set_id, de_p, en_p, style, metal, trim, def_dye, f0, craft_mat in ARMOR_SETS:
        generate_hd_equipment_atlas(set_id, style, metal, trim, def_dye)
        generate_armor_recipes(set_id, craft_mat)

        for s_id, s_de, s_en in SLOTS:
            item_id = f"{set_id}_{s_id}"
            full_id = f"imperium:{item_id}"
            all_armor_ids.append(full_id)
            if s_id == "helmet": head_ids.append(full_id)
            elif s_id == "chestplate": chest_ids.append(full_id)
            elif s_id == "leggings": leg_ids.append(full_id)
            elif s_id == "boots": foot_ids.append(full_id)

            lang_de[f"item.imperium.{item_id}"] = f"{de_p}-{s_de}"
            lang_en[f"item.imperium.{item_id}"] = f"{en_p} {s_en}"

            dye_im, met_im = draw_ancient_armor_item_pair(s_id, style, metal, trim)
            save_labpbr_pair(items_dir / f"{item_id}_dye.png", dye_im, sm=75, f0=12)
            save_labpbr_pair(items_dir / f"{item_id}.png", met_im, sm=226, f0=f0)
            write_dyeable_trimmable_item_defs(item_id, s_id, def_dye)

    # Upgrade Corona Aurea to HD Dyeable (imperial silk ribbon) + Trimmable!
    generate_hd_equipment_atlas("corona_aurea", "musculata", (248, 206, 56), (255, 236, 128), (186, 26, 32))
    ca_dye, ca_met = draw_ancient_armor_item_pair("helmet", "musculata", (248, 206, 56), (255, 236, 128))
    save_labpbr_pair(items_dir / "corona_aurea_dye.png", ca_dye, sm=90, f0=14)
    save_labpbr_pair(items_dir / "corona_aurea.png", ca_met, sm=244, f0=255)
    write_dyeable_trimmable_item_defs("corona_aurea", "helmet", (186, 26, 32))
    all_armor_ids.append("imperium:corona_aurea")
    head_ids.append("imperium:corona_aurea")

    # Official Minecraft Tags: DYEABLE + TRIMMABLE_ARMOR + SLOT ARMOR TAGS!
    write_json(MC_TAGS / "dyeable.json", {"replace": False, "values": all_armor_ids})
    write_json(MC_TAGS / "trimmable_armor.json", {"replace": False, "values": all_armor_ids})
    write_json(MC_TAGS / "head_armor.json", {"replace": False, "values": head_ids})
    write_json(MC_TAGS / "chest_armor.json", {"replace": False, "values": chest_ids})
    write_json(MC_TAGS / "leg_armor.json", {"replace": False, "values": leg_ids})
    write_json(MC_TAGS / "foot_armor.json", {"replace": False, "values": foot_ids})

    write_json(ASSETS / "lang/de_de.json", lang_de)
    write_json(ASSETS / "lang/en_us.json", lang_en)

    print(f"SUCCESS v1.3.0 ARMORY: Generated 12 HD Ancient Armor Sets + Corona Aurea ({len(all_armor_ids)} dyeable & 11-trim-material pieces, 128x64 HD UV sheets, 539 trim models, recipes & Minecraft tags)!")


if __name__ == "__main__":
    main()
