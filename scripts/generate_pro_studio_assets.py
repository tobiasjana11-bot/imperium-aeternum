#!/usr/bin/env python3
"""
IMPERIUM: AETERNUM v1.2.0 — Custom OGG Sound Studio, Blockbench (.bbmodel) Exporter,
Animated .mcmeta Texture Strip Generator (with Iris LabPBR 1.3 multi-frame _n/_s),
and 8 Custom Roman Advancements (Erfolge) Generator.
"""

import base64
import io
import json
import math
import subprocess
import uuid
from pathlib import Path
import numpy as np
from scipy.signal import butter, filtfilt
from PIL import Image

ROOT = Path("/home/antigravity/imperium-aeternum")
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/imperium"
DATA = RES / "data/imperium"
BB_DIR = ROOT / "blockbench"

SR = 44100


def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


# ---------------------------------------------------------------------------
# 1. STUDIO AUDIO SYNTHESIS -> MASTERED MINECRAFT .OGG (VORBIS MONO)
# ---------------------------------------------------------------------------
def save_ogg(samples: np.ndarray, out_path: Path):
    out_path.parent.mkdir(parents=True, exist_ok=True)
    # Normalize peak to -1 dB
    peak = np.max(np.abs(samples)) + 1e-9
    norm = np.clip(samples / peak * 0.89, -1.0, 1.0)
    pcm = (norm * 32767.0).astype(np.int16)
    wav_tmp = out_path.with_suffix(".wav")
    import wave
    with wave.open(str(wav_tmp), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(pcm.tobytes())
    subprocess.run(
        ["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav_tmp),
         "-c:a", "libvorbis", "-q:a", "5", "-ac", "1", str(out_path)],
        check=True
    )
    wav_tmp.unlink()


def lowpass(sig, cutoff, order=4):
    b, a = butter(order, min(0.95, cutoff / (SR / 2)), btype="low")
    return filtfilt(b, a, sig)


def bandpass(sig, lo, hi, order=3):
    b, a = butter(order, [max(0.005, lo / (SR / 2)), min(0.95, hi / (SR / 2))], btype="band")
    return filtfilt(b, a, sig)


def synth_brass_note(t, f0, vibrato_hz=5.0, vibrato_depth=0.008):
    vib = 1.0 + vibrato_depth * np.sin(2 * np.pi * vibrato_hz * t)
    phase = np.cumsum(2 * np.pi * f0 * vib / SR)
    sig = (
        1.0 * np.sin(phase)
        + 0.65 * np.sin(2 * phase)
        + 0.42 * np.sin(3 * phase)
        + 0.25 * np.sin(4 * phase)
        + 0.14 * np.sin(5 * phase)
        + 0.08 * np.sin(6 * phase)
    )
    return sig


def generate_custom_sounds():
    sdir = ASSETS / "sounds"
    rng = np.random.default_rng(44)

    # 1. Roman / Carthaginian Bronze War Horn (deep epic brass swell)
    dur = 2.6
    t = np.linspace(0, dur, int(SR * dur), endpoint=False)
    pitch_env = 110.0 * (1.0 - 0.06 * np.exp(-t * 6.0)) * (1.0 + 0.03 * np.clip((t - 0.5) / 1.5, 0, 1))
    phase = np.cumsum(2 * np.pi * pitch_env / SR)
    horn = (
        np.sin(phase) + 0.72 * np.sin(2 * phase) + 0.48 * np.sin(3 * phase)
        + 0.30 * np.sin(4 * phase) + 0.16 * np.sin(5 * phase)
    )
    breath = bandpass(rng.normal(0, 0.15, len(t)), 400, 1400)
    env = np.minimum(1.0, t / 0.22) * np.exp(-np.maximum(0, t - 1.5) * 2.3)
    horn_sig = lowpass((horn + breath) * env, 1800)
    # Subtle arena reverb tail
    delay = int(0.11 * SR)
    horn_sig[delay:] += 0.32 * horn_sig[:-delay]
    save_ogg(horn_sig, sdir / "war_horn.ogg")

    # 2. Colosseum Arena Crowd Roar (layered stadium cheers + war drums)
    dur = 3.2
    t = np.linspace(0, dur, int(SR * dur), endpoint=False)
    noise = rng.normal(0, 1.0, len(t))
    crowd = (
        bandpass(noise, 220, 620) * 1.1
        + bandpass(rng.normal(0, 1.0, len(t)), 650, 1600) * 0.7
        + bandpass(rng.normal(0, 1.0, len(t)), 1600, 3200) * 0.3
    )
    swell = np.sin(np.pi * np.clip(t / dur, 0, 1)) ** 0.75 * (0.8 + 0.2 * np.sin(2 * np.pi * 1.3 * t))
    drums = np.zeros_like(t)
    for beat in (0.15, 0.55, 0.95, 1.35):
        bt = t - beat
        m = bt >= 0
        drums[m] += 0.9 * np.sin(2 * np.pi * (68 * np.exp(-bt[m] * 7.0)) * bt[m]) * np.exp(-bt[m] * 9.0)
    save_ogg(crowd * swell + drums * 0.85, sdir / "arena_crowd_roar.ogg")

    # 3. Carthaginian War Elephant Trumpet (piercing sweeping brass-like animal roar)
    dur = 2.1
    t = np.linspace(0, dur, int(SR * dur), endpoint=False)
    f_sweep = 260 + 480 * np.exp(-((t - 0.38) / 0.28) ** 2) - 90 * t
    mod = 1.0 + 0.08 * np.sin(2 * np.pi * 34 * t)
    ph = np.cumsum(2 * np.pi * np.maximum(90, f_sweep * mod) / SR)
    trump = np.tanh(2.4 * (np.sin(ph) + 0.6 * np.sin(2 * ph) + 0.35 * np.sin(3 * ph)))
    growl = bandpass(rng.normal(0, 0.35, len(t)), 300, 2200)
    env = np.minimum(1.0, t / 0.09) * np.exp(-np.maximum(0, t - 0.9) * 2.6)
    save_ogg(lowpass((trump + growl) * env, 2900), sdir / "elephant_trumpet.ogg")

    # 4. Arcus Temporis Portal Hum (mystical golden harmonic shimmer)
    dur = 2.4
    t = np.linspace(0, dur, int(SR * dur), endpoint=False)
    chord = (
        0.5 * np.sin(2 * np.pi * 146.83 * t)
        + 0.4 * np.sin(2 * np.pi * 220.0 * t + 0.5 * np.sin(2 * np.pi * 2.5 * t))
        + 0.3 * np.sin(2 * np.pi * 293.66 * t)
        + 0.2 * np.sin(2 * np.pi * 440.0 * t) * (0.6 + 0.4 * np.sin(2 * np.pi * 4.0 * t))
    )
    env = np.sin(np.pi * t / dur) ** 0.6
    save_ogg(lowpass(chord * env, 2400), sdir / "portal_hum.ogg")

    # 5. Gladius Steel-on-Scutum Clash (sharp metallic ring)
    dur = 0.75
    t = np.linspace(0, dur, int(SR * dur), endpoint=False)
    clang = (
        np.sin(2 * np.pi * 1120 * t) * np.exp(-t * 11)
        + 0.8 * np.sin(2 * np.pi * 1890 * t) * np.exp(-t * 14)
        + 0.6 * np.sin(2 * np.pi * 2740 * t) * np.exp(-t * 18)
        + 0.4 * np.sin(2 * np.pi * 3920 * t) * np.exp(-t * 22)
        + bandpass(rng.normal(0, 1.0, len(t)), 900, 5200) * np.exp(-t * 36)
    )
    save_ogg(clang, sdir / "gladius_clash.ogg")

    # 6. Imperial Triumph Fanfare (3-note Roman brass triad D4 -> F#4 -> A4 -> D5!)
    dur = 2.8
    t = np.linspace(0, dur, int(SR * dur), endpoint=False)
    fanfare = np.zeros_like(t)
    notes = [(0.0, 0.42, 293.66), (0.38, 0.42, 369.99), (0.76, 0.42, 440.0), (1.14, 1.60, 587.33)]
    for start, length, freq in notes:
        mask = (t >= start) & (t < start + length)
        nt = t[mask] - start
        nenv = np.minimum(1.0, nt / 0.05) * np.exp(-np.maximum(0, nt - length * 0.55) * 3.0)
        fanfare[mask] += synth_brass_note(nt, freq) * nenv
        fanfare[mask] += 0.45 * synth_brass_note(nt, freq * 0.5) * nenv
    fanfare = lowpass(fanfare, 3200)
    d2 = int(0.14 * SR)
    fanfare[d2:] += 0.28 * fanfare[:-d2]
    save_ogg(fanfare, sdir / "triumph_fanfare.ogg")

    # Write sounds.json
    write_json(ASSETS / "sounds.json", {
        "war_horn": {"subtitle": "subtitles.imperium.war_horn", "sounds": ["imperium:war_horn"]},
        "arena_crowd_roar": {"subtitle": "subtitles.imperium.arena_crowd_roar", "sounds": ["imperium:arena_crowd_roar"]},
        "elephant_trumpet": {"subtitle": "subtitles.imperium.elephant_trumpet", "sounds": ["imperium:elephant_trumpet"]},
        "portal_hum": {"subtitle": "subtitles.imperium.portal_hum", "sounds": ["imperium:portal_hum"]},
        "gladius_clash": {"subtitle": "subtitles.imperium.gladius_clash", "sounds": ["imperium:gladius_clash"]},
        "triumph_fanfare": {"subtitle": "subtitles.imperium.triumph_fanfare", "sounds": ["imperium:triumph_fanfare"]},
    })


# ---------------------------------------------------------------------------
# 2. ANIMATED .MCMETA TEXTURE STRIPS (WITH SYNCED LABPBR 1.3 _n & _s STRIPS!)
# ---------------------------------------------------------------------------
def animate_block_strip(name: str, frames: int, frametime: int, shift_mode: str):
    bdir = ASSETS / "textures/block"
    for suffix in ("", "_n", "_s"):
        p = bdir / f"{name}{suffix}.png"
        base = Image.open(p).convert("RGBA")
        # If already animated strip, take top 32x32 frame
        base = base.crop((0, 0, 32, 32))
        strip = Image.new("RGBA", (32, 32 * frames))
        for f in range(frames):
            frame_im = Image.new("RGBA", (32, 32))
            src = base.load()
            dst = frame_im.load()
            phase = 2 * math.pi * f / frames
            for y in range(32):
                for x in range(32):
                    if shift_mode == "scroll":
                        sy = (y + f * (32 // frames)) % 32
                        sx = (x + int(math.sin(phase + y * 0.2) * 1.5)) % 32
                        r, g, b, a = src[sx, sy]
                    elif shift_mode == "fire":
                        sy = (y + (f * 3 if y < 10 else 0)) % 32
                        r, g, b, a = src[x, sy]
                        if suffix == "" and y < 10:
                            pulse = int(math.sin(phase + x * 0.5) * 18)
                            r = max(0, min(255, r + pulse))
                            g = max(0, min(255, g + pulse // 2))
                    else:  # pulse ore
                        r, g, b, a = src[x, y]
                        if suffix == "" and r > 150:
                            pulse = int(math.sin(phase) * 20)
                            r = max(0, min(255, r + pulse))
                            g = max(0, min(255, g + pulse))
                        elif suffix == "_s" and a < 255:
                            a = max(40, min(250, a + int(math.sin(phase) * 40)))
                    dst[x, y] = (r, g, b, a)
            strip.paste(frame_im, (0, f * 32))
        strip.save(p, "PNG")
        write_json(bdir / f"{name}{suffix}.png.mcmeta", {
            "animation": {"interpolate": True, "frametime": frametime}
        })


# ---------------------------------------------------------------------------
# 3. REAL BLOCKBENCH (.bbmodel) PROJECT FILES FOR EVERY 3D MODEL!
# ---------------------------------------------------------------------------
def export_bbmodel_from_geo(model_name: str, geo_path: Path, anim_path: Path, tex_path: Path):
    geo = json.loads(geo_path.read_text(encoding="utf-8"))["minecraft:geometry"][0]
    anim_data = json.loads(anim_path.read_text(encoding="utf-8")).get("animations", {})
    tex_b64 = base64.b64encode(tex_path.read_bytes()).decode("ascii")
    tex_w = geo["description"]["texture_width"]
    tex_h = geo["description"]["texture_height"]

    elements = []
    groups_by_name = {}
    outliner_roots = []

    for bone in geo.get("bones", []):
        g_uuid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"{model_name}.bone.{bone['name']}"))
        grp = {
            "name": bone["name"],
            "origin": bone.get("pivot", [0, 0, 0]),
            "color": 0,
            "uuid": g_uuid,
            "export": True,
            "isOpen": True,
            "locked": False,
            "visibility": True,
            "autouv": 0,
            "children": []
        }
        groups_by_name[bone["name"]] = (grp, bone.get("parent"))

        for idx, c in enumerate(bone.get("cubes", [])):
            e_uuid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"{model_name}.{bone['name']}.cube.{idx}"))
            ox, oy, oz = c["origin"]
            sx, sy, sz = c["size"]
            uv = c.get("uv", [0, 0])
            elements.append({
                "name": f"{bone['name']}_cube_{idx}",
                "box_uv": True,
                "rescale": False,
                "locked": False,
                "from": [ox, oy, oz],
                "to": [ox + sx, oy + sy, oz + sz],
                "autouv": 0,
                "color": idx % 8,
                "origin": bone.get("pivot", [0, 0, 0]),
                "uv_offset": uv,
                "type": "cube",
                "uuid": e_uuid
            })
            grp["children"].append(e_uuid)

    for bname, (grp, parent) in groups_by_name.items():
        if parent and parent in groups_by_name:
            groups_by_name[parent][0]["children"].append(grp)
        else:
            outliner_roots.append(grp)

    bb_animations = []
    for aname, adata in anim_data.items():
        animators = {}
        for bname, channels in adata.get("bones", {}).items():
            if bname not in groups_by_name:
                continue
            g_uuid = groups_by_name[bname][0]["uuid"]
            kfs = []
            for ch_name, frames_map in channels.items():
                for ts, vec in frames_map.items():
                    kfs.append({
                        "channel": ch_name,
                        "data_points": [{"x": str(vec[0]), "y": str(vec[1]), "z": str(vec[2])}],
                        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"{model_name}.{aname}.{bname}.{ch_name}.{ts}")),
                        "time": float(ts),
                        "color": -1,
                        "interpolation": "linear"
                    })
            animators[g_uuid] = {"name": bname, "type": "bone", "keyframes": kfs}
        bb_animations.append({
            "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"{model_name}.anim.{aname}")),
            "name": aname,
            "loop": "loop" if adata.get("loop") else "once",
            "override": False,
            "length": adata.get("animation_length", 1.0),
            "snapping": 24,
            "selected": False,
            "animators": animators
        })

    bbmodel = {
        "meta": {"format_version": "4.10", "model_format": "bedrock", "box_uv": True},
        "name": model_name,
        "model_identifier": f"geometry.{model_name}",
        "visible_box": [3, 3, 0],
        "variable_placeholders": "",
        "resolution": {"width": tex_w, "height": tex_h},
        "elements": elements,
        "outliner": outliner_roots,
        "textures": [{
            "path": f"{model_name}.png",
            "name": f"{model_name}.png",
            "folder": "entity",
            "namespace": "imperium",
            "id": "0",
            "particle": False,
            "render_mode": "default",
            "visible": True,
            "mode": "bitmap",
            "saved": True,
            "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"{model_name}.tex.0")),
            "source": f"data:image/png;base64,{tex_b64}"
        }],
        "animations": bb_animations
    }
    write_json(BB_DIR / f"{model_name}.bbmodel", bbmodel)


