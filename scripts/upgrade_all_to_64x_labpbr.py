#!/usr/bin/env python3
"""
IMPERIUM: AETERNUM v2.0.0 — Unified 64x64 HD & Toroidal LabPBR 1.3 Pipeline (VESTA)
====================================================================================
1. Procedurally synthesizes 14 studio-grade 64x64 HD block textures for VESTA's
   Living Antiquity blocks (vineyard stages 0..3, olive leaves 0..2, vintage amphora,
   aqueduct channel, hypocaust thermal tiles).
2. Losslessly & crisply upgrades EVERY base .png in `assets/imperium/textures/block/`
   and `assets/imperium/textures/item/` (including animated `W x (W*N)` .mcmeta strips!)
   to `64x64` (or `64 x (64*N)` for animations) via Zero-Blur EPX/Scale2x edge-directed
   pixel expansion + deterministic micro-contrast:
   - Idempotent: existing 64x64 masters (e.g. Nano Banana 3 textures or re-runs) are not
     re-upscaled or blurred.
   - Items strictly preserve binary hard alpha `{0, 255}` with zero semi-transparent fringes.
3. Computes fresh 64x64 (or per-frame `64 x (64*N)`) LabPBR 1.3 shader maps:
   - `_n.png`: Toroidal tangent-space Normal (R, G), Ambient Occlusion (B), Height (A in [1..255]).
   - `_s.png`: Perceptual Smoothness (R), Discrete F0 / Metal ID (G), Porosity/SSS (B),
               Emissive Alpha (`255` for non-emissives; `< 255` on glowing pixels of
               `antiquitas_portal`, `roman_brazier`, `orichalcum_ore`, `hypocaust_block_heated`,
               `arena_altar`, and `ignis_vestae`).

Usage:
  python3 scripts/upgrade_all_to_64x_labpbr.py                   # Full Integration-Gate run
  python3 scripts/upgrade_all_to_64x_labpbr.py --only-vesta-new  # Parallel-safe: only new VESTA textures
"""

from __future__ import annotations

import argparse
import hashlib
import math
from pathlib import Path
import numpy as np
from PIL import Image


DEFAULT_ASSETS_DIR = Path("/home/antigravity/imperium-aeternum/src/main/resources/assets/imperium")

EMISSIVE_STEMS = {
    "antiquitas_portal",
    "roman_brazier",
    "orichalcum_ore",
    "hypocaust_block_heated",
    "arena_altar",
    "ignis_vestae",
}


# ---------------------------------------------------------------------------
# DETERMINISTIC NOISE & PROCEDURAL 64x64 VESTA BLOCK TEXTURE SYNTHESIS
# ---------------------------------------------------------------------------
def seeded_rng(tag: str) -> np.random.Generator:
    seed = int.from_bytes(hashlib.sha256(tag.encode("utf-8")).digest()[:8], "little")
    return np.random.default_rng(seed)


def toroidal_smooth_noise(rng: np.random.Generator, size: int = 64, passes: int = 2) -> np.ndarray:
    n = rng.uniform(-1.0, 1.0, (size, size)).astype(np.float32)
    for _ in range(passes):
        n = (
            n * 4.0
            + np.roll(n, 1, 0) + np.roll(n, -1, 0)
            + np.roll(n, 1, 1) + np.roll(n, -1, 1)
            + 0.5 * (
                np.roll(np.roll(n, 1, 0), 1, 1)
                + np.roll(np.roll(n, 1, 0), -1, 1)
                + np.roll(np.roll(n, -1, 0), 1, 1)
                + np.roll(np.roll(n, -1, 0), -1, 1)
            )
        ) / 10.0
    mx = float(np.max(np.abs(n))) + 1e-6
    return n / mx


def clamp_rgba(rgb: np.ndarray, alpha: np.ndarray | None = None) -> np.ndarray:
    c = np.clip(np.rint(rgb), 0, 255).astype(np.uint8)
    if alpha is None:
        a = np.full((c.shape[0], c.shape[1], 1), 255, dtype=np.uint8)
    else:
        a = np.clip(np.rint(alpha), 0, 255).astype(np.uint8)[..., None]
    return np.concatenate([c, a], axis=-1)


def draw_disc_toroidal(canvas: np.ndarray, cx: int, cy: int, radius: float, color: tuple[float, float, float], highlight: tuple[float, float, float] | None = None) -> None:
    h, w, _ = canvas.shape
    r_int = int(math.ceil(radius)) + 1
    for dy in range(-r_int, r_int + 1):
        for dx in range(-r_int, r_int + 1):
            d2 = dx * dx + dy * dy
            if d2 <= radius * radius:
                y = (cy + dy) % h
                x = (cx + dx) % w
                shade = 1.0 - 0.28 * math.sqrt(d2) / max(1.0, radius)
                if dx < 0 and dy < 0 and highlight is not None and d2 <= (radius * 0.48) ** 2:
                    canvas[y, x] = highlight
                else:
                    canvas[y, x] = np.array(color, dtype=np.float32) * shade


