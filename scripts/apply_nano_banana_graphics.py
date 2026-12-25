#!/usr/bin/env python3
"""
Gemini Nano Banana 3 High-Detail Graphics Pipeline for IMPERIUM: AETERNUM (Minecraft 1.21.4 Fabric + Iris LabPBR 1.3).
Processes high-resolution Nano Banana 3 masters into:
1. 512x512 Mod Icon (`assets/imperium/icon.png`), `pack.png`, and `docs/assets/icon.png`
2. 256x256 Advancement Marble Bas-Relief Background (`textures/gui/advancements/roman_marble_relief_bg.png`)
3. High-DPI Ingame GUI Panels + `.png.mcmeta` (`blur: true, clamp: true`):
   - `textures/gui/cursus_honorum_bg.png` (1024x576)
   - `textures/gui/codex_imperii_book.png` (1024x682)
   - `textures/gui/config_tablet.png` (1024x768)
   - `textures/gui/codex/chapter_01..05.png` (512x512 illustrated plates)
4. 7 Data-Driven 1.21.4 High-Res Roman Pompeii Wall Frescoes & Mosaics (`painting_variant`, 256px/block):
   - `fresco_hannibal_alps` (4x2 = 1024x512)
   - `fresco_colosseum` (4x2 = 1024x512)
   - `fresco_caesar_rubicon` (4x2 = 1024x512)
   - `fresco_egypt_nile_fleet` (4x2 = 1024x512)
   - `fresco_teutoburg` (4x2 = 1024x512)
   - `mosaic_cave_canem` (2x2 = 512x512)
   - `mosaic_spqr_aquila` (2x2 = 512x512)
5. Zero-Blur 64x64 Seamless HD Signature Block Textures (`roman_mosaic`, `travertine_bricks`, `carrara_marble`)
   with Post-Downsample Toroidal LabPBR 1.3 `_n.png` (Normal/AO/Height) and `_s.png` (Smoothness/F0/Emission=255).
6. Website & Top-10 Showcase Gallery exports (`docs/assets/`).
"""

import json
import math
import shutil
from pathlib import Path
import numpy as np
from PIL import Image, ImageEnhance, ImageFilter

ART = Path("/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/679ddc6f-a89e-4575-b868-991d81485d42")
ROOT = Path("/home/antigravity/imperium-aeternum")
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/imperium"
DATA = RES / "data/imperium"
DOCS_ASSETS = ROOT / "docs/assets"

SOURCES = {
    "icon": ART / "nb_mod_icon_crest_1798218071535.jpg",
    "gui_cursus": ART / "nb_gui_cursus_honorum_tablet_1798218068830.jpg",
    "gui_codex": ART / "nb_gui_codex_parchment_spread_1798218069209.jpg",
    "gui_config": ART / "nb_gui_config_wax_tablet_1798218407190.jpg",
    "fresco_hannibal": ART / "nb_fresco_hannibal_alps_1798218078185.jpg",
    "fresco_colosseum": ART / "nb_fresco_colosseum_triumph_1798218142945.jpg",
    "fresco_rubicon": ART / "nb_fresco_caesar_rubicon_1798218199168.jpg",
    "fresco_nile": ART / "nb_fresco_nile_trireme_1798218196173.jpg",
    "fresco_teutoburg": ART / "nb_fresco_teutoburg_battle_1798218417831.jpg",
    "mosaic_canem": ART / "nb_mosaic_cave_canem_1798218445016.jpg",
    "tex_mosaic_aquila": ART / "nb_tex_roman_mosaic_aquila_1798218261706.jpg",
    "tex_travertine_frieze": ART / "nb_tex_travertine_frieze_1798218261572.jpg",
    "tex_carrara_relief": ART / "nb_tex_carrara_marble_basrelief_1798218447759.jpg",
    "hero_top10": ART / "nb_modrinth_top10_hero_1798218230022.jpg",
    "worldgen_empires": ART / "nb_worldgen_empires_showcase_1798218227322.jpg",
}


def center_crop_aspect(img: Image.Image, target_w: int, target_h: int) -> Image.Image:
    w, h = img.size
    target_ratio = target_w / target_h
    cur_ratio = w / h
    if cur_ratio > target_ratio:
        new_w = int(round(h * target_ratio))
        left = (w - new_w) // 2
        img = img.crop((left, 0, left + new_w, h))
    elif cur_ratio < target_ratio:
        new_h = int(round(w / target_ratio))
        top = (h - new_h) // 2
        img = img.crop((0, top, w, top + new_h))
    return img.resize((target_w, target_h), Image.Resampling.LANCZOS)


