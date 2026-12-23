# 🏛️ IMPERIUM: AETERNUM — Ancient Rome Mod (Minecraft 1.21.4 · Fabric)

**IMPERIUM: AETERNUM** is an AAA Ancient Rome expansion for **Minecraft Java Edition 1.21.4 (Fabric)** bringing the entire ancient Mediterranean & European world to life: **10 historical factions**, **13 handcrafted biomes** in a dedicated Antiquity dimension (`imperium:antiquitas`), **procedural Roman Colosseum Amphitheater 5-wave boss arenas**, **3D animated GeckoLib 4 bosses** (Carthaginian War Elephant & Maximus, Primus Palus), the interactive **Cursus Honorum talent tree**, authentic Roman cuisine, and 5 ancient villager professions.

---

## 📦 Installation (Minecraft 1.21.4 · Fabric)

1. Install **Fabric Loader** (`>= 0.16.0`) for **Minecraft 1.21.4**.
2. Place these 3 `.jar` files into your `.minecraft/mods/` folder:
   - **`imperium-aeternum-1.1.0+1.21.4.jar`** *(32x HD + Native Iris LabPBR 1.3 — from GitHub Releases or Google Drive)*
   - **Fabric API (`1.21.4`)** — https://modrinth.com/mod/fabric-api
   - **GeckoLib 4 (`4.8.5` for 1.21.4 Fabric)** — https://modrinth.com/mod/geckolib
   - *(Optional for Next-Gen Graphics)* **Sodium + Iris Shaders** with **Complementary / BSL / Bliss** (*enable Integrated PBR / LabPBR in shader options!*)
3. Launch Minecraft 1.21.4! On first join you automatically receive the **Codex Imperii** guidebook.

---

## 🌍 10 Historical Factions & 13 Biomes (`imperium:antiquitas`)

| # | Faction | Home Biome(s) | Signature Units & Gear |
| :-: | :--- | :--- | :--- |
| 1 | **SPQR (Roman Empire)** | `latium_plains`, `tuscan_cypress_hills`, `vesuvius_basalt_peaks` | Legionary, Centurion, Gladius, Pilum, Scutum (*Testudo*), Lorica Segmentata & Musculata |
| 2 | **Carthage (Punic Empire)** | `punic_dunes`, `mare_nostrum` | Punic Spearman, **3D GeckoLib War Elephant Boss**, Falcata, Carthage War Horn |
| 3 | **Germania Magna** | `teutoburg_forest` | Germanic Berserker (Enrage <50% HP), Francisca, Framea, Seax, Berserker Armor |
| 4 | **Gallia & Celts** | `celtic_highlands` | Celtic Warrior, Celtic Druid (AoE healing), Celtic Longsword, Carnyx War Horn |
| 5 | **Parthia & Sassanids** | `parthian_steppe` | Heavy Parthian Cataphract, Parthian Composite Bow, Akinakes |
| 6 | **Ptolemaic Egypt** | `nile_delta` | Egyptian Khopesh Guardian, Khopesh, Date-Honey Flatbread |
| 7 | **Hellas / Magna Graecia** | `aegean_coast` | Greek Hoplite, Xiphos, Hoplite Aspis |
| 8 | **Dacia** | `dacian_peaks` | Dacian Falxman, two-handed Dacian Falx |
| 9 | **Roman Civil War Rebels** | `rubicon_battlefield` | Rebel Legionaries (hostile to SPQR & players!) |
| 10 | **Numidia** | `numidian_savanna` | High-speed Numidian Skirmishers & Arena Lions |

---

## ⚔️ Key Features

- **🏟️ Procedural Amphitheater Boss Arenas:** Place an **Ara Arenae** (`arena_altar`), Sneak + Right-Click with an empty hand to construct an elliptical Travertine Colosseum, then insert a **Bronze, Silver, or Gold Gladiator Edict** to fight 5 escalating waves (Wave 5 Boss: **Maximus, Primus Palus** or **Hannibal's 3D War Elephant** in Gold Tier!) for a **Triumph Treasure Chest**.
- **📜 Cursus Honorum Talent Tree (`[K]` or `Tabula Honorum`):** Earn **Gloria XP** in combat and arenas, ascend 7 Roman ranks (*Tiro → Imperator Aeternus*), and unlock 18 talents across **Via Martis**, **Via Arenae**, and **Via Imperii**.
- **🔥 Arcus Temporis Portal:** Use **Ignis Vestae** on Travertine to ignite a Roman Triumphal Arch portal (or Sneak + Right-Click for instant travel to `imperium:antiquitas`).
- **🍷 Roman Cuisine & 5 Villager Professions:** *Puls, Panis Quadratus, Garum, Moretum, Lucanica, Globuli, Mulsum, Posca, Falernian Wine* + **Fabrus, Lanista, Popinarius, Mercator & Praetor** villagers with Denarius/Aureus trade economies.
- **⚡ Quick Commands:** `/imperium dimension` · `/imperium arena` · `/imperium gloria <amount>` · `/imperium rank` · `/imperium factions`

---

## 🛠️ Build from Source

```bash
python3 scripts/generate_assets.py
python3 scripts/validate_assets.py
./gradlew build
```
The playable remapped `.jar` is output to `build/libs/imperium-aeternum-1.0.0+1.21.4.jar`.