def synth_grapevine_trellis(stage: int) -> np.ndarray:
    rng = seeded_rng(f"vesta_grapevine_{stage}")
    n1 = toroidal_smooth_noise(rng, 64, 2)
    n2 = rng.uniform(-1.0, 1.0, (64, 64)).astype(np.float32)

    # Shaded vineyard interior backdrop (100% opaque alpha=255 so zero cutout black boxes)
    img = np.zeros((64, 64, 3), dtype=np.float32)
    img[:, :] = np.array([34.0, 50.0, 26.0], dtype=np.float32) + n1[..., None] * 10.0

    # Cedar wooden lattice bars (verticals & horizontals) with wood grain
    yy, xx = np.mgrid[0:64, 0:64]
    vert_lattice = ((xx % 16) < 4) | (((xx + 1) % 16) < 3)
    horiz_lattice = ((yy % 16) < 4) | (((yy + 1) % 16) < 3)
    wood_grain = np.sin(yy * 0.45 + n1 * 2.5) * 11.0 + n2 * 5.0

    for mask, grain_axis in ((horiz_lattice, np.sin(xx * 0.45 + n1 * 2.2) * 11.0), (vert_lattice, wood_grain)):
        wood_col = np.stack([
            132.0 + grain_axis,
            92.0 + grain_axis * 0.72,
            52.0 + grain_axis * 0.45,
        ], axis=-1)
        img[mask] = wood_col[mask]

    # Bronze nail studs at lattice intersections
    nails = (((xx % 16) == 1) | ((xx % 16) == 2)) & (((yy % 16) == 1) | ((yy % 16) == 2))
    img[nails] = np.array([196.0, 156.0, 74.0], dtype=np.float32)

    # Vine leaves density scales with stage 0..3
    leaf_counts = [28, 72, 118, 140][stage]
    for i in range(leaf_counts):
        lx = int(rng.integers(0, 64))
        ly = int(rng.integers(0, 64))
        rad = float(rng.uniform(2.3, 4.4))
        bright = float(rng.uniform(0.84, 1.18))
        leaf_col = (54.0 * bright, 112.0 * bright, 42.0 * bright)
        leaf_hi = (84.0 * bright, 148.0 * bright, 62.0 * bright)
        draw_disc_toroidal(img, lx, ly, rad, leaf_col, leaf_hi)

    # Stage 2: Veraison young green grape clusters; Stage 3: Ripe royal-purple Falernian grape clusters!
    if stage >= 2:
        clusters = 7 if stage == 2 else 13
        for _ in range(clusters):
            bx = int(rng.integers(6, 58))
            by = int(rng.integers(8, 56))
            berries = 7 if stage == 2 else 12
            for b in range(berries):
                row = b // 3
                col_idx = (b % 3) - (1 if row < 2 else 0)
                gx = bx + col_idx * 3 + int(rng.integers(-1, 2))
                gy = by + row * 3
                if stage == 2:
                    g_col = (118.0, 168.0, 68.0)
                    g_hi = (168.0, 212.0, 112.0)
                else:
                    g_col = (96.0, 34.0, 114.0)
                    g_hi = (168.0, 108.0, 192.0)
                draw_disc_toroidal(img, gx, gy, 2.1, g_col, g_hi)

    return clamp_rgba(img)


def synth_olive_leaves(variant: int) -> np.ndarray:
    """variant: 0 = foliage, 1 = flowering, 2 = ripe olives."""
    rng = seeded_rng(f"vesta_olive_{variant}")
    n1 = toroidal_smooth_noise(rng, 64, 2)
    img = np.zeros((64, 64, 3), dtype=np.float32)
    # Deep Mediterranean olive-bough canopy interior
    img[:, :] = np.array([44.0, 58.0, 36.0], dtype=np.float32) + n1[..., None] * 11.0

    # Lanceolate silvery-sage olive leaves
    for _ in range(165):
        cx = int(rng.integers(0, 64))
        cy = int(rng.integers(0, 64))
        angle = float(rng.uniform(0, math.pi))
        ca, sa = math.cos(angle), math.sin(angle)
        silvery = rng.random() < 0.45
        base = np.array([134.0, 158.0, 112.0] if silvery else [88.0, 116.0, 68.0], dtype=np.float32)
        base *= float(rng.uniform(0.86, 1.12))
        for t in np.linspace(-3.5, 3.5, 9):
            for w in (-1.0, 0.0, 1.0):
                if abs(t) > 2.6 and w != 0.0:
                    continue
                px = int(round(cx + t * ca - w * sa)) % 64
                py = int(round(cy + t * sa + w * ca)) % 64
                img[py, px] = base * (1.08 if w == 0.0 else 0.92)

    if variant == 1:
        # Cream-white 4-petal Mediterranean olive blossoms
        for _ in range(26):
            fx = int(rng.integers(0, 64))
            fy = int(rng.integers(0, 64))
            for dx, dy in ((0, -1), (0, 1), (-1, 0), (1, 0)):
                img[(fy + dy) % 64, (fx + dx) % 64] = np.array([242.0, 238.0, 212.0], dtype=np.float32)
            img[fy % 64, fx % 64] = np.array([232.0, 194.0, 78.0], dtype=np.float32)
    elif variant == 2:
        # Plump glossy dark-purple & golden-green ripe olives
        for i in range(30):
            ox = int(rng.integers(0, 64))
            oy = int(rng.integers(0, 64))
            dark_olive = (i % 3) != 0
            ocol = (62.0, 36.0, 68.0) if dark_olive else (132.0, 152.0, 54.0)
            ohi = (138.0, 112.0, 148.0) if dark_olive else (188.0, 206.0, 108.0)
            draw_disc_toroidal(img, ox, oy, 2.35, ocol, ohi)

    return clamp_rgba(img)