def write_gui_mcmeta(png_path: Path) -> None:
    mcmeta = png_path.with_name(png_path.name + ".mcmeta")
    mcmeta.write_text(json.dumps({"texture": {"blur": True, "clamp": True}}, indent=2) + "\n", encoding="utf-8")


def make_torus_seamless(img: Image.Image, blend_frac: float = 0.14) -> Image.Image:
    """Smooth wrap-around seam synthesis before HD downsampling."""
    arr = np.asarray(img.convert("RGB"), dtype=np.float32)
    h, w, _ = arr.shape
    shifted = np.roll(np.roll(arr, h // 2, axis=0), w // 2, axis=1)
    bw = max(4, int(min(h, w) * blend_frac))
    wy = np.ones(h, dtype=np.float32)
    wx = np.ones(w, dtype=np.float32)
    cy, cx = h // 2, w // 2
    for dy in range(-bw, bw + 1):
        t = abs(dy) / bw
        wy[(cy + dy) % h] = 0.5 + 0.5 * math.cos(math.pi * (1.0 - t)) if t < 1.0 else 1.0
    for dx in range(-bw, bw + 1):
        t = abs(dx) / bw
        wx[(cx + dx) % w] = 0.5 + 0.5 * math.cos(math.pi * (1.0 - t)) if t < 1.0 else 1.0
    mask = np.minimum(wy[:, None], wx[None, :])[..., None]
    out = shifted * mask + arr * (1.0 - mask)
    out = np.roll(np.roll(out, -(h // 2), axis=0), -(w // 2), axis=1)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGB")


def build_64x_labpbr_from_master(src_path: Path, out_stem: str, smoothness: int, f0: int, gold_detect: bool = False) -> None:
    """Zero-blur 2-stage downsample to 64x64 + post-downsample toroidal LabPBR 1.3 _n.png and _s.png."""
    im = Image.open(src_path).convert("RGB")
    seamless = make_torus_seamless(im)
    mid = seamless.resize((256, 256), Image.Resampling.BOX)
    hd = mid.resize((64, 64), Image.Resampling.HAMMING)
    hd = ImageEnhance.Sharpness(hd).enhance(1.35)
    hd_rgba = hd.convert("RGBA")

    block_dir = ASSETS / "textures/block"
    base_out = block_dir / f"{out_stem}.png"
    n_out = block_dir / f"{out_stem}_n.png"
    s_out = block_dir / f"{out_stem}_s.png"
    hd_rgba.save(base_out)

    rgb = np.asarray(hd, dtype=np.float32)
    r, g, b = rgb[:, :, 0], rgb[:, :, 1], rgb[:, :, 2]
    lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0

    # Toroidal Sobel height -> crisp 64x64 tangent-space normals
    h_map = np.clip(lum, 0.04, 1.0)
    dx = (np.roll(h_map, -1, axis=1) - np.roll(h_map, 1, axis=1)) * 2.4
    dy = (np.roll(h_map, -1, axis=0) - np.roll(h_map, 1, axis=0)) * 2.4
    nx = -dx
    ny = -dy
    nz = np.ones_like(nx)
    norm = np.sqrt(nx * nx + ny * ny + nz * nz)
    nx, ny, nz = nx / norm, ny / norm, nz / norm

    nr = np.clip((nx * 0.5 + 0.5) * 255.0, 0, 255).astype(np.uint8)
    ng = np.clip((ny * 0.5 + 0.5) * 255.0, 0, 255).astype(np.uint8)
    ao = np.clip(165.0 + lum * 90.0, 145, 255).astype(np.uint8)
    nh = np.clip(lum * 254.0 + 1.0, 1, 255).astype(np.uint8)  # LabPBR: alpha 1..255, never 0
    Image.fromarray(np.stack([nr, ng, ao, nh], axis=-1), "RGBA").save(n_out)

    # Discrete F0 / Smoothness (LabPBR 1.3: alpha=255 means NO emission!)
    sr = np.clip(smoothness + (lum - 0.5) * 28.0, 18, 245).astype(np.uint8)
    sg = np.full((64, 64), f0, dtype=np.uint8)
    if gold_detect:
        is_gold = (r > 165) & (g > 125) & (b < 115) & ((r - b) > 65)
        sg[is_gold] = 255  # Gold metal ID in LabPBR 1.3
        sr[is_gold] = 218
    sb = np.full((64, 64), 70, dtype=np.uint8)
    sa = np.full((64, 64), 255, dtype=np.uint8)
    Image.fromarray(np.stack([sr, sg, sb, sa], axis=-1), "RGBA").save(s_out)


def main() -> None:
    for k, p in SOURCES.items():
        if not p.exists():
            raise FileNotFoundError(f"Missing Nano Banana 3 source {k}: {p}")

    # 1. 512x512 Mod Icon & pack.png
    icon_im = center_crop_aspect(Image.open(SOURCES["icon"]).convert("RGBA"), 512, 512)
    icon_im = ImageEnhance.Sharpness(icon_im).enhance(1.15)
    icon_im.save(ASSETS / "icon.png")
    icon_im.save(RES / "pack.png")
    DOCS_ASSETS.mkdir(parents=True, exist_ok=True)
    icon_im.save(DOCS_ASSETS / "icon.png")

    # 2. Advancement Marble Bas-Relief Background
    adv_dir = ASSETS / "textures/gui/advancements"
    adv_dir.mkdir(parents=True, exist_ok=True)
    adv_bg = make_torus_seamless(Image.open(SOURCES["tex_carrara_relief"])).resize((256, 256), Image.Resampling.LANCZOS)
    # Darken gently so advancement icons pop cleanly
    adv_bg = ImageEnhance.Brightness(adv_bg).enhance(0.45)
    adv_bg.convert("RGBA").save(adv_dir / "roman_marble_relief_bg.png")

    root_adv_path = DATA / "advancement/root.json"
    root_adv = json.loads(root_adv_path.read_text(encoding="utf-8"))
    root_adv["display"]["background"] = "imperium:textures/gui/advancements/roman_marble_relief_bg.png"
    root_adv_path.write_text(json.dumps(root_adv, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # 3. High-DPI Ingame GUI Panels + Codex Chapter Plates
    gui_dir = ASSETS / "textures/gui"
    codex_dir = gui_dir / "codex"
    codex_dir.mkdir(parents=True, exist_ok=True)

    cursus_png = gui_dir / "cursus_honorum_bg.png"
    center_crop_aspect(Image.open(SOURCES["gui_cursus"]).convert("RGBA"), 1024, 576).save(cursus_png)
    write_gui_mcmeta(cursus_png)

    codex_png = gui_dir / "codex_imperii_book.png"
    center_crop_aspect(Image.open(SOURCES["gui_codex"]).convert("RGBA"), 1024, 682).save(codex_png)
    write_gui_mcmeta(codex_png)

    config_png = gui_dir / "config_tablet.png"
    center_crop_aspect(Image.open(SOURCES["gui_config"]).convert("RGBA"), 1024, 768).save(config_png)
    write_gui_mcmeta(config_png)

    chapter_sources = [
        ("chapter_01.png", SOURCES["hero_top10"]),
        ("chapter_02.png", SOURCES["worldgen_empires"]),
        ("chapter_03.png", SOURCES["fresco_colosseum"]),
        ("chapter_04.png", SOURCES["fresco_rubicon"]),
        ("chapter_05.png", SOURCES["fresco_nile"]),
    ]
    for fname, src in chapter_sources:
        cp = codex_dir / fname
        center_crop_aspect(Image.open(src).convert("RGBA"), 512, 512).save(cp)
        write_gui_mcmeta(cp)

    # 4. 7 Data-Driven 1.21.4 Roman Wall Frescoes & Mosaics (256px per block!)
    paint_tex_dir = ASSETS / "textures/painting"
    paint_data_dir = DATA / "painting_variant"
    paint_tag_dir = RES / "data/minecraft/tags/painting_variant"
    paint_tex_dir.mkdir(parents=True, exist_ok=True)
    paint_data_dir.mkdir(parents=True, exist_ok=True)
    paint_tag_dir.mkdir(parents=True, exist_ok=True)

    paintings = [
        ("fresco_hannibal_alps", SOURCES["fresco_hannibal"], 4, 2, "Hannibal überquert die Alpen", "Hannibal Crossing the Alps", "Officina Pompeiana"),
        ("fresco_colosseum", SOURCES["fresco_colosseum"], 4, 2, "Triumph im Amphitheater", "Triumph in the Colosseum", "Officina Flavia"),
        ("fresco_caesar_rubicon", SOURCES["fresco_rubicon"], 4, 2, "Alea Iacta Est — Rubikon", "Alea Iacta Est — The Rubicon", "Officina Iulia"),
        ("fresco_egypt_nile_fleet", SOURCES["fresco_nile"], 4, 2, "Flotte am Pharos von Alexandria", "Triremes at Pharos of Alexandria", "Officina Alexandrina"),
        ("fresco_teutoburg", SOURCES["fresco_teutoburg"], 4, 2, "Schlacht im Teutoburger Wald", "Battle of the Teutoburg Forest", "Officina Germanica"),
        ("mosaic_cave_canem", SOURCES["mosaic_canem"], 2, 2, "Cave Canem (Pompeji-Mosaik)", "Cave Canem (Pompeii Mosaic)", "Domus Poetae Tragici"),
        ("mosaic_spqr_aquila", SOURCES["tex_mosaic_aquila"], 2, 2, "Aquila Imperii Mosaik", "Aquila Imperii Mosaic", "Senatus Populusque Romanus"),
    ]

    placeable_ids = []
    de_path = ASSETS / "lang/de_de.json"
    en_path = ASSETS / "lang/en_us.json"
    de_lang = json.loads(de_path.read_text(encoding="utf-8"))
    en_lang = json.loads(en_path.read_text(encoding="utf-8"))

    for pid, src, bw, bh, title_de, title_en, author in paintings:
        px_w, px_h = bw * 256, bh * 256
        pim = center_crop_aspect(Image.open(src).convert("RGBA"), px_w, px_h)
        pim = ImageEnhance.Sharpness(pim).enhance(1.12)
        pim.save(paint_tex_dir / f"{pid}.png")

        title_key = f"painting.imperium.{pid}.title"
        author_key = f"painting.imperium.{pid}.author"
        de_lang[title_key] = title_de
        en_lang[title_key] = title_en
        de_lang[author_key] = author
        en_lang[author_key] = author

        variant_json = {
            "asset_id": f"imperium:{pid}",
            "width": bw,
            "height": bh,
            "title": {"translate": title_key, "color": "gold"},
            "author": {"translate": author_key, "color": "gray"},
        }
        (paint_data_dir / f"{pid}.json").write_text(json.dumps(variant_json, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        placeable_ids.append(f"imperium:{pid}")

    (paint_tag_dir / "placeable.json").write_text(
        json.dumps({"replace": False, "values": placeable_ids}, indent=2) + "\n", encoding="utf-8"
    )
    de_path.write_text(json.dumps(de_lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    en_path.write_text(json.dumps(en_lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # 5. Seamless 64x64 HD Signature Block Textures + Sharp LabPBR 1.3 (_n.png / _s.png)
    build_64x_labpbr_from_master(SOURCES["tex_mosaic_aquila"], "roman_mosaic", smoothness=176, f0=16, gold_detect=True)
    build_64x_labpbr_from_master(SOURCES["tex_travertine_frieze"], "travertine_bricks", smoothness=108, f0=10, gold_detect=False)
    build_64x_labpbr_from_master(SOURCES["tex_carrara_relief"], "carrara_marble", smoothness=210, f0=20, gold_detect=False)

    # 6. Copy Top-10 Nano Banana 3 Showcase Photos into docs/assets/
    shutil.copy2(SOURCES["hero_top10"], DOCS_ASSETS / "nb_hero_top10.jpg")
    shutil.copy2(SOURCES["worldgen_empires"], DOCS_ASSETS / "nb_worldgen_empires.jpg")
    shutil.copy2(SOURCES["fresco_teutoburg"], DOCS_ASSETS / "nb_fresco_teutoburg.jpg")
    shutil.copy2(SOURCES["fresco_hannibal"], DOCS_ASSETS / "nb_fresco_hannibal.jpg")
    shutil.copy2(SOURCES["mosaic_canem"], DOCS_ASSETS / "nb_mosaic_cave_canem.jpg")

    print("NANO BANANA 3 GRAPHICS PIPELINE APPLIED: 512x512 icon.png + pack.png, 3 High-DPI GUI panels + 5 Codex plates, 7 custom 1.21.4 fresco/mosaic paintings, 3 seamless 64x64 LabPBR 1.3 block sets, and website showcase photos!")


if __name__ == "__main__":
    main()
