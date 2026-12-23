#!/usr/bin/env python3
"""
IMPERIUM: AETERNUM v1.1.0 — AAA 32x HD Asset, LabPBR 1.3 Iris Shader,
Multi-Segment 3D GeckoLib Model & Custom 3D Block/Item Model Generator.

Upgrades in v1.1.0:
1. 32x32 HD Albedo textures for ALL blocks & items (4x pixel density, rich shading & highlights).
2. Full Iris / OptiFine LabPBR 1.3 Material Pipeline for EVERY block & item texture:
   - `<name>_n.png`: Tangent-Space Normal Map (R=dX, G=dY) + Ambient Occlusion (B) + Parallax Heightmap (A).
   - `<name>_s.png`: Perceptual Smoothness (R) + Metalness/F0 Reflectance (G, e.g. 230 Iron, 240 Bronze, 255 Gold)
     + Porosity/Subsurface (B) + LabPBR Emission (A: 255 = no emission; 1..254 = glowing embers/portal/runes).
3. Overhauled High-Detail 3D GeckoLib Models + `_glowmask.png` Emissive Layers (`AutoGlowingGeoLayer`):
   - `war_elephant.geo.json`: 34+ sculpted 3D cubes, 3-segment articulated trunk, curved multi-part ivory tusks
     with bronze rings, leg greaves, Punic banners, crenallated Howdah tower + 2 blazing corner torches!
   - `primus_palus.geo.json`: 28+ sculpted 3D cubes, multi-tiered Galea crest plume, layered Pauldrons,
     Pteruges leather skirt, 3D curved Scutum with golden eagle wings & boss, segmented glowing golden Gladius!
4. Custom 3D Voxel JSON Models for `scutum` (curved 3D shield with central boss), `roman_brazier` (tripod fire bowl),
   and `amphora_block` (sculpted ceramic vessel with handles), plus `translucent` render layer support for `antiquitas_portal`.
"""

import json
import math
import random
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path("/home/antigravity/imperium-aeternum")
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/imperium"
DATA = RES / "data/imperium"
KEY_ART = Path("/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/679ddc6f-a89e-4575-b868-991d81485d42/imperium_romanum_key_art_1797980093004.jpg")

random.seed(44)


def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


def save_img(path: Path, img: Image.Image):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "PNG")


def clamp(v, lo=0, hi=255):
    return max(lo, min(hi, int(round(v))))


def shade(rgb, delta, alpha=255):
    return (clamp(rgb[0] + delta), clamp(rgb[1] + delta), clamp(rgb[2] + delta), alpha)


# ---------------------------------------------------------------------------
# LABPBR 1.3 GENERATOR (_n.png & _s.png for Iris Shaders)
# ---------------------------------------------------------------------------
def save_with_labpbr(base_path: Path, albedo: Image.Image, height_grid=None,
                     smoothness=70, f0=10, porosity=40, emissive_fn=None, metal_mask_fn=None, normal_strength=2.4):
    """
    Saves `<name>.png`, `<name>_n.png`, and `<name>_s.png` matching LabPBR 1.3 for Iris Shaders.
    - `_n.png`: R = Normal X, G = Normal Y, B = Ambient Occlusion, A = Height (1..255, never 0!)
    - `_s.png`: R = Perceptual Smoothness, G = F0 / Metal ID (230=Iron, 238=Bronze, 255=Gold),
                B = Porosity (0..64), A = Emissive (255 = NO emission in LabPBR 1.3! 1..254 = emission strength)
    """
    save_img(base_path, albedo)
    w, h = albedo.size
    apx = albedo.load()

    # Build height map (0.0 .. 1.0) from explicit grid or luminance + alpha
    hmap = [[0.5 for _ in range(w)] for _ in range(h)]
    for y in range(h):
        for x in range(w):
            r, g, b, a = apx[x, y]
            if a < 16:
                hmap[y][x] = 0.0
            elif height_grid is not None:
                hmap[y][x] = max(0.05, min(1.0, height_grid[y][x]))
            else:
                lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
                hmap[y][x] = max(0.08, min(1.0, 0.25 + 0.75 * lum))

    n_img = Image.new("RGBA", (w, h))
    s_img = Image.new("RGBA", (w, h))
    npx = n_img.load()
    spx = s_img.load()

    for y in range(h):
        for x in range(w):
            r, g, b, a = apx[x, y]
            if a < 16:
                npx[x, y] = (128, 128, 255, 1)
                spx[x, y] = (0, 0, 0, 255)
                continue

            hl = hmap[y][(x - 1) % w]
            hr = hmap[y][(x + 1) % w]
            hu = hmap[(y - 1) % h][x]
            hd = hmap[(y + 1) % h][x]

            dx = (hl - hr) * normal_strength
            dy = (hu - hd) * normal_strength
            nz = 1.0
            inv_len = 1.0 / math.sqrt(dx * dx + dy * dy + nz * nz)
            nx = clamp((dx * inv_len * 0.5 + 0.5) * 255)
            ny = clamp((dy * inv_len * 0.5 + 0.5) * 255)

            # Ambient occlusion from local cavity
            avg_nb = (hl + hr + hu + hd) * 0.25
            cavity = hmap[y][x] - avg_nb
            ao = clamp(242 + cavity * 140, 145, 255)
            height_byte = clamp(hmap[y][x] * 254 + 1, 1, 255)
            npx[x, y] = (nx, ny, ao, height_byte)

            sm = smoothness
            f0_val = f0
            por = porosity
            if metal_mask_fn is not None:
                m_res = metal_mask_fn(x, y, r, g, b)
                if m_res is not None:
                    sm, f0_val, por = m_res

            em_alpha = 255  # 255 = NO emission in LabPBR 1.3
            if emissive_fn is not None:
                em = emissive_fn(x, y, r, g, b)
                if em > 0:
                    em_alpha = clamp(em, 1, 254)

            spx[x, y] = (clamp(sm), clamp(f0_val), clamp(por), em_alpha)

    stem = base_path.stem
    save_img(base_path.with_name(f"{stem}_n.png"), n_img)
    save_img(base_path.with_name(f"{stem}_s.png"), s_img)