def synth_vintage_amphora(sealed: bool) -> np.ndarray:
    rng = seeded_rng(f"vesta_amphora_{sealed}")
    n1 = toroidal_smooth_noise(rng, 64, 2)
    n2 = rng.uniform(-1.0, 1.0, (64, 64)).astype(np.float32)
    yy, xx = np.mgrid[0:64, 0:64]

    # Wheel-thrown Roman terracotta clay with subtle horizontal potter ribs & radial cylindrical shading
    rib = np.sin(yy * (2.0 * math.pi / 6.0)) * 7.5
    cyl = np.cos((xx - 31.5) / 32.0 * (math.pi * 0.65)) * 18.0
    age_darken = 0.88 if sealed else 1.0

    r = (178.0 + rib + cyl + n1 * 9.0 + n2 * 3.5) * age_darken
    g = (92.0 + rib * 0.55 + cyl * 0.55 + n1 * 6.0 + n2 * 2.5) * age_darken
    b = (60.0 + rib * 0.35 + cyl * 0.35 + n1 * 4.5 + n2 * 2.0) * age_darken
    img = np.stack([r, g, b], axis=-1)

    # Pompeian dark umber + ochre meander band around shoulder (rows 16..23)
    band = (yy >= 16) & (yy < 24)
    img[band] = np.array([92.0, 44.0, 28.0], dtype=np.float32)
    key_pat = ((yy == 17) | (yy == 22)) | (((xx % 8) < 2) & (yy >= 18) & (yy <= 21)) | ((yy == 19) & ((xx % 8) < 5))
    img[band & key_pat] = np.array([216.0, 168.0, 88.0], dtype=np.float32)

    if sealed:
        # Crimson-gold beeswax neck seal & dripping wax ribbons at top (rows 0..11)
        wax_drip = 8 + (np.sin(xx * 0.42) * 2.5 + np.cos(xx * 0.9) * 1.5).astype(np.int32)
        wax_mask = yy <= wax_drip
        img[wax_mask] = np.stack([
            162.0 + n1[wax_mask] * 14.0,
            28.0 + n1[wax_mask] * 6.0,
            36.0 + n1[wax_mask] * 6.0,
        ], axis=-1)
        # Golden Vesta signet ring stamp band at rows 3..6, cols 24..40
        stamp = (yy >= 3) & (yy <= 7) & (xx >= 24) & (xx < 40)
        img[stamp] = np.array([232.0, 184.0, 62.0], dtype=np.float32)

    return clamp_rgba(img)


def synth_vintage_amphora_top() -> np.ndarray:
    rng = seeded_rng("vesta_amphora_top")
    n1 = toroidal_smooth_noise(rng, 64, 2)
    yy, xx = np.mgrid[0:64, 0:64]
    dist = np.sqrt((xx - 31.5) ** 2 + (yy - 31.5) ** 2)

    img = np.zeros((64, 64, 3), dtype=np.float32)
    # Outer terracotta rim
    img[:, :] = np.stack([168.0 + n1 * 10.0, 86.0 + n1 * 6.0, 56.0 + n1 * 4.0], axis=-1)
    # Crimson beeswax seal plug in center
    wax = dist < 20.0
    img[wax] = np.stack([158.0 + n1[wax] * 12.0, 26.0 + n1[wax] * 5.0, 34.0 + n1[wax] * 5.0], axis=-1)
    # Embossed golden ring & cross crest
    gold_ring = (np.abs(dist - 12.5) < 1.8) | ((dist < 8.5) & ((np.abs(xx - 31.5) < 1.6) | (np.abs(yy - 31.5) < 1.6)))
    img[gold_ring] = np.array([236.0, 188.0, 66.0], dtype=np.float32)
    return clamp_rgba(img)


def synth_aqueduct_channel_side() -> np.ndarray:
    rng = seeded_rng("vesta_aqueduct_side")
    n1 = toroidal_smooth_noise(rng, 64, 2)
    n2 = rng.uniform(-1.0, 1.0, (64, 64)).astype(np.float32)
    yy, xx = np.mgrid[0:64, 0:64]

    # Warm Roman Travertine ashlar masonry
    r = 216.0 + n1 * 13.0 + n2 * 4.0
    g = 202.0 + n1 * 12.0 + n2 * 3.5
    b = 172.0 + n1 * 10.0 + n2 * 3.0
    img = np.stack([r, g, b], axis=-1)

    # Staggered Opus Quadratum ashlar courses (16px high, 32px wide)
    row_idx = yy // 16
    x_shifted = (xx + (row_idx % 2) * 16) % 64
    mortar = ((yy % 16) == 0) | ((yy % 16) == 15) | ((x_shifted % 32) == 0) | ((x_shifted % 32) == 31)
    bevel_hi = ((yy % 16) == 1) | ((x_shifted % 32) == 1)
    img[mortar] *= 0.68
    img[bevel_hi & ~mortar] = np.minimum(255.0, img[bevel_hi & ~mortar] * 1.08)

    # Damp mineral & moss patina near lower aqueduct base (rows 48..63)
    moss_zone = (yy >= 48) & ((n1 + (yy - 48) / 22.0) > 0.42)
    img[moss_zone] = np.array([96.0, 124.0, 74.0], dtype=np.float32) + n2[moss_zone, None] * 6.0

    return clamp_rgba(img)


