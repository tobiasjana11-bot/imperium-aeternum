# 🏛️ IMPERIUM: AETERNUM v2.0.0 — Top-10 Chart Edition (Minecraft 1.21.4 · Fabric)

[![Minecraft 1.21.4](https://img.shields.io/badge/Minecraft-1.21.4-e5b84b?style=for-the-badge)](https://github.com/tobiasjana11-bot/imperium-aeternum/releases/tag/v2.0.0)
[![Fabric](https://img.shields.io/badge/Loader-Fabric-b8282c?style=for-the-badge)](https://fabricmc.net/)
[![Version v2.0.0](https://img.shields.io/badge/Release-v2.0.0%2B1.21.4-46b874?style=for-the-badge)](https://raw.githubusercontent.com/tobiasjana11-bot/imperium-aeternum/main/releases/imperium-aeternum-2.0.0%2B1.21.4.jar)
[![License: MIT](https://img.shields.io/badge/Modpack_Permission-MIT_Allowed-f7d77e?style=for-the-badge)](#)

**IMPERIUM: AETERNUM v2.0.0 — Top-10 Chart Edition** is a flagship Ancient Rome & Mediterranean Antiquity overhaul for **Minecraft Java Edition 1.21.4 (Fabric)**. Journey through the **Arcus Temporis** into **`imperium:antiquitas`**, explore **10 natural worldgen empires** across **13 handcrafted biomes**, negotiate alliances via **5-tier *Foedus & Fama* diplomacy**, command an **8-soldier *Contubernium* cohort (`[R]`)**, battle **3D GeckoLib 4 bosses** in procedural **Colosseum Amphitheaters**, ride a **3-seat Howdah War Elephant** or **Roman Quadriga Chariot**, age **Terroir *Falernian* wine**, hang **7 Pompeii frescoes & mosaics (256px/block)**, and customize **12 dyeable & trimmable HD armor sets** with native **64x HD + Iris Shaders LabPBR 1.3** support.

- ⬇ **Direct `.jar` Download (`v2.0.0+1.21.4`):** [`imperium-aeternum-2.0.0+1.21.4.jar`](https://raw.githubusercontent.com/tobiasjana11-bot/imperium-aeternum/main/releases/imperium-aeternum-2.0.0%2B1.21.4.jar)
- 🏷️ **GitHub Release `v2.0.0`:** https://github.com/tobiasjana11-bot/imperium-aeternum/releases/tag/v2.0.0
- 🌐 **Interactive 3D Website (Iris Slider, 4× 3D GeckoLib Viewer, Armor Dye Studio & Talent Sim):** https://tobiasjana11-bot.github.io/imperium-aeternum/

---

## 📦 Installation & Optional Integrations (Minecraft 1.21.4 · Fabric)

1. Install **Fabric Loader** (`>= 0.16.0`) for **Minecraft 1.21.4**.
2. Place these **3 required `.jar` files** into `.minecraft/mods/`:
   - **[`imperium-aeternum-2.0.0+1.21.4.jar`](https://raw.githubusercontent.com/tobiasjana11-bot/imperium-aeternum/main/releases/imperium-aeternum-2.0.0%2B1.21.4.jar)** *(64x HD + Native Iris LabPBR 1.3)*
   - **[Fabric API (`1.21.4`)](https://modrinth.com/mod/fabric-api)**
   - **[GeckoLib 4 (`4.8.5+` for 1.21.4 Fabric)](https://modrinth.com/mod/geckolib)**
3. **Optional Recommended Integrations:**
   - **[Sodium](https://modrinth.com/mod/sodium) + [Iris Shaders](https://modrinth.com/mod/iris)** with **Complementary / Bliss / BSL** (*enable Integrated PBR / LabPBR in shader options for automatic marble reflections, F0 metal speculars & emissive bloom!*)
   - **[ModMenu](https://modrinth.com/mod/modmenu)** (*direct access to the `Tabula Cerata` settings screen*)
   - **[Better Combat](https://modrinth.com/mod/better-combat)** (*native weapon attributes for Gladius, Spatha, Pilum, Falx, Khopesh, Tridens, Hasta & more*)
4. Launch Minecraft 1.21.4! On first join you automatically receive the **`Codex Imperii`** guidebook.

---

## 🌍 10 Natural Worldgen Empires & 13 Biomes (`imperium:antiquitas`)

In addition to the Overworld **Ruined Roman Triumphal Arch (`overworld_ruined_arcus`)**, each empire generates its own monumental landmark structure in `imperium:antiquitas`:

| # | Empire / Faction | Worldgen Landmark Structure | Home Biome(s) | Initial *Foedus* & Signature Units |
| :-: | :--- | :--- | :--- | :--- |
| 1 | **SPQR (Roman Empire)** | Roman Legionary Fortress (`spqr_castrum`) | `latium_plains`, `tuscan_cypress_hills`, `vesuvius_basalt_peaks` | **Allied** · Legionary, Centurion, **3D Roman Quadriga**, Golden *Aquila* |
| 2 | **Carthage (Punic Empire)** | Punic Harbor Emporium (`carthage_cothon`) | `punic_dunes`, `mare_nostrum` | **Neutral (*Peregrinus*)** · Punic Spearman, **3D War Elephant (3-Seat Howdah)** |
| 3 | **Germania Magna** | Germanic Mead Hall & Thingstead (`germanic_thing`) | `teutoburg_forest` | **Neutral (*Peregrinus*)** · Germanic Berserker (Enrage <50% HP), Francisca |
| 4 | **Gallia & Celts** | Celtic Stone Circle Sanctuary (`celtic_nemeton`) | `celtic_highlands` | **Neutral (*Peregrinus*)** · Celtic Warrior, Celtic Druid (AoE healer), Carnyx |
| 5 | **Parthia & Sassanids** | Parthian Eternal Fire Temple (`parthian_atashgah`) | `parthian_steppe` | **Neutral (*Peregrinus*)** · Heavy Parthian Cataphract, Composite Bow |
| 6 | **Ptolemaic Egypt** | Egyptian Temple Pylon & Nilometer (`egyptian_pylon`) | `nile_delta` | **Neutral (*Peregrinus*)** · Egyptian Khopesh Guardian, Pharaoh Armor |
| 7 | **Hellas / Magna Graecia** | Hellenic Marble Peripteros (`hellas_acropolis`) | `aegean_coast` | **Neutral (*Peregrinus*)** · Greek Hoplite, Xiphos, Hoplite Aspis |
| 8 | **Dacia** | Dacian Mountain Citadel (`dacian_dava`) | `dacian_peaks` | **Neutral (*Peregrinus*)** · Dacian Falxman, Two-Handed Dacian Falx |
| 9 | **Civil War Rebels** | Fortified Gladiator Rebel Camp (`rebel_camp`) | `rubicon_battlefield` | **Hostile (*Hostis*)** · Rebel Legionaries (hostile to SPQR & players) |
| 10 | **Numidia** | Royal Numidian Stepped Mausoleum (`numidian_mausoleum`) | `numidian_savanna` | **Neutral (*Peregrinus*)** · Numidian Skirmishers & **3D Atlas Arena Lions** |

---

## 🏆 What's New in `v2.0.0 — Top-10 Chart Edition`

- **⚖️ *Foedus & Fama* 5-Tier Diplomacy (`-100` to `+100`):** Progress from **`Hostis`** (Public Enemy) and **`Suspectus`** (Distrusted) through neutral **`Peregrinus`** up to **`Hospes`** (Guest-Friend) and **`Socius Populi`** (Sworn Ally), with dynamic rival reputation shifts.
- **🦅 *Contubernium* Cohorts (`[R]`) & Golden *Aquila* Standard:** Recruit up to **8 allied warriors** with Silver Denarii or Gold Aurei (cohort cap scales with your *Cursus Honorum* rank) and cycle 4 tactical Latin formations via **`[R]`**: **`Sequere!`** (+20% road march speed), **`Consiste!`** (hold position), **`Testudo!`** (Resistance III + 80%+ projectile defense), and **`Pila Mittite!`** (synchronized 20m javelin volley). Carry the **Golden Aquila Standard** (*"SIGNIFER, AVANTI!"*) and recapture it in **`IGNOMINIA` / `AQUILA RECEPTA`** events if lost!
- **🐘 4 Custom 3D GeckoLib Entities (+ Open `.bbmodel` Files):**
  1. **Carthaginian War Elephant (`war_elephant`)** — 240 HP Gold Arena Boss & tameable **3-seat Howdah Battle Tower** mount (player driver + 2 cohort legionaries!).
  2. **Maximus, Primus Palus (`primus_palus`)** — 180 HP Colosseum Champion with curved 3D *Scutum* & glowing golden *Gladius*.
  3. **Atlas Arena Lion (`arena_lion`)** — Custom 3D quadruped predator with sculpted mane, articulated jaw & emissive eyes.
  4. **Roman Quadriga Chariot (`quadriga`)** — Craftable & rideable 3D chariot with rotating 8-spoke bronze-rimmed wheels.
- **🍇 Living Antiquity — Viticulture, Vintage *Falernian*, Aqueducts & *Hypocaustum* Baths:** Grow grapes on **Roman Grapevine Trellises**, press **Mulsum, Moretum & Garum** in the **Culina Press**, beeswax-seal & cellar-age biome-specific **Terroir Vintage Wine Amphorae** into **Falernian Vintage Wine** (+Gloria XP!), and route water through **Aqueduct Channels** above **Hypocaust Thermal Tiles** for a 20-minute *"Mens Sana in Corpore Sano"* thermal bath blessing.
- **🖼️ 7 Placeable Pompeii Frescoes & Mosaics (256px/Block HD):** Data-driven 1.21.4 `painting_variant` artworks (*Hannibal Crossing the Alps, Alea Iacta Est — The Rubicon, Battle of the Teutoburg Forest, Triumph in the Colosseum, Triremes at Pharos of Alexandria, Cave Canem Mosaic & Aquila Imperii Mosaic*).
- **🛡️ 12 Dyeable HD Armor Sets (49 Pieces) + 12 Armor Trims:** Selective `#minecraft:dyeable` plumes, tunics & capes on 128×64 HD metallic armor + all 11 Vanilla Armor Trims and custom **`Orichalcum` Trim Material**.
- **✨ 64x HD + Built-in Iris Shaders LabPBR 1.3 & Custom `.ogg` Audio:** Embedded `_n.png` normal/AO/height maps, `_s.png` F0 specular/metallic maps, `_glowmask.png` emissive textures, and 6 custom `.ogg` sound effects.

---

## ⌨️ Controls & In-Game Commands

### Keybinds
| Key | Action |
| :-: | :--- |
| **`[K]`** | Open **Cursus Honorum** Roman Talent Tree (`18` talents across *Via Martis*, *Via Arenae* & *Via Imperii*) |
| **`[R]`** | Cycle **Contubernium Cohort Command** (*Sequere! → Consiste! → Testudo! → Pila Mittite!*) |
| **`[O]`** | Open **Tabula Cerata** In-Game Configuration GUI *(also integrated with ModMenu)* |

### Commands
| Command | Description |
| :--- | :--- |
| `/imperium dimension` | Toggle teleportation between the Overworld and `imperium:antiquitas` |
| `/imperium arena` | Construct a procedural elliptical Travertine Colosseum Amphitheater at your position |
| `/imperium reputation` | Display your *Foedus & Fama* reputation score and tier with every ancient empire |
| `/imperium cohort` | Cycle your recruited *Contubernium* cohort's tactical battle command |
| `/imperium rank` | Show current Roman rank (*Tiro → Imperator Aeternus*), Gloria XP, talent points & max cohort size |
| `/imperium gloria <amount>` | Grant `<amount>` Gloria XP (`1–10000`) |
| `/imperium reset_talents` | Reset all unlocked *Cursus Honorum* talents and refund spent talent points |
| `/imperium factions` | List all 10 historical factions |

---

## 📜 Storefront Kit & License

- **Modrinth & CurseForge Launch Kit:** See [`storefront_modrinth_compliant/`](storefront_modrinth_compliant/) for §6.2-compliant procedural pixel-art icon (`modrinth_pixel_icon_512.png`), [`MODRINTH_DESCRIPTION.md`](storefront_modrinth_compliant/MODRINTH_DESCRIPTION.md), and [`CURSEFORGE_DESCRIPTION.md`](storefront_modrinth_compliant/CURSEFORGE_DESCRIPTION.md).
- **License:** **MIT License** — full permission for modpacks, servers, forks, and content creators.