# ---------------------------------------------------------------------------
# 1. MOD ICON (from Nano Banana Key-Art)
# ---------------------------------------------------------------------------
def generate_mod_icon():
    if KEY_ART.exists():
        im = Image.open(KEY_ART).convert("RGBA")
        w, h = im.size
        s = min(w, h)
        im = im.crop(((w - s) // 2, (h - s) // 2, (w + s) // 2, (h + s) // 2)).resize((256, 256), Image.Resampling.LANCZOS)
        draw = ImageDraw.Draw(im)
        for i in range(6):
            draw.rectangle([i, i, 255 - i, 255 - i], outline=(228, 182, 68, 255))
        save_img(ASSETS / "icon.png", im)


# ---------------------------------------------------------------------------
# 2. 32x32 HD BLOCK TEXTURES + LABPBR 1.3 NORMAL/SPECULAR MAPS
# ---------------------------------------------------------------------------
def make_hd_stone(base, noise=9, strata=False, bricks=False, polished=False, veins=None):
    S = 32
    img = Image.new("RGBA", (S, S))
    px = img.load()
    hgrid = [[0.72 for _ in range(S)] for _ in range(S)]
    for y in range(S):
        wave = int(math.sin(y * 0.45) * 9 + math.cos(y * 0.2) * 4) if strata else 0
        for x in range(S):
            d = random.randint(-noise, noise) + wave
            h_val = 0.72 + d / 180.0
            c = shade(base, d)
            if polished and (x in (0, S - 1) or y in (0, S - 1)):
                bevel = 16 if (x == 0 or y == 0) else -18
                c = shade(base, bevel)
                h_val = 0.85 if bevel > 0 else 0.45
            if bricks:
                row = y // 16
                x_off = 0 if row % 2 == 0 else 16
                mortar = (y % 16 in (0, 1)) or ((x + x_off) % 32 in (0, 1))
                highlight = (y % 16 == 2) or ((x + x_off) % 32 == 2)
                if mortar:
                    c = shade(base, -42)
                    h_val = 0.22
                elif highlight:
                    c = shade(base, 18)
                    h_val = 0.88
            if veins:
                v = math.sin(x * 0.31 + y * 0.27 + math.sin(y * 0.22) * 1.8)
                if abs(v) < 0.13:
                    c = shade(veins, random.randint(-8, 12))
                    h_val = 0.82
            px[x, y] = c
            hgrid[y][x] = h_val
    return img, hgrid


def generate_block_textures():
    bdir = ASSETS / "textures/block"
    S = 32

    # Travertine & Marble family
    im, hg = make_hd_stone((222, 206, 176), 8, strata=True)
    save_with_labpbr(bdir / "travertine.png", im, hg, smoothness=68, f0=12, porosity=45)

    im, hg = make_hd_stone((234, 222, 196), 4, polished=True)
    save_with_labpbr(bdir / "polished_travertine.png", im, hg, smoothness=178, f0=18, porosity=12)

    im, hg = make_hd_stone((218, 200, 170), 7, bricks=True)
    save_with_labpbr(bdir / "travertine_bricks.png", im, hg, smoothness=82, f0=14, porosity=35)

    im, hg = make_hd_stone((244, 243, 240), 3, polished=True, veins=(176, 184, 198))
    save_with_labpbr(bdir / "carrara_marble.png", im, hg, smoothness=210, f0=22, porosity=6)

    # Arena Sand (rippled dunes)
    sand = Image.new("RGBA", (S, S))
    spx = sand.load()
    shg = [[0.5 for _ in range(S)] for _ in range(S)]
    for y in range(S):
        for x in range(S):
            ripple = math.sin(y * 0.55 + math.sin(x * 0.25) * 1.4) * 11
            spx[x, y] = shade((218, 186, 124), ripple + random.randint(-6, 6))
            shg[y][x] = 0.55 + ripple / 55.0
    save_with_labpbr(bdir / "arena_sand.png", sand, shg, smoothness=22, f0=6, porosity=60)

    # Orichalcum Ore (volcanic basalt + glowing golden-bronze veins for Iris!)
    im, hg = make_hd_stone((52, 48, 56), 9, veins=(246, 182, 54))
    save_with_labpbr(
        bdir / "orichalcum_ore.png", im, hg, smoothness=55, f0=10, porosity=30,
        emissive_fn=lambda x, y, r, g, b: 170 if r > 150 else 0,
        metal_mask_fn=lambda x, y, r, g, b: (215, 244, 0) if r > 150 else None
    )

    # Orichalcum Block (burnished imperial gold-bronze metal)
    im, hg = make_hd_stone((228, 168, 52), 6, polished=True, bricks=True)
    save_with_labpbr(bdir / "orichalcum_block.png", im, hg, smoothness=228, f0=248, porosity=0)

    # Fluted Roman Pillar (32x32 deep carved flutes!)
    side = Image.new("RGBA", (S, S))
    spx = side.load()
    phg = [[0.7 for _ in range(S)] for _ in range(S)]
    for y in range(S):
        for x in range(S):
            if y in (0, 1, 2, S - 3, S - 2, S - 1):
                molding = 18 if y in (0, S - 3) else (-20 if y in (2, S - 1) else 6)
                spx[x, y] = shade((234, 220, 190), molding)
                phg[y][x] = 0.90 if molding > 0 else 0.55
            else:
                flute_phase = math.cos((x % 8) / 8.0 * math.pi * 2)
                d = int(flute_phase * 22) + random.randint(-3, 3)
                spx[x, y] = shade((226, 212, 182), d)
                phg[y][x] = 0.62 + flute_phase * 0.30
    save_with_labpbr(bdir / "roman_pillar.png", side, phg, smoothness=150, f0=16, porosity=18, normal_strength=3.2)

    top = Image.new("RGBA", (S, S))
    tpx = top.load()
    thg = [[0.7 for _ in range(S)] for _ in range(S)]
    for y in range(S):
        for x in range(S):
            dist = math.hypot(x - 15.5, y - 15.5)
            ring = math.sin(dist * 0.9) * 14
            tpx[x, y] = shade((230, 216, 186), ring + random.randint(-3, 3))
            thg[y][x] = 0.68 + ring / 60.0
    save_with_labpbr(bdir / "roman_pillar_top.png", top, thg, smoothness=150, f0=16, porosity=18)

    # Terracotta Roof Tiles (Tegulae & Imbrices)
    terra = Image.new("RGBA", (S, S))
    p = terra.load()
    thg = [[0.6 for _ in range(S)] for _ in range(S)]
    for y in range(S):
        for x in range(S):
            arch = math.sin((x % 8) / 8.0 * math.pi)
            lap = -24 if (y % 16 in (0, 1)) else 0
            d = int(arch * 22) - 8 + lap + random.randint(-4, 4)
            p[x, y] = shade((188, 88, 54), d)
            thg[y][x] = max(0.15, 0.45 + arch * 0.42 + (lap / 90.0))
    save_with_labpbr(bdir / "terracotta_tiles.png", terra, thg, smoothness=95, f0=14, porosity=38, normal_strength=3.0)

    # Opus Reticulatum (Roman diamond tuff stonework)
    opus = Image.new("RGBA", (S, S))
    p = opus.load()
    ohg = [[0.7 for _ in range(S)] for _ in range(S)]
    for y in range(S):
        for x in range(S):
            mortar = ((x + y) % 8 == 0) or ((x - y) % 8 == 0)
            p[x, y] = shade((176, 158, 132), -36 if mortar else random.randint(-7, 9))
            ohg[y][x] = 0.22 if mortar else 0.78
    save_with_labpbr(bdir / "opus_reticulatum.png", opus, ohg, smoothness=72, f0=12, porosity=42, normal_strength=2.8)

    # 32x32 Intricate Roman Mosaics (tesserae grid + glossy glaze + metallic gold tesserae!)
    for mname, fg, bg, acc in [
        ("roman_mosaic_eagle", (174, 30, 32), (238, 228, 204), (232, 186, 58)),
        ("roman_mosaic_wave", (34, 78, 134), (238, 232, 212), (218, 172, 58)),
        ("roman_mosaic_sun", (228, 172, 46), (232, 220, 194), (168, 34, 32)),
    ]:
        im = Image.new("RGBA", (S, S))
        p = im.load()
        mhg = [[0.78 for _ in range(S)] for _ in range(S)]
        for y in range(S):
            for x in range(S):
                grout = (x % 4 == 0) or (y % 4 == 0)
                cx, cy = x - 15.5, y - 15.5
                dist = math.hypot(cx, cy)
                angle = math.atan2(cy, cx)
                border = x < 3 or x >= S - 3 or y < 3 or y >= S - 3
                inner_frame = x in (4, 5, S - 6, S - 5) or y in (4, 5, S - 6, S - 5)

                if border:
                    base_c = fg
                elif inner_frame:
                    base_c = acc
                elif mname.endswith("eagle") and (abs(cx) + abs(cy) < 9.5 or (abs(cy) < 4 and abs(cx) < 11)):
                    base_c = acc if dist < 4.5 else fg
                elif mname.endswith("wave") and abs(dist - 9.0 - math.sin(angle * 4) * 1.5) < 3.0:
                    base_c = fg if int(angle * 4) % 2 == 0 else acc
                elif mname.endswith("sun") and (dist < 5.5 or (dist < 11.5 and int((angle + math.pi) * 6) % 2 == 0)):
                    base_c = acc if dist < 5.5 else fg
                else:
                    base_c = bg

                if grout:
                    p[x, y] = shade(base_c, -32)
                    mhg[y][x] = 0.35
                else:
                    p[x, y] = shade(base_c, random.randint(-5, 7))
                    mhg[y][x] = 0.85

        save_with_labpbr(
            bdir / f"{mname}.png", im, mhg, smoothness=196, f0=20, porosity=8,
            metal_mask_fn=lambda x, y, r, g, b: (230, 250, 0) if (r > 205 and g > 155 and b < 90) else None
        )

    # Ara Arenae (Marble + Gold Relief + Glowing Crimson Gem for Iris!)
    altar, ahg = make_hd_stone((236, 228, 214), 4, polished=True)
    ap = altar.load()
    for y in range(S):
        for x in range(S):
            if y < 4 or y >= S - 4 or x < 3 or x >= S - 3:
                ap[x, y] = shade((232, 184, 56), random.randint(-8, 10))
                ahg[y][x] = 0.92
            elif 10 <= x <= 21 and 10 <= y <= 21:
                gem = math.hypot(x - 15.5, y - 15.5) < 5.5
                if gem:
                    ap[x, y] = shade((224, 34, 42), 25 if math.hypot(x - 14, y - 14) < 2.5 else 0)
                    ahg[y][x] = 0.96
    save_with_labpbr(
        bdir / "arena_altar.png", altar, ahg, smoothness=190, f0=20, porosity=10,
        emissive_fn=lambda x, y, r, g, b: 220 if (r > 185 and g < 70) else 0,
        metal_mask_fn=lambda x, y, r, g, b: (232, 255, 0) if (r > 200 and g > 155 and b < 90) else None
    )

    # Culina Press
    culina, chg = make_hd_stone((154, 134, 106), 7, bricks=True)
    cp = culina.load()
    for y in range(8, 24):
        for x in range(8, 24):
            plank = -18 if x % 4 == 0 else random.randint(-6, 6)
            cp[x, y] = shade((114, 68, 36), plank)
            chg[y][x] = 0.65
    save_with_labpbr(bdir / "culina_press.png", culina, chg, smoothness=80, f0=12, porosity=36)

    # Roman Bronze Brazier (Emissive blazing embers + metallic bronze!)
    brazier = Image.new("RGBA", (S, S))
    bp = brazier.load()
    bhg = [[0.7 for _ in range(S)] for _ in range(S)]
    for y in range(S):
        for x in range(S):
            if y < 10:
                fire = int(math.sin(x * 0.7 + y * 0.5) * 28)
                bp[x, y] = shade((252, 146, 28), fire)
                bhg[y][x] = 0.85
            elif y < 22:
                rib = 18 if x % 6 in (1, 2) else -14
                bp[x, y] = shade((176, 122, 48), rib + random.randint(-5, 5))
                bhg[y][x] = 0.88 if rib > 0 else 0.58
            else:
                bp[x, y] = shade((74, 56, 42), random.randint(-6, 6))
                bhg[y][x] = 0.50
    save_with_labpbr(
        bdir / "roman_brazier.png", brazier, bhg, smoothness=195, f0=238, porosity=4,
        emissive_fn=lambda x, y, r, g, b: 245 if y < 10 else 0
    )

    # Roman Terracotta Amphora
    amph, amhg = make_hd_stone((184, 102, 66), 6)
    amp = amph.load()
    for y in range(S):
        for x in range(S):
            if y in (6, 7, 24, 25):
                amp[x, y] = shade((96, 48, 28), 10 if x % 4 < 2 else -12)
                amhg[y][x] = 0.86
    save_with_labpbr(bdir / "amphora_block.png", amph, amhg, smoothness=118, f0=14, porosity=32)

    # Arcus Temporis Portal (Translucent shimmering golden temporal vortex + strong Iris emission!)
    portal = Image.new("RGBA", (S, S))
    pp = portal.load()
    phg2 = [[0.5 for _ in range(S)] for _ in range(S)]
    for y in range(S):
        for x in range(S):
            cx, cy = x - 15.5, y - 15.5
            r_dist = math.hypot(cx, cy)
            swirl = math.sin(r_dist * 0.65 - math.atan2(cy, cx) * 2.0) * 34
            pp[x, y] = (clamp(240 + swirl), clamp(184 + swirl), clamp(66 + swirl * 0.6), 204)
            phg2[y][x] = 0.5 + swirl / 90.0
    save_with_labpbr(
        bdir / "antiquitas_portal.png", portal, phg2, smoothness=240, f0=45, porosity=0,
        emissive_fn=lambda x, y, r, g, b: 235
    )


# ---------------------------------------------------------------------------
# 3. 32x32 HD ITEM TEXTURES + LABPBR 1.3 METALLIC SPECULAR MAPS
# ---------------------------------------------------------------------------
def upscale_16_to_32_hd(img16: Image.Image) -> Image.Image:
    """Crisp pixel-art 2x scale + anti-jaggy bevel highlight pass for 32x32 HD clarity."""
    S = 32
    src = img16.load()
    out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    dst = out.load()
    for y in range(16):
        for x in range(16):
            c = src[x, y]
            if c[3] == 0:
                continue
            top_empty = (y == 0) or (src[x, y - 1][3] == 0)
            left_empty = (x == 0) or (src[x - 1, y][3] == 0)
            bot_empty = (y == 15) or (src[x, y + 1][3] == 0)
            right_empty = (x == 15) or (src[x + 1, y][3] == 0)

            dst[2 * x, 2 * y] = shade(c, 16 if (top_empty or left_empty) else 4, c[3])
            dst[2 * x + 1, 2 * y] = shade(c, 8 if top_empty else 0, c[3])
            dst[2 * x, 2 * y + 1] = shade(c, 6 if left_empty else -2, c[3])
            dst[2 * x + 1, 2 * y + 1] = shade(c, -16 if (bot_empty or right_empty) else -6, c[3])
    return out


def draw_sword(blade, hilt, guard, curved=False, spear=False, axe=False, trident=False):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    if spear:
        for i in range(2, 13):
            px[i, 15 - i] = shade(hilt, random.randint(-6, 6))
        for dx, dy in [(13, 2), (14, 1), (12, 2), (13, 3), (14, 2), (12, 3)]:
            px[dx, dy] = shade(blade, 18)
        return upscale_16_to_32_hd(img)
    if trident:
        for i in range(2, 12):
            px[i, 15 - i] = shade(hilt, 0)
        for dx, dy in [(11, 2), (12, 1), (13, 3), (14, 2), (12, 4), (11, 3), (12, 3), (13, 4), (14, 1)]:
            px[dx, dy] = shade(blade, 16)
        return upscale_16_to_32_hd(img)
    if axe:
        for i in range(2, 13):
            px[i, 15 - i] = shade(hilt, 0)
        for x in range(9, 15):
            for y in range(1, 7):
                if (x - 11) ** 2 + (y - 3.5) ** 2 <= 7.5:
                    px[x, y] = shade(blade, 14 if y < 3 else -10)
        return upscale_16_to_32_hd(img)
    for i in range(5, 15):
        y = 15 - i
        x = i
        if curved and i >= 10:
            y = max(1, y - 1)
        px[x, y] = shade(blade, 22)
        if x - 1 >= 0 and y + 1 < 16:
            px[x - 1, y + 1] = shade(blade, -12)
        if x + 1 < 16 and y - 1 >= 0 and i < 14:
            px[x + 1, y - 1] = shade(blade, 8)
    for dx, dy in [(4, 9), (5, 10), (6, 11), (7, 12)]:
        px[dx, dy] = shade(guard, 14)
    for dx, dy in [(3, 12), (4, 11), (2, 13)]:
        px[dx, dy] = shade(hilt, 0)
    px[1, 14] = shade(guard, 24)
    return upscale_16_to_32_hd(img)


def draw_shield(bg, trim, emblem):
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(2, 30):
        for x in range(6, 26):
            border = x in (6, 7, 24, 25) or y in (2, 3, 28, 29)
            cx, cy = abs(x - 15.5), abs(y - 15.5)
            boss = cx <= 2.5 and cy <= 2.5
            wings = (cy <= 5.5 and cx <= 7.5 and abs(cx - cy) <= 3.0) or (cx <= 1.5 and cy <= 9.5)
            curve_shade = int(math.cos((x - 15.5) / 10.0 * 1.2) * 18) - 8
            if border:
                px[x, y] = shade(trim, 12 + curve_shade // 2)
            elif boss:
                px[x, y] = shade(emblem, 26)
            elif wings:
                px[x, y] = shade(emblem, 8 + curve_shade // 2)
            else:
                px[x, y] = shade(bg, curve_shade + random.randint(-4, 4))
    return img


def draw_armor_icon(slot, primary, trim):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    if slot == "helmet":
        for y in range(4, 13):
            for x in range(3, 13):
                if y > 8 and 5 <= x <= 10:
                    continue
                px[x, y] = shade(primary, 12 if y < 6 else -8)
        for x in range(4, 12):
            px[x, 1] = shade(trim, 18)
            px[x, 2] = shade(trim, 6)
            px[x, 3] = shade(trim, -6)
    elif slot == "chestplate":
        for y in range(2, 14):
            for x in range(2, 14):
                if y < 5 and 6 <= x <= 9:
                    continue
                if y > 7 and (x < 4 or x > 11):
                    continue
                px[x, y] = shade(trim if y % 3 == 0 else primary, 10 if x < 8 else -6)
    elif slot == "leggings":
        for y in range(2, 14):
            for x in range(4, 12):
                if y > 6 and x in (7, 8):
                    continue
                px[x, y] = shade(trim if y in (2, 3) else primary, 8 if x < 8 else -6)
    elif slot == "boots":
        for y in range(6, 14):
            for x in range(2, 14):
                if x in (7, 8):
                    continue
                px[x, y] = shade(trim if y == 6 else primary, 8)
    return upscale_16_to_32_hd(img)


def draw_coin(color):
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(5, 27):
        for x in range(5, 27):
            d = math.hypot(x - 15.5, y - 15.5)
            if d <= 10.2:
                rim = 8.4 <= d <= 10.2
                emboss = d <= 5.5 and ((x + y) % 3 == 0)
                delta = 22 if (rim and x + y < 31) else (-18 if rim else (16 if emboss else 0))
                px[x, y] = shade(color, delta)
    return img


def draw_food(primary, secondary, cup=False):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    if cup:
        for y in range(3, 13):
            for x in range(5, 11):
                if y in (3, 4) and 6 <= x <= 9:
                    px[x, y] = shade(secondary, 18)
                elif y >= 10 and x in (5, 10):
                    continue
                else:
                    px[x, y] = shade(primary, 12 if x < 7 else -12)
        for x in range(4, 12):
            px[x, 13] = shade(primary, -18)
    else:
        for y in range(4, 13):
            for x in range(3, 13):
                if (x - 7.5) ** 2 + (y - 8) ** 2 <= 21:
                    px[x, y] = shade(secondary if (x + y) % 4 == 0 else primary, random.randint(-8, 10))
    return upscale_16_to_32_hd(img)


def draw_scroll_or_book(bg, accent):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(2, 14):
        for x in range(3, 13):
            if y in (2, 13) or x in (3, 12):
                px[x, y] = shade(accent, 14)
            elif y in (5, 7, 9) and 5 <= x <= 10:
                px[x, y] = shade(accent, -28)
            else:
                px[x, y] = shade(bg, random.randint(-4, 5))
    return upscale_16_to_32_hd(img)


def draw_spawn_egg(base, spots):
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(4, 29):
        for x in range(6, 26):
            rx = (x - 15.5) / (8.8 if y > 14 else 7.2)
            ry = (y - 16.5) / 11.8
            if rx * rx + ry * ry <= 1.0:
                spot = ((x // 3 * 5 + y // 3 * 3) % 7 == 0)
                hi = 18 if (x < 14 and y < 15) else (-14 if x > 18 else 0)
                px[x, y] = shade(spots if spot else base, hi)
    return img


# ---------------------------------------------------------------------------
# 4. CUSTOM 3D BLOCK & SHIELD MODELS (JSON Voxel Geometry!)
# ---------------------------------------------------------------------------
def generate_custom_3d_block_and_item_models():
    # A. 3D Roman Bronze Brazier (4 legs + sculpted bronze bowl + glowing fire core)
    brazier_3d = {
        "parent": "minecraft:block/block",
        "textures": {
            "particle": "imperium:block/roman_brazier",
            "bronze": "imperium:block/orichalcum_block",
            "fire": "imperium:block/roman_brazier",
            "base": "imperium:block/polished_travertine"
        },
        "elements": [
            {"from": [2, 0, 2], "to": [14, 2, 14], "faces": {d: {"texture": "#base"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [3, 2, 3], "to": [5, 9, 5], "faces": {d: {"texture": "#bronze"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [11, 2, 3], "to": [13, 9, 5], "faces": {d: {"texture": "#bronze"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [3, 2, 11], "to": [5, 9, 13], "faces": {d: {"texture": "#bronze"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [11, 2, 11], "to": [13, 9, 13], "faces": {d: {"texture": "#bronze"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [1, 9, 1], "to": [15, 13, 15], "faces": {d: {"texture": "#bronze"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [3, 13, 3], "to": [13, 16, 13], "faces": {d: {"texture": "#fire"} for d in ("up", "down", "north", "south", "east", "west")}}
        ]
    }
    write_json(ASSETS / "models/block/roman_brazier.json", brazier_3d)

    # B. 3D Sculpted Roman Amphora (foot, wide belly, narrow neck, flared rim & twin handles)
    amphora_3d = {
        "parent": "minecraft:block/block",
        "textures": {
            "particle": "imperium:block/amphora_block",
            "clay": "imperium:block/amphora_block",
            "trim": "imperium:block/terracotta_tiles"
        },
        "elements": [
            {"from": [6, 0, 6], "to": [10, 2, 10], "faces": {d: {"texture": "#trim"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [3, 2, 3], "to": [13, 11, 13], "faces": {d: {"texture": "#clay"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [5, 11, 5], "to": [11, 14, 11], "faces": {d: {"texture": "#clay"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [4, 14, 4], "to": [12, 16, 12], "faces": {d: {"texture": "#trim"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [1, 8, 7], "to": [3, 14, 9], "faces": {d: {"texture": "#trim"} for d in ("up", "down", "north", "south", "east", "west")}},
            {"from": [13, 8, 7], "to": [15, 14, 9], "faces": {d: {"texture": "#trim"} for d in ("up", "down", "north", "south", "east", "west")}}
        ]
    }
    write_json(ASSETS / "models/block/amphora_block.json", amphora_3d)


# ---------------------------------------------------------------------------
# 5. HIGH-DETAIL 3D GECKOLIB MODELS + `_glowmask.png` EMISSIVE LAYERS
# ---------------------------------------------------------------------------
def generate_geckolib_models():
    # --- A. OVERHAULED 3D CARTHAGINIAN WAR ELEPHANT (34+ sculpted cubes + blazing torches!) ---
    war_elephant_geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.war_elephant",
                "texture_width": 128,
                "texture_height": 128,
                "visible_bounds_width": 6,
                "visible_bounds_height": 5.5,
                "visible_bounds_offset": [0, 2.4, 0]
            },
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {
                    "name": "body", "parent": "root", "pivot": [0, 24, 0],
                    "cubes": [
                        {"origin": [-14, 16, -20], "size": [28, 22, 38], "uv": [0, 0]},
                        {"origin": [-12, 37, -16], "size": [24, 2, 30], "uv": [0, 0]},
                        # Layered Punic Crimson & Gold War Caparison Blanket + Tassels
                        {"origin": [-15, 20, -13], "size": [30, 18, 26], "uv": [0, 60]},
                        {"origin": [-15.5, 17, -12], "size": [31, 3, 24], "uv": [76, 60]},
                        # Chest armor strap & bronze medallion
                        {"origin": [-14.5, 22, -21], "size": [29, 5, 3], "uv": [92, 92]},
                        {"origin": [-4, 20, -22], "size": [8, 8, 2], "uv": [92, 92]}
                    ]
                },
                {
                    "name": "tail", "parent": "body", "pivot": [0, 31, 18],
                    "cubes": [
                        {"origin": [-1.5, 17, 18], "size": [3, 14, 3], "uv": [0, 0]}
                    ]
                },
                {
                    "name": "howdah", "parent": "body", "pivot": [0, 38, -2],
                    "cubes": [
                        # Reinforced Battle Tower Platform + Crenellated Battlements + Shields + Blazing Torches!
                        {"origin": [-13, 38, -12], "size": [26, 3, 24], "uv": [0, 102]},
                        {"origin": [-13, 41, -12], "size": [26, 11, 2], "uv": [76, 74]},
                        {"origin": [-13, 41, 10], "size": [26, 11, 2], "uv": [76, 74]},
                        {"origin": [-13, 41, -10], "size": [2, 11, 20], "uv": [88, 0]},
                        {"origin": [11, 41, -10], "size": [2, 11, 20], "uv": [88, 30]},
                        # Battlement merlons
                        {"origin": [-13, 52, -12], "size": [6, 3, 2], "uv": [0, 102]},
                        {"origin": [-3, 52, -12], "size": [6, 3, 2], "uv": [0, 102]},
                        {"origin": [7, 52, -12], "size": [6, 3, 2], "uv": [0, 102]},
                        # Side Punic shields mounted on tower
                        {"origin": [-14.2, 43, -4], "size": [1.2, 8, 8], "uv": [92, 92]},
                        {"origin": [13.0, 43, -4], "size": [1.2, 8, 8], "uv": [92, 92]},
                        # Twin Corner Braziers / War Torches (emissive glow!)
                        {"origin": [-13, 52, 9], "size": [3, 8, 3], "uv": [0, 102]},
                        {"origin": [10, 52, 9], "size": [3, 8, 3], "uv": [0, 102]},
                        {"origin": [-13.5, 59, 8.5], "size": [4, 4, 4], "uv": [112, 112]},
                        {"origin": [9.5, 59, 8.5], "size": [4, 4, 4], "uv": [112, 112]}
                    ]
                },
                {
                    "name": "head", "parent": "body", "pivot": [0, 30, -20],
                    "cubes": [
                        {"origin": [-10, 20, -34], "size": [20, 19, 16], "uv": [0, 0]},
                        # Sculpted Bronze Chamfron Forehead Plate + Crest Spike + Glowing War Eyes
                        {"origin": [-9, 25, -35.5], "size": [18, 13, 2], "uv": [92, 92]},
                        {"origin": [-1.5, 31, -38.5], "size": [3, 3, 4], "uv": [92, 92]},
                        {"origin": [-10.3, 28, -29], "size": [21, 2, 2], "uv": [112, 112]}
                    ]
                },
                {
                    "name": "trunk", "parent": "head", "pivot": [0, 23, -34],
                    "cubes": [
                        {"origin": [-4, 15, -39], "size": [8, 10, 6], "uv": [94, 106]},
                        {"origin": [-3.5, 19, -39.5], "size": [7, 2, 6.5], "uv": [92, 92]}
                    ]
                },
                {
                    "name": "trunk_mid", "parent": "trunk", "pivot": [0, 15, -36],
                    "cubes": [{"origin": [-3, 7, -39.5], "size": [6, 9, 5], "uv": [94, 106]}]
                },
                {
                    "name": "trunk_tip", "parent": "trunk_mid", "pivot": [0, 7, -37],
                    "cubes": [{"origin": [-2.5, 1, -41], "size": [5, 7, 4], "uv": [94, 106]}]
                },
                {
                    "name": "tusks", "parent": "head", "pivot": [0, 22, -33],
                    "cubes": [
                        # Base tusks + bronze tusk bands + upward curved ivory tips!
                        {"origin": [-8.5, 17, -45], "size": [3.5, 3.5, 13], "uv": [60, 106]},
                        {"origin": [5.0, 17, -45], "size": [3.5, 3.5, 13], "uv": [60, 106]},
                        {"origin": [-9.0, 16.5, -40], "size": [4.5, 4.5, 2], "uv": [92, 92]},
                        {"origin": [4.5, 16.5, -40], "size": [4.5, 4.5, 2], "uv": [92, 92]},
                        {"origin": [-8.0, 19, -52], "size": [2.8, 3.2, 8], "uv": [60, 106]},
                        {"origin": [5.2, 19, -52], "size": [2.8, 3.2, 8], "uv": [60, 106]}
                    ]
                },
                {
                    "name": "left_ear", "parent": "head", "pivot": [10, 31, -24],
                    "cubes": [{"origin": [10, 19, -26], "size": [2, 17, 13], "uv": [0, 0]}]
                },
                {
                    "name": "right_ear", "parent": "head", "pivot": [-10, 31, -24],
                    "cubes": [{"origin": [-12, 19, -26], "size": [2, 17, 13], "uv": [0, 0]}]
                },
                {
                    "name": "leg_fl", "parent": "root", "pivot": [9, 16, -13],
                    "cubes": [
                        {"origin": [5, 0, -17], "size": [8, 17, 8], "uv": [0, 0]},
                        {"origin": [4.5, 4, -17.5], "size": [9, 7, 9], "uv": [92, 92]}
                    ]
                },
                {
                    "name": "leg_fr", "parent": "root", "pivot": [-9, 16, -13],
                    "cubes": [
                        {"origin": [-13, 0, -17], "size": [8, 17, 8], "uv": [0, 0]},
                        {"origin": [-13.5, 4, -17.5], "size": [9, 7, 9], "uv": [92, 92]}
                    ]
                },
                {
                    "name": "leg_bl", "parent": "root", "pivot": [9, 16, 11],
                    "cubes": [
                        {"origin": [5, 0, 7], "size": [8, 17, 8], "uv": [0, 0]},
                        {"origin": [4.5, 4, 6.5], "size": [9, 7, 9], "uv": [92, 92]}
                    ]
                },
                {
                    "name": "leg_br", "parent": "root", "pivot": [-9, 16, 11],
                    "cubes": [
                        {"origin": [-13, 0, 7], "size": [8, 17, 8], "uv": [0, 0]},
                        {"origin": [-13.5, 4, 6.5], "size": [9, 7, 9], "uv": [92, 92]}
                    ]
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
                "animation_length": 2.4,
                "bones": {
                    "trunk": {"rotation": {"0.0": [0, 0, 0], "1.2": [-8, 0, 4], "2.4": [0, 0, 0]}},
                    "trunk_mid": {"rotation": {"0.0": [0, 0, 0], "1.2": [-12, 0, 4], "2.4": [0, 0, 0]}},
                    "trunk_tip": {"rotation": {"0.0": [0, 0, 0], "1.2": [-16, 0, 0], "2.4": [0, 0, 0]}},
                    "left_ear": {"rotation": {"0.0": [0, 0, 0], "1.2": [0, 16, 0], "2.4": [0, 0, 0]}},
                    "right_ear": {"rotation": {"0.0": [0, 0, 0], "1.2": [0, -16, 0], "2.4": [0, 0, 0]}},
                    "tail": {"rotation": {"0.0": [8, 0, -6], "1.2": [10, 0, 6], "2.4": [8, 0, -6]}}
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
                    "trunk": {"rotation": {"0.0": [-10, 0, 0], "0.6": [12, 0, 0], "1.2": [-10, 0, 0]}},
                    "trunk_mid": {"rotation": {"0.0": [-12, 0, 0], "0.6": [16, 0, 0], "1.2": [-12, 0, 0]}}
                }
            },
            "animation.war_elephant.attack": {
                "loop": False,
                "animation_length": 0.85,
                "bones": {
                    "head": {"rotation": {"0.0": [0, 0, 0], "0.35": [-30, 0, 0], "0.65": [20, 0, 0], "0.85": [0, 0, 0]}},
                    "trunk": {"rotation": {"0.0": [0, 0, 0], "0.35": [-45, 0, 0], "0.65": [30, 0, 0], "0.85": [0, 0, 0]}},
                    "trunk_mid": {"rotation": {"0.0": [0, 0, 0], "0.35": [-35, 0, 0], "0.65": [25, 0, 0], "0.85": [0, 0, 0]}}
                }
            }
        }
    }
    write_json(ASSETS / "animations/war_elephant.animation.json", war_elephant_anim)

    # War Elephant 128x128 HD Texture + 128x128 `_glowmask.png` for Iris/GeckoLib AutoGlowingGeoLayer!
    etex = Image.new("RGBA", (128, 128), (116, 112, 108, 255))
    eglow = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    ep, egp = etex.load(), eglow.load()
    for y in range(128):
        for x in range(128):
            if y >= 112 and x >= 112:
                # Blazing Howdah Torch Flame & Glowing War Eyes!
                c = shade((255, 172, 42), random.randint(-12, 15))
                ep[x, y] = c
                egp[x, y] = c
            elif 60 <= y < 100 and x < 92:
                gold_trim = (y in (60, 61, 62, 97, 98, 99) or x % 12 in (0, 1))
                c = (232, 184, 58) if gold_trim else (152, 24, 36)
                ep[x, y] = shade(c, random.randint(-7, 7))
            elif y >= 100 and x < 60:
                plank = -14 if y % 5 == 0 else random.randint(-8, 8)
                ep[x, y] = shade((128, 84, 46), plank)
            elif y >= 104 and 60 <= x < 92:
                ep[x, y] = shade((246, 240, 224), random.randint(-4, 4))
            elif y >= 90 and x >= 92:
                rivet = 20 if (x % 6 == 0 and y % 6 == 0) else random.randint(-7, 7)
                ep[x, y] = shade((208, 156, 54), rivet)
            else:
                wrinkle = int(math.sin(y * 0.65 + x * 0.15) * 9)
                ep[x, y] = shade((114, 110, 106), wrinkle + random.randint(-5, 5))
    save_img(ASSETS / "textures/entity/war_elephant.png", etex)
    save_img(ASSETS / "textures/entity/war_elephant_glowmask.png", eglow)

    # --- B. OVERHAULED 3D MAXIMUS, PRIMUS PALUS (28+ sculpted cubes + glowing golden blade!) ---
    boss_geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.primus_palus",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 3.0,
                "visible_bounds_height": 3.5,
                "visible_bounds_offset": [0, 1.6, 0]
            },
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {
                    "name": "body", "parent": "root", "pivot": [0, 14, 0],
                    "cubes": [
                        # Sculpted Lorica Musculata Cuirass + Chest Relief + Pteruges Skirt + Flowing Cape
                        {"origin": [-5, 14, -3], "size": [10, 14, 6], "uv": [16, 16]},
                        {"origin": [-4.5, 20, -3.8], "size": [9, 7, 1], "uv": [16, 16]},
                        {"origin": [-5.5, 11, -3.3], "size": [11, 4, 6.6], "uv": [16, 36]},
                        {"origin": [-5.5, 10, 3.2], "size": [11, 17, 1.2], "uv": [40, 32]}
                    ]
                },
                {
                    "name": "head", "parent": "body", "pivot": [0, 28, 0],
                    "cubes": [
                        # Galea Helmet + Cheek Guards + Visor Brow + Multi-Tiered Crimson Horsehair Crest!
                        {"origin": [-4.5, 28, -4.5], "size": [9, 9, 9], "uv": [0, 0]},
                        {"origin": [-5, 33, -5.2], "size": [10, 2, 2], "uv": [0, 0]},
                        {"origin": [-4.8, 28, -4.8], "size": [2, 5, 2], "uv": [0, 0]},
                        {"origin": [2.8, 28, -4.8], "size": [2, 5, 2], "uv": [0, 0]},
                        {"origin": [-1, 37, -3], "size": [2, 2, 7], "uv": [0, 0]},
                        {"origin": [-1.2, 38.5, -6], "size": [2.4, 5.5, 12], "uv": [34, 0]},
                        # Glowing champion eyes
                        {"origin": [-3.5, 31, -4.7], "size": [7, 1.5, 1], "uv": [52, 56]}
                    ]
                },
                {
                    "name": "right_arm", "parent": "body", "pivot": [-6, 26, 0],
                    "cubes": [
                        # Layered Shoulder Pauldron + Arm + Segmented Glowing Golden Gladius!
                        {"origin": [-11, 23, -3.5], "size": [6, 5, 7], "uv": [40, 16]},
                        {"origin": [-10, 14, -2.5], "size": [5, 12, 5], "uv": [40, 16]},
                        # Hilt, Pommel, Guard & Glowing Blade
                        {"origin": [-8.5, 13.5, -5], "size": [2, 2, 5], "uv": [0, 16]},
                        {"origin": [-9.5, 12.5, -6], "size": [4, 4, 1.5], "uv": [0, 0]},
                        {"origin": [-8.2, 13.2, -18], "size": [1.4, 2.6, 12], "uv": [0, 44]},
                        {"origin": [-7.9, 13.7, -21], "size": [0.8, 1.6, 3], "uv": [0, 44]}
                    ]
                },
                {
                    "name": "left_arm", "parent": "body", "pivot": [6, 26, 0],
                    "cubes": [
                        # Layered Shoulder Pauldron + Arm + Curved 3-Panel 3D Scutum with Umbo Boss!
                        {"origin": [5, 23, -3.5], "size": [6, 5, 7], "uv": [40, 16]},
                        {"origin": [5, 14, -2.5], "size": [5, 12, 5], "uv": [40, 16]},
                        {"origin": [9.5, 9, -4], "size": [1.5, 19, 8], "uv": [0, 20]},
                        {"origin": [8.7, 9.5, -7], "size": [1.5, 18, 3], "uv": [0, 20]},
                        {"origin": [8.7, 9.5, 4], "size": [1.5, 18, 3], "uv": [0, 20]},
                        {"origin": [10.8, 16, -2], "size": [1.6, 5, 4], "uv": [52, 56]}
                    ]
                },
                {
                    "name": "right_leg", "parent": "root", "pivot": [-2.5, 14, 0],
                    "cubes": [
                        {"origin": [-5, 0, -2.5], "size": [5, 14, 5], "uv": [0, 16]},
                        {"origin": [-5.3, 2, -3], "size": [5.6, 7, 2], "uv": [0, 0]}
                    ]
                },
                {
                    "name": "left_leg", "parent": "root", "pivot": [2.5, 14, 0],
                    "cubes": [
                        {"origin": [0, 0, -2.5], "size": [5, 14, 5], "uv": [0, 16]},
                        {"origin": [-0.3, 2, -3], "size": [5.6, 7, 2], "uv": [0, 0]}
                    ]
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
                    "right_arm": {"rotation": {"0.0": [0, 0, 0], "1.0": [-7, 0, 5], "2.0": [0, 0, 0]}},
                    "left_arm": {"rotation": {"0.0": [0, 0, 0], "1.0": [5, 0, -4], "2.0": [0, 0, 0]}}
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

    btex = Image.new("RGBA", (64, 64), (218, 172, 54, 255))
    bglow = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    bp, bgp = btex.load(), bglow.load()
    for y in range(64):
        for x in range(64):
            if y < 18 and x >= 34:
                bp[x, y] = shade((204, 24, 30), random.randint(-10, 10))  # Plume
            elif y >= 32 and x >= 40 and y < 54:
                bp[x, y] = shade((172, 22, 28), random.randint(-8, 8))  # Cape
            elif 20 <= y < 42 and x < 16:
                trim = (x in (0, 15) or y in (20, 41))
                bp[x, y] = shade((238, 192, 62) if trim else (176, 26, 30), random.randint(-6, 6))  # Scutum
            elif (y >= 44 and x < 28) or (y >= 54 and x >= 50):
                # Glowing Golden Primus Palus Gladius & Shield Umbo / Champion Eyes!
                c = shade((255, 226, 112), random.randint(-8, 12))
                bp[x, y] = c
                bgp[x, y] = c
            else:
                band = 16 if y % 4 == 0 else random.randint(-9, 9)
                bp[x, y] = shade((216, 168, 52), band)
    save_img(ASSETS / "textures/entity/primus_palus.png", btex)
    save_img(ASSETS / "textures/entity/primus_palus_glowmask.png", bglow)

    # Humanoid faction entity skins (richer anatomical shading + armor plates)
    faction_skins = {
        "roman_legionary": ((172, 28, 32), (204, 208, 216), (228, 182, 62)),
        "roman_centurion": ((192, 22, 28), (226, 182, 56), (242, 226, 184)),
        "gladiator": ((162, 112, 64), (196, 154, 76), (176, 32, 34)),
        "punic_spearman": ((124, 34, 136), (222, 182, 68), (228, 212, 180)),
        "germanic_berserker": ((102, 72, 48), (142, 108, 78), (184, 44, 38)),
        "celtic_warrior": ((38, 104, 148), (62, 130, 82), (220, 182, 74)),
        "celtic_druid": ((44, 114, 66), (232, 228, 212), (222, 190, 72)),
        "parthian_cataphract": ((192, 156, 66), (164, 36, 44), (230, 204, 122)),
        "egyptian_guardian": ((224, 182, 56), (34, 124, 168), (242, 232, 206)),
        "greek_hoplite": ((44, 88, 166), (216, 162, 54), (236, 230, 218)),
        "dacian_falxman": ((132, 56, 44), (182, 174, 158), (196, 152, 64)),
        "rebel_legionary": ((62, 24, 46), (96, 94, 104), (192, 42, 48)),
        "numidian_skirmisher": ((214, 174, 106), (160, 64, 36), (232, 220, 190)),
        "arena_lion": ((206, 152, 70), (130, 76, 30), (234, 196, 116)),
    }
    for ename, (primary, secondary, accent) in faction_skins.items():
        im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        p = im.load()
        for y in range(64):
            for x in range(64):
                if y < 16 and x < 32:
                    if 10 <= y <= 12 and x in (10, 13):
                        c = (38, 28, 24)  # Crisp eyes
                    elif y < 6:
                        c = accent
                    elif 9 <= y <= 14 and 8 <= x <= 15:
                        c = (222, 182, 146)
                    else:
                        c = secondary
                    p[x, y] = shade(c, random.randint(-5, 6))
                elif 16 <= y < 48 and x < 56:
                    plate = (y % 4 == 0)
                    bevel = 10 if (x % 4 == 0) else -6
                    p[x, y] = shade(accent if plate else primary, bevel + random.randint(-4, 4))
        save_img(ASSETS / f"textures/entity/{ename}.png", im)


# ---------------------------------------------------------------------------
# 6. EQUIPMENT, BLOCKS, ITEMS, DIMENSION & RECIPES
# ---------------------------------------------------------------------------
def generate_equipment_armor(name, primary, trim):
    for layer in ("humanoid", "humanoid_leggings"):
        img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        px = img.load()
        for y in range(32):
            for x in range(64):
                if (y < 16 and x < 32) or (y >= 16 and x < 56):
                    band = (y % 4 == 0)
                    px[x, y] = shade(trim if band else primary, random.randint(-6, 8))
        save_img(ASSETS / f"textures/entity/equipment/{layer}/{name}.png", img)

    write_json(ASSETS / f"equipment/{name}.json", {
        "layers": {
            "humanoid": [{"texture": f"imperium:{name}"}],
            "humanoid_leggings": [{"texture": f"imperium:{name}"}]
        }
    })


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
    ("roman_brazier", "Bronzene Feuerschale", "Roman Bronze Brazier", "custom_3d"),
    ("amphora_block", "Römische Amphore", "Roman Amphora", "custom_3d"),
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
                "textures": {"end": f"imperium:block/{bid}_top", "side": f"imperium:block/{bid}"}
            })
        elif btype == "cube_all":
            write_json(ASSETS / f"models/block/{bid}.json", {
                "parent": "minecraft:block/cube_all",
                "textures": {"all": f"imperium:block/{bid}"}
            })

        write_json(ASSETS / f"models/item/{bid}.json", {"parent": f"imperium:block/{bid}"})
        write_json(ASSETS / f"items/{bid}.json", {
            "model": {"type": "minecraft:model", "model": f"imperium:item/{bid}"}
        })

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

    # Material presets for LabPBR 1.3 item maps: (smoothness, f0, emissive)
    STEEL = (212, 230, 0)
    GOLD = (234, 255, 0)
    GOLD_GLOW = (242, 255, 210)
    BRONZE = (198, 238, 0)
    ORGANIC = (65, 10, 0)
    GLOW_FIRE = (220, 40, 240)

    item_specs = [
        ("gladius", "Römischer Gladius", "Roman Gladius", "handheld", STEEL, lambda: draw_sword((218, 224, 232), (118, 66, 36), (226, 180, 58))),
        ("primus_palus_gladius", "Gladius des Primus Palus", "Gladius of the Primus Palus", "handheld", GOLD_GLOW, lambda: draw_sword((250, 214, 76), (156, 24, 28), (255, 236, 132))),
        ("pilum", "Römisches Pilum (Wurfspeer)", "Roman Pilum", "handheld", STEEL, lambda: draw_sword((202, 208, 216), (132, 84, 46), (206, 162, 56), spear=True)),
        ("spatha", "Römische Spatha", "Roman Spatha", "handheld", STEEL, lambda: draw_sword((210, 216, 226), (98, 56, 34), (198, 156, 58))),
        ("hasta", "Römische Hasta", "Roman Hasta", "handheld", STEEL, lambda: draw_sword((208, 214, 222), (108, 68, 38), (216, 172, 56), spear=True)),
        ("scutum", "Römisches Scutum (Großschild)", "Roman Scutum", "generated", BRONZE, lambda: draw_shield((174, 26, 30), (226, 180, 54), (246, 212, 78))),

        ("tridens", "Tridens (Gladiatoren-Dreizack)", "Gladiator Tridens", "handheld", STEEL, lambda: draw_sword((194, 210, 220), (126, 86, 48), (202, 156, 58), trident=True)),
        ("rete", "Rete (Gladiatoren-Wurfnetz)", "Gladiator Rete (Net)", "generated", ORGANIC, lambda: draw_scroll_or_book((190, 168, 130), (120, 96, 64))),
        ("sica", "Thraex-Sica", "Thraex Sica", "handheld", STEEL, lambda: draw_sword((208, 212, 218), (112, 68, 42), (190, 150, 56), curved=True)),

        ("falcata", "Karthagische Falcata", "Carthaginian Falcata", "handheld", STEEL, lambda: draw_sword((218, 222, 228), (128, 46, 134), (224, 180, 62), curved=True)),
        ("punic_shield", "Punischer Rundschild", "Punic Shield", "generated", BRONZE, lambda: draw_shield((118, 32, 132), (224, 180, 58), (240, 218, 120))),
        ("carthage_war_horn", "Kriegshorn von Karthago", "War Horn of Carthage", "generated", GOLD, lambda: draw_food((224, 180, 62), (132, 32, 140), cup=True)),

        ("framea", "Germanische Framea", "Germanic Framea", "handheld", STEEL, lambda: draw_sword((190, 196, 204), (94, 62, 38), (142, 116, 76), spear=True)),
        ("francisca", "Germanische Francisca (Wurfaxt)", "Germanic Francisca", "handheld", STEEL, lambda: draw_sword((188, 194, 202), (102, 66, 38), (150, 122, 84), axe=True)),
        ("seax", "Germanischer Seax", "Germanic Seax", "handheld", STEEL, lambda: draw_sword((196, 200, 208), (88, 58, 36), (168, 140, 88))),

        ("celtic_longsword", "Keltisches Langschwert", "Celtic Longsword", "handheld", STEEL, lambda: draw_sword((204, 214, 222), (42, 112, 142), (218, 178, 62))),
        ("carnyx", "Keltisches Carnyx-Kriegshorn", "Celtic Carnyx Horn", "generated", BRONZE, lambda: draw_food((202, 156, 54), (44, 116, 96), cup=True)),
        ("parthian_bow", "Parthischer Kompositbogen", "Parthian Composite Bow", "generated", BRONZE, lambda: draw_sword((212, 168, 70), (152, 34, 42), (232, 196, 96), curved=True)),
        ("akinakes", "Parthischer Akinakes", "Parthian Akinakes", "handheld", STEEL, lambda: draw_sword((220, 222, 228), (158, 34, 42), (226, 186, 68))),
        ("khopesh", "Ägyptisches Khopesh", "Egyptian Khopesh", "handheld", GOLD, lambda: draw_sword((232, 194, 74), (34, 120, 162), (244, 210, 88), curved=True)),
        ("xiphos", "Griechisches Xiphos", "Greek Xiphos", "handheld", BRONZE, lambda: draw_sword((214, 168, 70), (42, 86, 160), (224, 178, 66))),
        ("hoplite_aspis", "Griechischer Hopliten-Aspis", "Greek Hoplite Aspis", "generated", BRONZE, lambda: draw_shield((206, 158, 56), (232, 194, 80), (42, 86, 160))),
        ("dacian_falx", "Dakische Zweihand-Falx", "Dacian Falx", "handheld", STEEL, lambda: draw_sword((198, 202, 210), (122, 54, 42), (184, 150, 76), curved=True)),

        ("ignis_vestae", "Ignis Vestae (Portal-Flamme)", "Ignis Vestae (Portal Igniter)", "handheld", GLOW_FIRE, lambda: draw_food((252, 164, 36), (255, 234, 118), cup=True)),
        ("tabula_honorum", "Tabula Honorum (Talentbaum)", "Tabula Honorum (Talent Tree)", "generated", GOLD, lambda: draw_scroll_or_book((240, 230, 202), (214, 168, 50))),
        ("codex_imperii", "Codex Imperii (Handbuch)", "Codex Imperii (Guidebook)", "generated", GOLD, lambda: draw_scroll_or_book((164, 28, 34), (228, 188, 64))),
        ("edict_bronze", "Bronze-Gladiatoren-Edikt", "Bronze Gladiator Edict", "generated", BRONZE, lambda: draw_scroll_or_book((228, 210, 176), (182, 116, 56))),
        ("edict_silver", "Silber-Gladiatoren-Edikt", "Silver Gladiator Edict", "generated", STEEL, lambda: draw_scroll_or_book((236, 232, 222), (182, 190, 202))),
        ("edict_gold", "Gold-Gladiatoren-Edikt (Elefanten-Boss)", "Gold Gladiator Edict (War Elephant)", "generated", GOLD_GLOW, lambda: draw_scroll_or_book((246, 230, 180), (234, 186, 44))),

        ("coin_as", "Römischer As (Bronze)", "Roman As (Bronze)", "generated", BRONZE, lambda: draw_coin((182, 116, 58))),
        ("coin_sestertius", "Römischer Sestertius (Messing)", "Roman Sestertius", "generated", BRONZE, lambda: draw_coin((214, 180, 70))),
        ("coin_denarius", "Römischer Denarius (Silber)", "Roman Denarius (Silver)", "generated", STEEL, lambda: draw_coin((218, 224, 232))),
        ("coin_aureus", "Römischer Aureus (Gold)", "Roman Aureus (Gold)", "generated", GOLD, lambda: draw_coin((248, 202, 50))),
        ("raw_orichalcum", "Rohes Orichalcum", "Raw Orichalcum", "generated", GOLD_GLOW, lambda: draw_food((224, 154, 46), (248, 202, 88))),
        ("orichalcum_ingot", "Orichalcum-Barren", "Orichalcum Ingot", "generated", GOLD_GLOW, lambda: draw_scroll_or_book((234, 168, 48), (255, 220, 96))),
        ("tyrian_purple", "Karthagischer Purpur", "Tyrian Purple Dye", "generated", ORGANIC, lambda: draw_food((134, 28, 142), (184, 56, 194))),
        ("baltic_amber", "Germanischer Bernstein", "Baltic Amber", "generated", GOLD_GLOW, lambda: draw_coin((238, 148, 34))),

        ("puls", "Puls (Römischer Getreidebrei)", "Puls (Roman Porridge)", "generated", ORGANIC, lambda: draw_food((216, 192, 138), (160, 118, 70))),
        ("panis_quadratus", "Panis Quadratus (Pompeji-Brot)", "Panis Quadratus", "generated", ORGANIC, lambda: draw_food((202, 140, 70), (150, 94, 44))),
        ("garum", "Garum (Römische Fischsoße)", "Garum Sauce", "generated", ORGANIC, lambda: draw_food((158, 94, 50), (202, 146, 74), cup=True)),
        ("moretum", "Moretum (Kräuter-Käse-Paste)", "Moretum Herb Cheese", "generated", ORGANIC, lambda: draw_food((230, 226, 200), (78, 154, 64))),
        ("lucanica", "Lucanica (Römische Gewürzwurst)", "Lucanica Sausage", "generated", ORGANIC, lambda: draw_food((170, 60, 44), (128, 40, 28))),
        ("globuli", "Globuli (Honig-Mohn-Bällchen)", "Globuli Honey Fritters", "generated", ORGANIC, lambda: draw_food((236, 186, 64), (64, 50, 40))),
        ("mulsum", "Mulsum (Römischer Honigwein)", "Mulsum (Honeyed Wine)", "generated", ORGANIC, lambda: draw_food((218, 156, 44), (174, 32, 48), cup=True)),
        ("posca", "Posca (Legionärs-Essigwasser)", "Posca (Legionary Drink)", "generated", ORGANIC, lambda: draw_food((188, 122, 66), (222, 186, 120), cup=True)),
        ("falernian_wine", "Falerner Jahrgangswein", "Falernian Vintage Wine", "generated", ORGANIC, lambda: draw_food((154, 22, 40), (228, 182, 58), cup=True)),
        ("olives", "Oliven", "Olives", "generated", ORGANIC, lambda: draw_food((102, 130, 54), (58, 82, 36))),
        ("grapes", "Antike Weintrauben", "Ancient Grapes", "generated", ORGANIC, lambda: draw_food((112, 44, 144), (76, 24, 100))),
        ("pomegranate", "Granatapfel", "Pomegranate", "generated", ORGANIC, lambda: draw_food((194, 36, 48), (228, 84, 80))),
        ("dates", "Punische Datteln", "Punic Dates", "generated", ORGANIC, lambda: draw_food((142, 74, 38), (182, 108, 56))),
        ("date_honey_flatbread", "Ägyptischer Dattel-Honig-Fladen", "Egyptian Date-Honey Flatbread", "generated", ORGANIC, lambda: draw_food((220, 172, 80), (158, 90, 38))),
    ]

    armor_sets = [
        ("lorica_segmentata", "Lorica Segmentata", "Lorica Segmentata", (202, 208, 218), (184, 28, 32), STEEL),
        ("lorica_musculata", "Lorica Musculata", "Lorica Musculata", (228, 184, 56), (178, 24, 28), GOLD),
        ("sacred_band", "Heilige-Schar", "Sacred Band", (124, 34, 138), (224, 182, 64), BRONZE),
        ("berserker", "Berserker", "Berserker", (108, 76, 48), (174, 46, 38), BRONZE),
    ]
    slot_names = [("helmet", "Helm", "Helmet"), ("chestplate", "Brustpanzer", "Chestplate"), ("leggings", "Beinschienen", "Leggings"), ("boots", "Caligae (Stiefel)", "Boots")]
    for mat_id, de_p, en_p, pri, tri, pbr_mat in armor_sets:
        generate_equipment_armor(mat_id, pri, tri)
        for s_id, s_de, s_en in slot_names:
            item_specs.append((f"{mat_id}_{s_id}", f"{de_p}-{s_de}", f"{en_p} {s_en}", "generated", pbr_mat, lambda s=s_id, p=pri, t=tri: draw_armor_icon(s, p, t)))

    generate_equipment_armor("corona_aurea", (246, 202, 54), (202, 32, 34))
    item_specs.append(("corona_aurea", "Corona Aurea (Goldener Lorbeerkranz)", "Corona Aurea (Golden Crown)", "generated", GOLD_GLOW, lambda: draw_armor_icon("helmet", (246, 202, 54), (192, 28, 32))))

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
    for eid, de_n, en_n, c1, c2 in spawn_eggs:
        item_specs.append((eid, f"Spawn-Ei: {de_n}", f"{en_n} Spawn Egg", "generated", (145, 16, 0), lambda a=c1, b=c2: draw_spawn_egg(a, b)))

    for iid, de, en, parent_type, (sm, f0, em), fn in item_specs:
        lang_de[f"item.imperium.{iid}"] = de
        lang_en[f"item.imperium.{iid}"] = en
        albedo = fn()
        save_with_labpbr(
            items_dir / f"{iid}.png", albedo,
            smoothness=sm, f0=f0, porosity=12,
            emissive_fn=(lambda x, y, r, g, b, e=em: e if (r > 180 and g > 110) else 0) if em > 0 else None
        )
        write_json(ASSETS / f"models/item/{iid}.json", {
            "parent": f"minecraft:item/{parent_type}",
            "textures": {"layer0": f"imperium:item/{iid}"}
        })
        write_json(ASSETS / f"items/{iid}.json", {
            "model": {"type": "minecraft:model", "model": f"imperium:item/{iid}"}
        })


BIOMES = [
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
    write_json(DATA / "dimension_type/antiquitas.json", {
        "ultrawarm": False, "natural": True, "piglin_safe": False, "respawn_anchor_works": False,
        "bed_works": True, "has_raids": True, "has_skylight": True, "has_ceiling": False,
        "coordinate_scale": 1.0, "ambient_light": 0.05, "logical_height": 384,
        "infiniburn": "#minecraft:infiniburn_overworld", "min_y": -64, "height": 384,
        "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7},
        "monster_spawn_block_light_limit": 0
    })

    biome_entries = []
    n = len(BIOMES)
    for idx, (bid, de, en, temp, down, sky, fog, water, grass, foliage, mobs) in enumerate(BIOMES):
        lang_de[f"biome.imperium.{bid}"] = de
        lang_en[f"biome.imperium.{bid}"] = en
        spawners = {
            "monster": [{"type": mtype, "weight": w, "minCount": 1, "maxCount": 3} for mtype, w in mobs],
            "creature": [{"type": "minecraft:sheep", "weight": 8, "minCount": 2, "maxCount": 4}, {"type": "minecraft:horse", "weight": 6, "minCount": 1, "maxCount": 3}],
            "ambient": [], "axolotls": [], "underground_water_creature": [], "water_creature": [], "water_ambient": [], "misc": []
        }
        write_json(DATA / f"worldgen/biome/{bid}.json", {
            "has_precipitation": down > 0.15, "temperature": temp, "downfall": down,
            "effects": {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": 0x14385C, "grass_color": grass, "foliage_color": foliage},
            "spawners": spawners, "spawn_costs": {},
            "carvers": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"],
            "features": [[], ["minecraft:lake_lava_underground"], [], [], [], [], ["minecraft:ore_coal_upper", "minecraft:ore_iron_middle", "minecraft:ore_gold", "minecraft:ore_copper", "minecraft:ore_diamond"], [], [], ["minecraft:trees_plains" if down > 0.25 else "minecraft:patch_dead_bush", "minecraft:patch_grass_plain"]]
        })
        t_val = -0.9 + (1.8 * idx / max(1, n - 1))
        h_val = -0.6 if idx % 2 == 0 else 0.6
        biome_entries.append({"biome": f"imperium:{bid}", "parameters": {"temperature": round(t_val, 3), "humidity": h_val, "continentalness": 0.2, "erosion": 0.0, "weirdness": 0.0, "depth": 0.0, "offset": 0.0}})

    write_json(DATA / "dimension/antiquitas.json", {
        "type": "imperium:antiquitas",
        "generator": {"type": "minecraft:noise", "settings": "minecraft:overworld", "biome_source": {"type": "minecraft:multi_noise", "biomes": biome_entries}}
    })


def generate_recipes():
    recipes = {
        "ignis_vestae": {"type": "minecraft:crafting_shaped", "pattern": [" G ", "BFB", " S "], "key": {"G": "minecraft:gold_ingot", "B": "minecraft:blaze_powder", "F": "minecraft:flint_and_steel", "S": "minecraft:stick"}, "result": {"id": "imperium:ignis_vestae", "count": 1}},
        "tabula_honorum": {"type": "minecraft:crafting_shaped", "pattern": ["GGG", "GBG", "GGG"], "key": {"G": "minecraft:gold_nugget", "B": "minecraft:book"}, "result": {"id": "imperium:tabula_honorum", "count": 1}},
        "gladius": {"type": "minecraft:crafting_shaped", "pattern": [" I ", " I ", "GOG"], "key": {"I": "minecraft:iron_ingot", "G": "minecraft:gold_ingot", "O": "minecraft:stick"}, "result": {"id": "imperium:gladius", "count": 1}},
        "pilum": {"type": "minecraft:crafting_shaped", "pattern": ["  I", " S ", "S  "], "key": {"I": "minecraft:iron_ingot", "S": "minecraft:stick"}, "result": {"id": "imperium:pilum", "count": 2}},
        "scutum": {"type": "minecraft:crafting_shaped", "pattern": ["RGR", "RSR", "RGR"], "key": {"R": "minecraft:red_wool", "G": "minecraft:gold_ingot", "S": "minecraft:shield"}, "result": {"id": "imperium:scutum", "count": 1}},
        "arena_altar": {"type": "minecraft:crafting_shaped", "pattern": ["GGG", "TDT", "TTT"], "key": {"G": "minecraft:gold_ingot", "T": "imperium:travertine", "D": "minecraft:diamond"}, "result": {"id": "imperium:arena_altar", "count": 1}},
        "edict_bronze": {"type": "minecraft:crafting_shaped", "pattern": [" C ", "CPC", " C "], "key": {"C": "minecraft:copper_ingot", "P": "minecraft:paper"}, "result": {"id": "imperium:edict_bronze", "count": 1}},
        "edict_silver": {"type": "minecraft:crafting_shaped", "pattern": [" I ", "IPI", " I "], "key": {"I": "minecraft:iron_ingot", "P": "imperium:edict_bronze"}, "result": {"id": "imperium:edict_silver", "count": 1}},
        "edict_gold": {"type": "minecraft:crafting_shaped", "pattern": [" G ", "GPG", " G "], "key": {"G": "minecraft:gold_ingot", "P": "imperium:edict_silver"}, "result": {"id": "imperium:edict_gold", "count": 1}},
        "travertine_from_sandstone": {"type": "minecraft:crafting_shaped", "pattern": ["SC", "CS"], "key": {"S": "minecraft:sandstone", "C": "minecraft:calcite"}, "result": {"id": "imperium:travertine", "count": 4}},
        "travertine_bricks": {"type": "minecraft:crafting_shaped", "pattern": ["TT", "TT"], "key": {"T": "imperium:travertine"}, "result": {"id": "imperium:travertine_bricks", "count": 4}},
        "roman_pillar": {"type": "minecraft:crafting_shaped", "pattern": ["T", "T", "T"], "key": {"T": "imperium:travertine"}, "result": {"id": "imperium:roman_pillar", "count": 3}},
        "panis_quadratus": {"type": "minecraft:crafting_shaped", "pattern": ["WW", "WW"], "key": {"W": "minecraft:wheat"}, "result": {"id": "imperium:panis_quadratus", "count": 2}},
        "mulsum": {"type": "minecraft:crafting_shapeless", "ingredients": ["minecraft:honey_bottle", "minecraft:sweet_berries", "minecraft:glass_bottle"], "result": {"id": "imperium:mulsum", "count": 1}},
        "orichalcum_ingot_smelting": {"type": "minecraft:smelting", "ingredient": "imperium:raw_orichalcum", "result": {"id": "imperium:orichalcum_ingot"}, "experience": 1.2, "cookingtime": 200},
        "khopesh": {"type": "minecraft:crafting_shaped", "pattern": [" GG", "  G", " S "], "key": {"G": "minecraft:gold_ingot", "S": "minecraft:stick"}, "result": {"id": "imperium:khopesh", "count": 1}},
        "dacian_falx": {"type": "minecraft:crafting_shaped", "pattern": [" II", " I ", "S  "], "key": {"I": "minecraft:iron_ingot", "S": "minecraft:stick"}, "result": {"id": "imperium:dacian_falx", "count": 1}},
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
    generate_custom_3d_block_and_item_models()
    generate_geckolib_models()
    register_block_assets(lang_de, lang_en)
    register_item_assets(lang_de, lang_en)
    generate_dimension_and_biomes(lang_de, lang_en)
    generate_recipes()

    write_json(ASSETS / "lang/de_de.json", lang_de)
    write_json(ASSETS / "lang/en_us.json", lang_en)
    print("SUCCESS v1.1.0: Generated 32x32 HD textures, full LabPBR 1.3 (_n.png + _s.png) Iris Shader maps, sculpted 3D GeckoLib models + _glowmask.png, and 3D Brazier/Amphora voxel blocks!")


if __name__ == "__main__":
    main()