def synth_aqueduct_channel_top() -> np.ndarray:
    rng = seeded_rng("vesta_aqueduct_top")
    n1 = toroidal_smooth_noise(rng, 64, 2)
    yy, xx = np.mgrid[0:64, 0:64]

    # Travertine outer coping parapets (left 0..11, right 52..63) + Opus Signinum hydraulic water channel bed (12..51)
    img = np.stack([218.0 + n1 * 11.0, 204.0 + n1 * 10.0, 174.0 + n1 * 9.0], axis=-1)
    trough = (xx >= 12) & (xx < 52)
    # Wet crushed-terracotta Opus Signinum channel lining with subtle turquoise water sheen
    img[trough] = np.stack([
        134.0 + n1[trough] * 10.0,
        122.0 + n1[trough] * 9.0,
        118.0 + n1[trough] * 9.0,
    ], axis=-1)
    inner_edge = ((xx == 12) | (xx == 51))
    img[inner_edge] *= 0.65
    return clamp_rgba(img)


def synth_hypocaust_block(heated: bool) -> np.ndarray:
    rng = seeded_rng(f"vesta_hypocaust_{heated}")
    n1 = toroidal_smooth_noise(rng, 64, 2)
    n2 = rng.uniform(-1.0, 1.0, (64, 64)).astype(np.float32)
    yy, xx = np.mgrid[0:64, 0:64]

    # Outer travertine border (0..5, 58..63) framing Roman terracotta suspensura bath tile
    img = np.stack([184.0 + n1 * 11.0 + n2 * 3.0, 96.0 + n1 * 7.0 + n2 * 2.5, 62.0 + n1 * 5.0], axis=-1)
    border = (xx < 6) | (xx >= 58) | (yy < 6) | (yy >= 58)
    img[border] = np.stack([214.0 + n1[border] * 10.0, 198.0 + n1[border] * 9.0, 168.0 + n1[border] * 8.0], axis=-1)

    # Central ornate cast-bronze Roman hypocaust steam grille (14..49 x 14..49)
    grille_box = (xx >= 14) & (xx < 50) & (yy >= 14) & (yy < 50)
    bronze = np.stack([172.0 + n1 * 12.0, 132.0 + n1 * 10.0, 66.0 + n1 * 6.0], axis=-1)
    img[grille_box] = bronze[grille_box]

    # Vent slots inside the 4 quadrants of the bronze grille
    in_quad_x = ((xx >= 18) & (xx < 29)) | ((xx >= 35) & (xx < 46))
    in_quad_y = ((yy >= 18) & (yy < 29)) | ((yy >= 35) & (yy < 46))
    slot_bars = ((yy % 4) < 2)
    vent_slots = in_quad_x & in_quad_y & slot_bars

    if heated:
        # Glowing furnace embers radiating warm orange-gold steam light from beneath!
        ember_glow = 0.5 + 0.5 * np.sin((xx - 31.5) * 0.14) * np.cos((yy - 31.5) * 0.14)
        ember = np.stack([
            246.0 + ember_glow * 9.0,
            138.0 + ember_glow * 76.0 + n1 * 14.0,
            34.0 + ember_glow * 46.0,
        ], axis=-1)
        img[vent_slots] = ember[vent_slots]
    else:
        img[vent_slots] = np.array([34.0, 26.0, 22.0], dtype=np.float32)

    return clamp_rgba(img)


def generate_vesta_new_base_textures(block_dir: Path) -> list[Path]:
    block_dir.mkdir(parents=True, exist_ok=True)
    specs = {
        "grapevine_trellis_stage0": synth_grapevine_trellis(0),
        "grapevine_trellis_stage1": synth_grapevine_trellis(1),
        "grapevine_trellis_stage2": synth_grapevine_trellis(2),
        "grapevine_trellis_stage3": synth_grapevine_trellis(3),
        "olive_leaves": synth_olive_leaves(0),
        "olive_leaves_flowering": synth_olive_leaves(1),
        "olive_leaves_ripe": synth_olive_leaves(2),
        "vintage_amphora": synth_vintage_amphora(False),
        "vintage_amphora_sealed": synth_vintage_amphora(True),
        "vintage_amphora_top": synth_vintage_amphora_top(),
        "aqueduct_channel_side": synth_aqueduct_channel_side(),
        "aqueduct_channel_top": synth_aqueduct_channel_top(),
        "hypocaust_block": synth_hypocaust_block(False),
        "hypocaust_block_heated": synth_hypocaust_block(True),
    }
    written: list[Path] = []
    for stem, rgba in specs.items():
        out = block_dir / f"{stem}.png"
        Image.fromarray(rgba, "RGBA").save(out)
        written.append(out)
    return written