# ---------------------------------------------------------------------------
# 4. 8 CUSTOM ROMAN ADVANCEMENTS (INGAME ERFOLGE!)
# ---------------------------------------------------------------------------
def generate_advancements():
    adv_dir = DATA / "advancement"
    advs = {
        "root": {
            "display": {
                "icon": {"id": "imperium:gladius"},
                "title": "IMPERIUM: AETERNUM",
                "description": "Erhalte den Codex Imperii und betritt das Zeitalter des Antiken Roms!",
                "background": "imperium:textures/block/travertine_bricks.png",
                "frame": "task",
                "show_toast": True,
                "announce_to_chat": False
            },
            "criteria": {"codex": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "imperium:codex_imperii"}]}}}
        },
        "craft_gladius": {
            "parent": "imperium:root",
            "display": {"icon": {"id": "imperium:gladius"}, "title": "Veni, Vidi, Vici", "description": "Schmiede oder erbeute einen Römischen Gladius.", "frame": "task"},
            "criteria": {"has_gladius": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "imperium:gladius"}]}}}
        },
        "enter_antiquitas": {
            "parent": "imperium:root",
            "display": {"icon": {"id": "imperium:ignis_vestae"}, "title": "Arcus Temporis", "description": "Betritt die Antike Dimension (imperium:antiquitas).", "frame": "goal"},
            "criteria": {"entered": {"trigger": "minecraft:changed_dimension", "conditions": {"to": "imperium:antiquitas"}}}
        },
        "arena_challenger": {
            "parent": "imperium:craft_gladius",
            "display": {"icon": {"id": "imperium:edict_bronze"}, "title": "Ave Caesar!", "description": "Erhalte ein Gladiatoren-Edikt für das Kolosseum.", "frame": "task"},
            "criteria": {"edict": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "imperium:edict_bronze"}]}}}
        },
        "primus_palus": {
            "parent": "imperium:arena_challenger",
            "display": {"icon": {"id": "imperium:primus_palus_gladius"}, "title": "Primus Palus", "description": "Besiege Maximus in der Arena und erringe den Goldenen Gladius!", "frame": "challenge"},
            "criteria": {"blade": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "imperium:primus_palus_gladius"}]}}}
        },
        "hannibal_ad_portas": {
            "parent": "imperium:arena_challenger",
            "display": {"icon": {"id": "imperium:carthage_war_horn"}, "title": "Hannibal ad Portas", "description": "Erbeute das Kriegshorn von Karthago vom 3D-Kriegselefanten!", "frame": "challenge"},
            "criteria": {"horn": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "imperium:carthage_war_horn"}]}}}
        },
        "corona_aurea": {
            "parent": "imperium:primus_palus",
            "display": {"icon": {"id": "imperium:corona_aurea"}, "title": "Triumphator", "description": "Kröne dich mit der legendären Corona Aurea!", "frame": "challenge"},
            "criteria": {"crown": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "imperium:corona_aurea"}]}}}
        },
        "orichalcum_smith": {
            "parent": "imperium:enter_antiquitas",
            "display": {"icon": {"id": "imperium:orichalcum_ingot"}, "title": "Feuer des Vesuv", "description": "Schmelze deinen ersten Barren aus antikem Orichalcum.", "frame": "goal"},
            "criteria": {"ingot": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "imperium:orichalcum_ingot"}]}}}
        }
    }
    for name, obj in advs.items():
        write_json(adv_dir / f"{name}.json", obj)