# ---------------------------------------------------------------------------
# ZERO-BLUR EDGE-DIRECTED EPX / SCALE2X UPSCALER + MICRO-CONTRAST DETAIL PASS
# ---------------------------------------------------------------------------
def epx_scale2x_frame(rgba: np.ndarray, toroidal: bool) -> np.ndarray:
    """
    Eric's Pixel Expansion (EPX / Scale2x) in vectorized NumPy.
    Produces 100% sharp diagonal edge reconstruction with ZERO blur and exact alpha/color preservation.
    """
    h, w, c = rgba.shape
    if toroidal:
        A = np.roll(rgba, 1, axis=0)   # Up
        B = np.roll(rgba, -1, axis=1)  # Right
        C = np.roll(rgba, 1, axis=1)   # Left
        D = np.roll(rgba, -1, axis=0)  # Down
    else:
        pad = np.pad(rgba, ((1, 1), (1, 1), (0, 0)), mode="edge")
        A = pad[0:h, 1:w + 1]
        B = pad[1:h + 1, 2:w + 2]
        C = pad[1:h + 1, 0:w]
        D = pad[2:h + 2, 1:w + 1]

    def eq(x: np.ndarray, y: np.ndarray) -> np.ndarray:
        return np.all(x == y, axis=-1)

    c_eq_a = eq(C, A)
    c_ne_d = ~eq(C, D)
    a_ne_b = ~eq(A, B)
    a_eq_b = eq(A, B)
    b_ne_d = ~eq(B, D)
    d_eq_c = eq(D, C)
    b_eq_d = eq(B, D)

    p1 = np.where((c_eq_a & c_ne_d & a_ne_b)[..., None], A, rgba)
    p2 = np.where((a_eq_b & ~c_eq_a & b_ne_d)[..., None], B, rgba)
    p3 = np.where((d_eq_c & ~b_eq_d & ~c_eq_a)[..., None], C, rgba)
    p4 = np.where((b_eq_d & a_ne_b & ~d_eq_c)[..., None], D, rgba)

    out = np.empty((h * 2, w * 2, c), dtype=np.uint8)
    out[0::2, 0::2] = p1
    out[0::2, 1::2] = p2
    out[1::2, 0::2] = p3
    out[1::2, 1::2] = p4
    return out


def apply_hd_micro_detail(frame64: np.ndarray, stem: str, is_item: bool) -> np.ndarray:
    """
    Applies crisp local micro-contrast + deterministic fine surface grain ONLY when upscaling
    from <64x to 64x, keeping items strictly binary-alpha {0, 255}.
    """
    rgb = frame64[:, :, :3].astype(np.float32)
    alpha = frame64[:, :, 3]

    if is_item:
        pad = np.pad(rgb, ((1, 1), (1, 1), (0, 0)), mode="edge")
        blur = (
            pad[1:-1, 1:-1] * 4.0
            + pad[0:-2, 1:-1] + pad[2:, 1:-1]
            + pad[1:-1, 0:-2] + pad[1:-1, 2:]
        ) / 8.0
    else:
        blur = (
            rgb * 4.0
            + np.roll(rgb, 1, 0) + np.roll(rgb, -1, 0)
            + np.roll(rgb, 1, 1) + np.roll(rgb, -1, 1)
        ) / 8.0

    # Crisp unsharp micro-contrast + subtle 64x stone/metal grain
    rng = seeded_rng(f"hd64_grain_{stem}")
    grain = rng.uniform(-2.6, 2.6, (64, 64, 1)).astype(np.float32)
    sharpened = rgb + (rgb - blur) * 0.42 + grain

    out_rgb = np.clip(np.rint(sharpened), 0, 255).astype(np.uint8)
    if is_item:
        bin_a = np.where(alpha >= 128, 255, 0).astype(np.uint8)
        out_rgb[bin_a == 0] = 0
        return np.concatenate([out_rgb, bin_a[..., None]], axis=-1)
    return np.concatenate([out_rgb, alpha[..., None]], axis=-1)


def upscale_frame_to_64(frame: np.ndarray, stem: str, is_item: bool) -> np.ndarray:
    h, w, _ = frame.shape
    assert h == w, f"Expected square frame, got {w}x{h}"

    if w == 64:
        # Already 64x64: strictly idempotent RGB, enforce binary alpha on items!
        if is_item:
            out = frame.copy()
            bin_a = np.where(out[:, :, 3] >= 128, 255, 0).astype(np.uint8)
            out[:, :, 3] = bin_a
            out[bin_a == 0, :3] = 0
            return out
        return frame

    cur = frame
    if is_item:
        bin_a = np.where(cur[:, :, 3] >= 128, 255, 0).astype(np.uint8)
        cur = cur.copy()
        cur[:, :, 3] = bin_a
        cur[bin_a == 0, :3] = 0

    while cur.shape[0] < 64 and (64 % cur.shape[0] == 0):
        cur = epx_scale2x_frame(cur, toroidal=not is_item)

    if cur.shape[0] != 64:
        resample = Image.Resampling.NEAREST if is_item else Image.Resampling.HAMMING
        cur = np.asarray(Image.fromarray(cur, "RGBA").resize((64, 64), resample), dtype=np.uint8)

    return apply_hd_micro_detail(cur, stem=stem, is_item=is_item)


# ---------------------------------------------------------------------------
# LABPBR 1.3 TOROIDAL NORMAL (_n.png) & DISCRETE SPECULAR/EMISSIVE (_s.png)
# ---------------------------------------------------------------------------
def compute_labpbr_normal_64(frame64: np.ndarray, is_item: bool) -> np.ndarray:
    rgb = frame64[:, :, :3].astype(np.float32)
    alpha = frame64[:, :, 3]
    opaque = alpha >= 128

    lum = (0.299 * rgb[:, :, 0] + 0.587 * rgb[:, :, 1] + 0.114 * rgb[:, :, 2]) / 255.0

    if not is_item:
        # Toroidal wrap-around height & Scharr/Sobel normals for 100% seamless tiled blocks
        h_map = np.clip(lum, 0.02, 1.0)
        dx = (
            3.0 * (np.roll(np.roll(h_map, 1, 0), -1, 1) - np.roll(np.roll(h_map, 1, 0), 1, 1))
            + 10.0 * (np.roll(h_map, -1, 1) - np.roll(h_map, 1, 1))
            + 3.0 * (np.roll(np.roll(h_map, -1, 0), -1, 1) - np.roll(np.roll(h_map, -1, 0), 1, 1))
        ) / 16.0 * 2.35
        dy = (
            3.0 * (np.roll(np.roll(h_map, -1, 0), 1, 1) - np.roll(np.roll(h_map, 1, 0), 1, 1))
            + 10.0 * (np.roll(h_map, -1, 0) - np.roll(h_map, 1, 0))
            + 3.0 * (np.roll(np.roll(h_map, -1, 0), -1, 1) - np.roll(np.roll(h_map, 1, 0), -1, 1))
        ) / 16.0 * 2.35

        nx, ny = -dx, -dy
        nz = np.ones_like(nx)
        norm = np.sqrt(nx * nx + ny * ny + nz * nz)
        nx, ny = nx / norm, ny / norm

        local_avg = (
            h_map + np.roll(h_map, 1, 0) + np.roll(h_map, -1, 0)
            + np.roll(h_map, 1, 1) + np.roll(h_map, -1, 1)
        ) / 5.0
        cavity = np.clip(h_map - local_avg, -0.25, 0.25)

        nr = np.clip(np.rint((nx * 0.5 + 0.5) * 255.0), 0, 255).astype(np.uint8)
        ng = np.clip(np.rint((ny * 0.5 + 0.5) * 255.0), 0, 255).astype(np.uint8)
        ao = np.clip(np.rint(168.0 + lum * 78.0 + cavity * 90.0), 135, 255).astype(np.uint8)
        nh = np.clip(np.rint(lum * 254.0 + 1.0), 1, 255).astype(np.uint8)
        return np.stack([nr, ng, ao, nh], axis=-1)

    # Item 3D silhouette bevel + luminance relief (strictly clamped inside opaque silhouette)
    sil = opaque.astype(np.float32)
    bevel = sil.copy()
    for _ in range(3):
        pad_s = np.pad(bevel, 1, mode="constant", constant_values=0.0)
        bevel = sil * (
            pad_s[1:-1, 1:-1] * 2.0
            + pad_s[0:-2, 1:-1] + pad_s[2:, 1:-1]
            + pad_s[1:-1, 0:-2] + pad_s[1:-1, 2:]
        ) / 6.0

    h_map = np.where(opaque, np.clip(0.35 * bevel + 0.65 * lum, 0.04, 1.0), 0.0)
    pad_h = np.pad(h_map, 1, mode="edge")
    dx = (pad_h[1:-1, 2:] - pad_h[1:-1, 0:-2]) * 2.1
    dy = (pad_h[2:, 1:-1] - pad_h[0:-2, 1:-1]) * 2.1
    nx, ny = -dx, -dy
    nz = np.ones_like(nx)
    norm = np.sqrt(nx * nx + ny * ny + nz * nz)
    nx, ny = nx / norm, ny / norm

    nr = np.where(opaque, np.clip(np.rint((nx * 0.5 + 0.5) * 255.0), 0, 255), 128).astype(np.uint8)
    ng = np.where(opaque, np.clip(np.rint((ny * 0.5 + 0.5) * 255.0), 0, 255), 128).astype(np.uint8)
    ao = np.where(opaque, np.clip(np.rint(170.0 + h_map * 85.0), 145, 255), 255).astype(np.uint8)
    # LabPBR 1.3 height alpha strictly in [1..255] everywhere (never 0!)
    nh = np.where(opaque, np.clip(np.rint(h_map * 254.0 + 1.0), 1, 255), 1).astype(np.uint8)
    return np.stack([nr, ng, ao, nh], axis=-1)