def update_lang_subtitles():
    sub_de = {
        "subtitles.imperium.war_horn": "Antikes Kriegshorn erschallt",
        "subtitles.imperium.arena_crowd_roar": "Kolosseum-Publikum tobt",
        "subtitles.imperium.elephant_trumpet": "Kriegselefant trompetet",
        "subtitles.imperium.portal_hum": "Arcus Temporis summt",
        "subtitles.imperium.gladius_clash": "Gladius trifft auf Scutum",
        "subtitles.imperium.triumph_fanfare": "Römische Triumph-Fanfare",
        "key.imperium.config": "IMPERIUM Einstellungen öffnen"
    }
    sub_en = {
        "subtitles.imperium.war_horn": "Ancient war horn blows",
        "subtitles.imperium.arena_crowd_roar": "Colosseum crowd roars",
        "subtitles.imperium.elephant_trumpet": "War elephant trumpets",
        "subtitles.imperium.portal_hum": "Arcus Temporis hums",
        "subtitles.imperium.gladius_clash": "Gladius clashes on shield",
        "subtitles.imperium.triumph_fanfare": "Roman triumph fanfare",
        "key.imperium.config": "Open IMPERIUM Settings"
    }
    for fname, extra in (("de_de.json", sub_de), ("en_us.json", sub_en)):
        p = ASSETS / "lang" / fname
        data = json.loads(p.read_text(encoding="utf-8"))
        data.update(extra)
        write_json(p, data)


def main():
    generate_custom_sounds()
    animate_block_strip("antiquitas_portal", frames=8, frametime=3, shift_mode="scroll")
    animate_block_strip("roman_brazier", frames=4, frametime=3, shift_mode="fire")
    animate_block_strip("orichalcum_ore", frames=4, frametime=6, shift_mode="pulse")
    export_bbmodel_from_geo(
        "war_elephant",
        ASSETS / "geo/war_elephant.geo.json",
        ASSETS / "animations/war_elephant.animation.json",
        ASSETS / "textures/entity/war_elephant.png",
    )
    export_bbmodel_from_geo(
        "primus_palus",
        ASSETS / "geo/primus_palus.geo.json",
        ASSETS / "animations/primus_palus.animation.json",
        ASSETS / "textures/entity/primus_palus.png",
    )
    generate_advancements()
    update_lang_subtitles()
    print("SUCCESS v1.2.0 PRO-STUDIO: Generated 6 custom .ogg sounds + sounds.json, 3 animated .mcmeta LabPBR strips, 2 Blockbench .bbmodel projects, and 8 Roman Advancements!")


if __name__ == "__main__":
    main()