def classify_base_material(stem: str, is_item: bool) -> tuple[int, int, int, bool]:
    """
    Returns (base_smoothness, base_f0, porosity_or_sss, detect_metals).
    LabPBR 1.3 predefined metal IDs in G channel:
      230 = Iron/Steel, 231 = Gold/Orichalcum, 234 = Copper/Bronze; <230 = Dielectric linear F0.
    """
    s = stem.lower()
    if any(k in s for k in ("carrara_marble", "roman_mosaic")):
        return (202, 20, 12, True)
    if "polished_travertine" in s:
        return (168, 16, 22, False)
    if "aqueduct_channel_top" in s:
        return (176, 18, 35, False)
    if any(k in s for k in ("travertine", "roman_pillar", "opus_reticulatum", "aqueduct_channel")):
        return (106, 10, 44, False)
    if any(k in s for k in ("terracotta", "amphora", "hypocaust")):
        return (94, 12, 48, True)
    if "arena_sand" in s:
        return (42, 8, 60, False)
    if any(k in s for k in ("olive_leaves", "grapevine_trellis", "grapes", "olives", "pomegranate", "dates")):
        return (86, 12, 155, False)
    if any(k in s for k in ("culina_press",)):
        return (82, 10, 45, True)
    if any(k in s for k in ("orichalcum_block", "coin_aureus", "corona_aurea", "aquila_standard", "edict_gold")):
        return (226, 231, 0, True)
    if any(k in s for k in ("coin_denarius",)):
        return (222, 230, 0, True)
    if any(k in s for k in ("coin_sestertius", "coin_as", "edict_bronze", "war_horn", "carnyx")):
        return (212, 234, 0, True)
    if any(k in s for k in ("wine", "mulsum", "posca", "garum", "amber", "antiquitas_portal")):
        return (218, 22, 185, True)
    if is_item and any(k in s for k in (
        "gladius", "spatha", "hasta", "pilum", "tridens", "sica", "falcata",
        "framea", "francisca", "seax", "longsword", "akinakes", "khopesh",
        "xiphos", "falx", "helmet", "chestplate", "leggings", "boots",
        "scutum", "shield", "aspis", "orichalcum", "quadriga", "brazier"
    )):
        return (185, 14, 20, True)
    return (110, 12, 30, True)


def compute_labpbr_specular_64(frame64: np.ndarray, stem: str, is_item: bool) -> np.ndarray:
    rgb = frame64[:, :, :3].astype(np.float32)
    alpha = frame64[:, :, 3]
    opaque = alpha >= 128

    r, g, b = rgb[:, :, 0], rgb[:, :, 1], rgb[:, :, 2]
    lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0

    base_smooth, base_f0, por_sss, detect_metals = classify_base_material(stem, is_item)

    sr = np.clip(np.rint(base_smooth + (lum - 0.5) * 32.0), 16, 246).astype(np.uint8)
    sg = np.full((64, 64), base_f0, dtype=np.uint8)
    sb = np.full((64, 64), por_sss, dtype=np.uint8)
    # LabPBR 1.3: alpha = 255 strictly means NO emission!
    sa = np.full((64, 64), 255, dtype=np.uint8)

    if detect_metals:
        is_gold = opaque & (r > 165) & (g > 118) & (b < 112) & ((r - b) > 62)
        is_copper = opaque & ~is_gold & (r > 145) & (g > 72) & (g < 138) & (b < 92) & ((r - b) > 58)
        is_steel = opaque & ~is_gold & ~is_copper & (lum > 0.42) & (np.maximum(np.maximum(r, g), b) - np.minimum(np.minimum(r, g), b) < 26)

        if any(k in stem.lower() for k in (
            "gladius", "spatha", "hasta", "pilum", "tridens", "sica", "falcata",
            "framea", "francisca", "seax", "longsword", "akinakes", "khopesh",
            "xiphos", "falx", "helmet", "chestplate", "leggings", "boots",
            "scutum", "shield", "aspis", "coin", "orichalcum", "brazier", "altar", "quadriga", "aquila"
        )):
            sg[is_steel] = 230
            sr[is_steel] = np.clip(204 + ((lum[is_steel] - 0.5) * 40).astype(np.int32), 190, 242).astype(np.uint8)
            sg[is_copper] = 234
            sr[is_copper] = 198

        sg[is_gold] = 231
        sr[is_gold] = 224

    # Emissive LabPBR 1.3 masks (< 255 = glowing, 255 = non-emissive!)
    s_low = stem.lower()
    if s_low in EMISSIVE_STEMS:
        if s_low == "antiquitas_portal":
            glow = opaque & (lum > 0.22)
            em = np.clip(np.rint(120.0 + lum * 128.0), 120, 248).astype(np.uint8)
            sa[glow] = em[glow]
        elif s_low in ("roman_brazier", "hypocaust_block_heated", "ignis_vestae"):
            glow = opaque & (r > 175) & (g > 85) & ((r - b) > 75)
            em = np.clip(np.rint(135.0 + (r / 255.0) * 112.0), 135, 248).astype(np.uint8)
            sa[glow] = em[glow]
        elif s_low in ("orichalcum_ore", "arena_altar"):
            glow = opaque & (r > 170) & (g > 125) & ((r - b) > 65)
            em = np.clip(np.rint(130.0 + lum * 110.0), 130, 244).astype(np.uint8)
            sa[glow] = em[glow]

    if is_item:
        sr = np.where(opaque, sr, 0).astype(np.uint8)
        sg = np.where(opaque, sg, 0).astype(np.uint8)
        sb = np.where(opaque, sb, 0).astype(np.uint8)
        sa = np.where(opaque, sa, 255).astype(np.uint8)

    return np.stack([sr, sg, sb, sa], axis=-1)


# ---------------------------------------------------------------------------
# FULL FOLDER & ANIMATED STRIP PROCESSOR
# ---------------------------------------------------------------------------
def process_texture_png(png_path: Path, is_item: bool) -> tuple[int, int]:
    """
    Upgrades `png_path` to 64x64 (or 64 x 64*N animated strip) and writes matching
    `_n.png` and `_s.png` (+ `.mcmeta` sync for animated LabPBR maps).
    Returns (final_width, n_frames).
    """
    stem = png_path.stem
    im = Image.open(png_path).convert("RGBA")
    w, h = im.size
    arr = np.asarray(im, dtype=np.uint8)

    if h >= w and (h % w == 0):
        n_frames = h // w
        frames_in = [arr[f * w:(f + 1) * w, 0:w] for f in range(n_frames)]
    else:
        n_frames = 1
        sq = np.asarray(im.resize((64, 64), Image.Resampling.NEAREST if is_item else Image.Resampling.HAMMING), dtype=np.uint8)
        frames_in = [sq]

    base_frames_64 = []
    n_frames_64 = []
    s_frames_64 = []

    for f_arr in frames_in:
        f64 = upscale_frame_to_64(f_arr, stem=stem, is_item=is_item)
        n64 = compute_labpbr_normal_64(f64, is_item=is_item)
        s64 = compute_labpbr_specular_64(f64, stem=stem, is_item=is_item)
        base_frames_64.append(f64)
        n_frames_64.append(n64)
        s_frames_64.append(s64)

    full_base = np.vstack(base_frames_64)
    full_n = np.vstack(n_frames_64)
    full_s = np.vstack(s_frames_64)

    n_path = png_path.with_name(f"{stem}_n.png")
    s_path = png_path.with_name(f"{stem}_s.png")

    Image.fromarray(full_base, "RGBA").save(png_path)
    Image.fromarray(full_n, "RGBA").save(n_path)
    Image.fromarray(full_s, "RGBA").save(s_path)

    # Sync animated .mcmeta to _n.png.mcmeta and _s.png.mcmeta so Iris animates PBR maps in lockstep
    base_mcmeta = png_path.with_name(f"{png_path.name}.mcmeta")
    if base_mcmeta.exists():
        mc_bytes = base_mcmeta.read_bytes()
        n_path.with_name(f"{n_path.name}.mcmeta").write_bytes(mc_bytes)
        s_path.with_name(f"{s_path.name}.mcmeta").write_bytes(mc_bytes)

    return 64, n_frames


def main() -> None:
    parser = argparse.ArgumentParser(description="Upgrade IMPERIUM: AETERNUM textures to 64x64 HD + Toroidal LabPBR 1.3")
    parser.add_argument("--assets-dir", type=Path, default=DEFAULT_ASSETS_DIR, help="Path to assets/imperium directory")
    parser.add_argument("--only-vesta-new", action="store_true", help="Only generate VESTA's 14 new block 64x64 + LabPBR sets")
    args = parser.parse_args()

    block_dir = args.assets_dir / "textures/block"
    item_dir = args.assets_dir / "textures/item"

    vesta_files = generate_vesta_new_base_textures(block_dir)

    if args.only_vesta_new:
        for p in vesta_files:
            process_texture_png(p, is_item=False)
        print(f"VESTA 64x64 LABPBR 1.3 (--only-vesta-new): Generated {len(vesta_files)} new 64x64 block texture sets (_n/_s included) without touching existing textures.")
        return

    block_cnt = 0
    anim_cnt = 0
    for png in sorted(block_dir.glob("*.png")):
        if png.stem.endswith("_n") or png.stem.endswith("_s"):
            continue
        _, nf = process_texture_png(png, is_item=False)
        block_cnt += 1
        if nf > 1:
            anim_cnt += 1

    item_cnt = 0
    for png in sorted(item_dir.glob("*.png")):
        if png.stem.endswith("_n") or png.stem.endswith("_s"):
            continue
        _, nf = process_texture_png(png, is_item=True)
        item_cnt += 1
        if nf > 1:
            anim_cnt += 1

    print(
        f"UPGRADE 64x64 HD + TOROIDAL LABPBR 1.3 COMPLETE: "
        f"{block_cnt} blocks + {item_cnt} items = {block_cnt + item_cnt} unified 64x64 PBR triples "
        f"({anim_cnt} animated multi-frame .mcmeta strips)!"
    )


if __name__ == "__main__":
    main()
