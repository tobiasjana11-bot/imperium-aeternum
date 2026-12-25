// IMPERIUM: AETERNUM v2.0.0 — Interactive Flagship Website Logic
// (Before/After Iris LabPBR Comparison Slider, 10 Worldgen Empires & Foedus Diplomacy, Arena Simulator, Cursus Honorum, Codex)

const FACTIONS = [
  {
    name: 'SPQR (Römisches Reich)',
    region: 'spqr',
    relation: 'ally',
    relationLabel: 'Socius · Verbündet',
    structure: 'Römisches Legionskastell (Castrum) + Overworld Arcus Temporis',
    biome: 'Latium-Ebenen · Toskanische Zypressenhügel · Vesuv-Basaltgipfel',
    units: 'Römischer Legionär, Zenturio, Römische Quadriga',
    gear: 'Gladius, Pilum, 3D-Scutum (Testudo), Goldener Aquila, Lorica Segmentata & Musculata',
    desc: 'Die zentrale Ordnungsmacht der Antike. Rekrutiere bis zu 8 Legionäre in dein Contubernium ([R]) und verteidige den goldenen Legionsadler!'
  },
  {
    name: 'Karthago (Punisches Reich)',
    region: 'med',
    relation: 'neutral',
    relationLabel: 'Peregrinus · Foedus-fähig',
    structure: 'Punisches Hafenkontor (Cothon)',
    biome: 'Punische Küstendünen · Mare Nostrum',
    units: 'Punischer Speerkämpfer, Zähmbarer 3D-Kriegselefant (3-Sitzer Howdah)',
    gear: 'Falcata, Punischer Schild, Kriegshorn von Karthago, Heilige-Schar-Rüstung',
    desc: 'Maritime Handels- & Militärmacht. Schließe ein Foedus-Bündnis oder stelle dich Hannibals gepanzerten Kriegselefanten mit 3-Sitzer-Kampfturm!'
  },
  {
    name: 'Germania Magna',
    region: 'north',
    relation: 'neutral',
    relationLabel: 'Peregrinus · Foedus-fähig',
    structure: 'Germanische Methalle & Thingplatz',
    biome: 'Teutoburger Urwald',
    units: 'Germanischer Berserker (Enrage <50% HP)',
    gear: 'Framea, Francisca (Wurfaxt), Seax, Berserker-Rüstung, Bernstein',
    desc: 'Stolze Waldstämme Germaniens. Als Verbündete rekrutierbare Stoßtruppen – als Hostis verfallen Berserker unter 50 % HP in tödlichen Kampfrausch.'
  },
  {
    name: 'Gallia & Kelten',
    region: 'north',
    relation: 'neutral',
    relationLabel: 'Peregrinus · Foedus-fähig',
    structure: 'Keltisches Steinkreis-Heiligtum (Nemeton)',
    biome: 'Keltisches Hochland',
    units: 'Keltischer Schwertkämpfer, Keltischer Druide (AoE-Heiler)',
    gear: 'Keltisches Langschwert, Carnyx-Kriegshorn, Keltische Häuptlingsrüstung',
    desc: 'Hochland-Clans um mystische Nemeton-Steinkreise, deren Druiden verbündete Krieger im Gefecht regenerieren.'
  },
  {
    name: 'Parther & Sassaniden',
    region: 'east',
    relation: 'neutral',
    relationLabel: 'Peregrinus · Foedus-fähig',
    structure: 'Parthischer Feuertempel (Atashgah)',
    biome: 'Parthische Steppen',
    units: 'Parthischer Kataphrakt (Schwere Vollpanzerung)',
    gear: 'Parthischer Kompositbogen, Akinakes, Kataphrakt-Lamellenpanzer',
    desc: 'Das östliche Großreich rund um ewige Atashgah-Feuertempel mit schwer gepanzerten Kataphrakten.'
  },
  {
    name: 'Ptolemäisches Ägypten',
    region: 'east',
    relation: 'neutral',
    relationLabel: 'Peregrinus · Foedus-fähig',
    structure: 'Ägyptischer Tempelpylon & Nilometer',
    biome: 'Nildelta-Oase',
    units: 'Ägyptischer Khopesh-Wächter',
    gear: 'Khopesh-Sichelschwert, Pharao-Wächterrüstung, Dattel-Honig-Fladen',
    desc: 'Antike Hochkultur des Nildeltas mit monumentalen Sandstein-Pylonen, Nilometern und vergoldeten Pharao-Wächtern.'
  },
  {
    name: 'Hellas / Magna Graecia',
    region: 'med',
    relation: 'neutral',
    relationLabel: 'Peregrinus · Foedus-fähig',
    structure: 'Griechischer Marmor-Peripteros (Akropolis)',
    biome: 'Ägäische Kalksteinküste',
    units: 'Griechischer Hoplit (Phalanx-Rüstung)',
    gear: 'Xiphos, Griechischer Hopliten-Aspis, Korinthische Hopliten-Rüstung',
    desc: 'Marmorne Akropolis-Tempel an der Ägäis, bewacht von disziplinierten Bronze-Hopliten in Phalanx-Tradition.'
  },
  {
    name: 'Dacia (Daker)',
    region: 'north',
    relation: 'neutral',
    relationLabel: 'Peregrinus · Foedus-fähig',
    structure: 'Dakische Bergfestung (Dava)',
    biome: 'Karpatische Daker-Gipfel',
    units: 'Dakischer Falx-Krieger',
    gear: 'Dakische Zweihand-Falx (Schildbrecher)',
    desc: 'Uneinnehmbare Dava-Gipfelfestungen in den Karpaten mit gefürchteten Zweihand-Falx-Kriegern.'
  },
  {
    name: 'Römische Bürgerkriegs-Rebellen',
    region: 'civil',
    relation: 'hostile',
    relationLabel: 'Hostis · Staatsfeind',
    structure: 'Befestigtes Gladiatoren-Rebellenlager',
    biome: 'Rubikon-Schlachtfeld',
    units: 'Abtrünniger Rebellen-Legionär (Spartacus / Bürgerkrieg)',
    gear: 'Gladius, Scutum, dunkle Rebellen-Rüstung',
    desc: 'Aufständische Legionen & Spartacus-Rebellen – führen kompromisslose Feldschlachten gegen SPQR und den Spieler!'
  },
  {
    name: 'Numidien',
    region: 'east',
    relation: 'neutral',
    relationLabel: 'Peregrinus · Foedus-fähig',
    structure: 'Königliches Numidisches Rundmausoleum',
    biome: 'Numidische Savanne',
    units: 'Numidischer Speerwerfer, 3D Atlas-Arenalöwen',
    gear: 'Schnelle Wurfspeere, leichte Plänkler-Ausrüstung',
    desc: 'Blitzschnelle Plänkler der nordafrikanischen Savanne rund um königliche Stufen-Mausoleen und wilde Atlas-Löwen.'
  }
];

const ARENA_TIERS = {
  1: {
    name: 'Bronze-Edikt — Prüfung der Arena',
    boss: '⚔️ Maximus, Primus Palus (180 HP · 3D GeckoLib Boss)',
    gloria: '+150 Gloria-XP',
    chest: '3× Aureus · 12× Denarius · 2× Orichalcum-Barren · Gladius des Primus Palus',
    waves: [
      'Welle 1 — Tirones: 3× Gladiatoren',
      'Welle 2 — Venatio: 2× 3D Atlas-Arenalöwen · Gladiator · Numidischer Speerwerfer',
      'Welle 3 — Provinzen I: Karthager · Germanen-Berserker · Kelte · Druide',
      'Welle 4 — Provinzen II: Parther-Kataphrakt · Ägypter · Hoplit · Daker · Rebell',
      'Welle 5 — BOSS: Maximus, Primus Palus + 3D Arenalöwe & Gladiator'
    ]
  },
  2: {
    name: 'Silber-Edikt — Meisterschaft des Kolosseums',
    boss: '⚔️ Maximus, Primus Palus + verstärkte Elite-Eskorte',
    gloria: '+300 Gloria-XP',
    chest: '6× Aureus · 24× Denarius · 4× Orichalcum-Barren · Gladius des Primus Palus',
    waves: [
      'Welle 1 — Tirones+: 4× Gladiatoren',
      'Welle 2 — Venatio+: 3× 3D Atlas-Arenalöwen · Gladiator · Numidier',
      'Welle 3 — Provinzen I+: Verstärkte Punier, Germanen & Kelten',
      'Welle 4 — Provinzen II+: Verstärkte Kataphrakte, Daker & Bürgerkriegs-Rebellen',
      'Welle 5 — BOSS: Maximus, Primus Palus + Elite-Gladiatoren'
    ]
  },
  3: {
    name: 'Gold-Edikt — Hannibals Kriegselefant',
    boss: '🐘 Hannibals Gepanzerter Kriegselefant (240 HP · 3D GeckoLib Boss mit Howdah-Turm!)',
    gloria: '+450 Gloria-XP',
    chest: '9× Aureus · 36× Denarius · 6× Orichalcum-Barren · Corona Aurea (Goldener Lorbeerkranz)',
    waves: [
      'Welle 1 — Bluttaufe: 5× Gladiatoren',
      'Welle 2 — Große Venatio: 3D Atlas-Arenalöwen & Numidische Plänkler',
      'Welle 3 — Koalition des Nordens: Germanische Berserker, Kelten & Druiden',
      'Welle 4 — Weltmächte: Kataphrakte, Ägypter, Hopliten, Daker & Rebellen',
      'Welle 5 — END-BOSS: Hannibals 3D-Kriegselefant + Punische Garde!'
    ]
  }
};

const TALENTS = [
  // VIA MARTIS
  { id: 'martis_1', branch: 'Via Martis (Legionär)', title: 'Eiserne Disziplin', desc: '+2 Maximale Herzen', cost: 1, req: null, hp: 4, dmg: 0, armor: 0, spd: 0 },
  { id: 'martis_2', branch: 'Via Martis (Legionär)', title: 'Gladius-Meisterschaft', desc: '+1.5 Nahkampfschaden', cost: 1, req: 'martis_1', hp: 0, dmg: 1.5, armor: 0, spd: 0 },
  { id: 'martis_3', branch: 'Via Martis (Legionär)', title: 'Testudo-Schildwall', desc: '+2 Rüstung & Rückstoßresistenz', cost: 1, req: 'martis_2', hp: 0, dmg: 0, armor: 2, spd: 0 },
  { id: 'martis_4', branch: 'Via Martis (Legionär)', title: 'Pilum-Rüstungsbrecher', desc: '+2.0 Schaden', cost: 2, req: 'martis_3', hp: 0, dmg: 2, armor: 0, spd: 0 },
  { id: 'martis_5', branch: 'Via Martis (Legionär)', title: 'Schlachtruf der Legion', desc: '+10% Angriffsgeschwindigkeit', cost: 2, req: 'martis_4', hp: 0, dmg: 0, armor: 0, spd: 0 },
  { id: 'martis_6', branch: 'Via Martis (Legionär)', title: 'Macht des Legaten', desc: '+4 Herzen & +3 Schaden', cost: 3, req: 'martis_5', hp: 8, dmg: 3, armor: 0, spd: 0 },
  // VIA ARENAE
  { id: 'arenae_1', branch: 'Via Arenae (Gladiator)', title: 'Sandläufer', desc: '+8% Bewegungsgeschwindigkeit', cost: 1, req: null, hp: 0, dmg: 0, armor: 0, spd: 8 },
  { id: 'arenae_2', branch: 'Via Arenae (Gladiator)', title: 'Netz-Meister', desc: '+10% Angriffsgeschwindigkeit', cost: 1, req: 'arenae_1', hp: 0, dmg: 0, armor: 0, spd: 0 },
  { id: 'arenae_3', branch: 'Via Arenae (Gladiator)', title: 'Blutdurst der Arena', desc: 'Heilt 2 HP bei jedem Kill', cost: 1, req: 'arenae_2', hp: 0, dmg: 0, armor: 0, spd: 0 },
  { id: 'arenae_4', branch: 'Via Arenae (Gladiator)', title: 'Kritischer Ausfallschritt', desc: '+2.5 Angriffsschaden', cost: 2, req: 'arenae_3', hp: 0, dmg: 2.5, armor: 0, spd: 0 },
  { id: 'arenae_5', branch: 'Via Arenae (Gladiator)', title: 'Publikumsliebling', desc: '+25% Bonus-Gloria-XP', cost: 2, req: 'arenae_4', hp: 0, dmg: 0, armor: 0, spd: 0 },
  { id: 'arenae_6', branch: 'Via Arenae (Gladiator)', title: 'Primus Palus', desc: '+15% Tempo & +4 Schaden', cost: 3, req: 'arenae_5', hp: 0, dmg: 4, armor: 0, spd: 15 },
  // VIA IMPERII
  { id: 'imperii_1', branch: 'Via Imperii (Imperium)', title: 'Römischer Architekt', desc: '+20% Abbaugeschwindigkeit', cost: 1, req: null, hp: 0, dmg: 0, armor: 0, spd: 0 },
  { id: 'imperii_2', branch: 'Via Imperii (Imperium)', title: 'Denar-Segen', desc: '+1 Glück & Extra-Münzen', cost: 1, req: 'imperii_1', hp: 0, dmg: 0, armor: 0, spd: 0 },
  { id: 'imperii_3', branch: 'Via Imperii (Imperium)', title: 'Festmahl-Meister', desc: '+2 Maximale Herzen', cost: 1, req: 'imperii_2', hp: 4, dmg: 0, armor: 0, spd: 0 },
  { id: 'imperii_4', branch: 'Via Imperii (Imperium)', title: 'Gunst des Senats', desc: '+2 Rüstung & +1 Glück', cost: 2, req: 'imperii_3', hp: 0, dmg: 0, armor: 2, spd: 0 },
  { id: 'imperii_5', branch: 'Via Imperii (Imperium)', title: 'Feldherrn-Aura', desc: '+2 Schaden & +2 Rüstung', cost: 2, req: 'imperii_4', hp: 0, dmg: 2, armor: 2, spd: 0 },
  { id: 'imperii_6', branch: 'Via Imperii (Imperium)', title: 'Imperator Aeternus', desc: '+6 Herzen & +4 Rüstung', cost: 3, req: 'imperii_5', hp: 12, dmg: 0, armor: 4, spd: 0 }
];

const RANKS = [
  { name: 'Tiro (Rekrut)', min: 0 },
  { name: 'Miles (Legionär)', min: 100 },
  { name: 'Optio', min: 300 },
  { name: 'Centurio', min: 650 },
  { name: 'Tribunus Militum', min: 1200 },
  { name: 'Legatus Legionis', min: 2000 },
  { name: 'Imperator Aeternus', min: 3500 }
];

const CODEX_DATA = {
  weapons: [
    ['Goldener Aquila-Legionsadler (NEU v2.0)', 'Standarte der Legion („SIGNIFER, AVANTI!“) mit Moral-Aura und dynamischem IGNOMINIA / AQUILA RECEPTA Rückeroberungs-Event!'],
    ['Römischer Quadriga-Streitwagen (NEU v2.0)', 'Steuerbarer 3D-GeckoLib-Streitwagen mit rotierenden 8-Speichen-Bronzerädern & vergoldetem SPQR-Wagenkorb.'],
    ['Römischer Gladius, Spatha & Primus-Palus-Gladius', 'Schnelle Stich- & Reiterklingen mit Schild-Combo-Bonus und Better-Combat-Integration.'],
    ['Römisches Pilum & Germanische Francisca', 'Werfbare Wurfspeere & Streitaxt-Projektile – auf Befehl [R] „Pila Mittite!“ auch als koordinierte Kohorten-Salve!'],
    ['3D-Scutum, Punischer Schild & Hopliten-Aspis', 'Schleichen + Rechtsklick aktiviert die römische TESTUDO-Schildwall-Abwehr!'],
    ['Tridens, Rete (Wurfnetz), Falcata, Khopesh & Falx', 'Klassische Gladiatoren-Waffen & historische Signaturklingen aller 10 Imperien.']
  ],
  armor: [
    ['12 Färbbare 128×64 HD Rüstungssets (49 Teile)', 'Lorica Segmentata, Hamata, Squamata, Musculata, Prätorianer, Murmillo, Heilige Schar, Hoplit, Kataphrakt, Berserker, Kelte & Pharao.'],
    ['12 Armor-Trim-Materialien inkl. Orichalcum', 'Verziere jedes Teil am Schmiedetisch mit Gold, Smaragd, Diamant, Harz oder eigenem Orichalcum-Trim!'],
    ['Selektive #minecraft:dyeable Textur-Architektur', 'Metallplatten bleiben glänzend – nur Helmbusch, Tunika & Paludamentum-Umhang werden gefärbt.'],
    ['Corona Aurea (Goldener Lorbeerkranz)', 'Legendäre Arena-Trophäe des Gold-Edikts mit höchster Verzauberbarkeit & +3 Zähigkeit.']
  ],
  cuisine: [
    ['Jahrgangs-Weinamphore & Terroir-Falerner (NEU v2.0)', 'Mit Bienenwachs versiegeln, Biom-Terroir erfassen, im Weinkeller reifen lassen & für Kampf-Buffs + Gloria-XP abfüllen!'],
    ['Culina-Amphoren-Kelter (NEU v2.0)', 'Presst 3× Antike Weintrauben zu Mulsum, 3× Oliven zu Moretum oder fermentiert 2× Fisch zu echtem Garum.'],
    ['Aquädukt-Rinnen & Hypokaust-Thermen (NEU v2.0)', 'Leite frisches Bergwasser in beheizte Römische Thermen für 20 Minuten „Mens Sana in Corpore Sano“-Segen!'],
    ['Panis Quadratus, Puls, Posca, Lucanica & Globuli', 'Authentische Pompeji-Bäckerei & Legionärs-Verpflegung mit Regeneration, Resistenz und Sättigung.']
  ],
  villagers: [
    ['Fabrus (Waffenschmied · Bronzene Feuerschale)', 'Handelt Gladius, Scutum & Lorica Segmentata gegen Silber-Denare.'],
    ['Lanista (Gladiatoren-Trainer · Ara Arenae)', 'Verkauft Bronze-, Silber- & Gold-Arena-Edikte sowie das Rete-Wurfnetz.'],
    ['Popinarius (Weinhändler & Koch · Culina-Kelter)', 'Verkauft Jahrgangs-Amphoren, Panis Quadratus, Mulsum, Lucanica & Falerner Wein.'],
    ['Mercator (Fernhändler · Römische Amphore)', 'Tauscht karthagischen Purpur, germanischen Bernstein, Gemälde & ägyptische Khopesh.'],
    ['Praetor (Orichalcum-Block)', 'Vergibt kaiserliche Relikte, Aquila-Standarten, Ignis Vestae & Tabula Honorum gegen Gold-Aurei.']
  ]
};

// --- Interactive v2.0.0 Before/After Iris LabPBR Comparison Slider ---
const shaderStage = document.getElementById('shader-compare-stage');
const shaderRange = document.getElementById('shader-compare-range');
const shaderReadout = document.getElementById('shader-split-readout');

function updateShaderComparison(rawVal) {
  if (!shaderStage || !shaderRange) return;
  const val = Math.max(0, Math.min(100, Number(rawVal)));
  shaderRange.value = String(val);
  shaderRange.style.setProperty('--attr-min', '0');
  shaderRange.style.setProperty('--attr-max', '100');
  shaderRange.style.setProperty('--control-value', String(val));
  shaderStage.style.setProperty('--split', `${val}%`);
  const vanillaPct = Math.round(val);
  const irisPct = 100 - vanillaPct;
  const text = `Links ${vanillaPct}% Vanilla 64x HD · Rechts ${irisPct}% Iris Shaders LabPBR 1.3`;
  shaderRange.setAttribute('aria-valuetext', text);
  if (shaderReadout) shaderReadout.textContent = text;

  document.querySelectorAll('[data-shader-split]').forEach((btn) => {
    btn.classList.toggle('active', Number(btn.dataset.shaderSplit) === vanillaPct);
  });
}

if (shaderRange) {
  shaderRange.addEventListener('input', (e) => updateShaderComparison(e.target.value));
  document.querySelectorAll('[data-shader-split]').forEach((btn) => {
    btn.addEventListener('click', () => updateShaderComparison(btn.dataset.shaderSplit));
  });
  updateShaderComparison(shaderRange.value || 50);
}

// --- Render Factions ---
function renderFactions(filter = 'all') {
  const grid = document.getElementById('factions-grid');
  if (!grid) return;
  const list = filter === 'all' ? FACTIONS : FACTIONS.filter((f) => f.region === filter);
  grid.innerHTML = list.map((f) => {
    const tagCls = f.relation === 'ally' ? 'tag-ally' : (f.relation === 'hostile' ? 'tag-hostile' : 'tag-neutral');
    return `
    <article class="card">
      <div class="card-top">
        <h3>${f.name}</h3>
        <span class="tag ${tagCls}">${f.relationLabel}</span>
      </div>
      <p><strong>Worldgen-Metropole:</strong> ${f.structure}</p>
      <p><strong>Biom:</strong> ${f.biome}</p>
      <p><strong>Einheiten:</strong> ${f.units}</p>
      <p><strong>Ausrüstung:</strong> ${f.gear}</p>
      <p>${f.desc}</p>
    </article>
  `;
  }).join('');
}

document.querySelectorAll('[data-region]').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('[data-region]').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    renderFactions(btn.dataset.region);
  });
});

// --- Render Arena Simulator ---
function renderArena(tier = 3) {
  const t = ARENA_TIERS[tier];
  const out = document.getElementById('arena-output');
  if (!out || !t) return;
  out.innerHTML = `
    <div class="panel" style="margin-bottom:1rem;">
      <h3 style="margin-bottom:0.35rem; color:var(--gold-bright);">${t.name}</h3>
      <p style="margin:0 0 0.5rem;"><strong>Endboss:</strong> ${t.boss}</p>
      <p style="margin:0 0 0.5rem;"><strong>Belohnung:</strong> ${t.gloria} · ${t.chest}</p>
      <div class="boss-bar"><div class="boss-bar-fill" style="width:${tier === 3 ? 100 : tier === 2 ? 78 : 56}%;"></div></div>
    </div>
    <div class="wave-list">
      ${t.waves.map((w, i) => `<div class="wave-item ${i === 4 ? 'boss' : ''}"><strong>${w}</strong></div>`).join('')}
    </div>
  `;
}

document.querySelectorAll('[data-tier]').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('[data-tier]').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    renderArena(Number(btn.dataset.tier));
  });
});

// --- Interactive Cursus Honorum Talent Tree ---
let simGloria = 800;
const unlocked = new Set();

function getSpent() {
  let s = 0;
  for (const id of unlocked) {
    const t = TALENTS.find((x) => x.id === id);
    if (t) s += t.cost;
  }
  return s;
}

function getRank(g) {
  let r = RANKS[0].name;
  for (const rk of RANKS) if (g >= rk.min) r = rk.name;
  return r;
}

function renderTalents() {
  const totalPts = 1 + Math.floor(simGloria / 100);
  const availPts = Math.max(0, totalPts - getSpent());
  document.getElementById('sim-gloria-val').textContent = simGloria;
  document.getElementById('sim-rank').textContent = getRank(simGloria);
  document.getElementById('sim-points').textContent = availPts;

  let hp = 0, dmg = 0, armor = 0, spd = 0;
  for (const id of unlocked) {
    const t = TALENTS.find((x) => x.id === id);
    if (t) { hp += t.hp; dmg += t.dmg; armor += t.armor; spd += t.spd; }
  }
  document.getElementById('stat-hp').textContent = `+${hp / 2} ♥`;
  document.getElementById('stat-dmg').textContent = `+${dmg.toFixed(1)}`;
  document.getElementById('stat-armor').textContent = `+${armor}`;
  document.getElementById('stat-spd').textContent = `+${spd}%`;

  const container = document.getElementById('talent-branches');
  if (!container) return;
  const branches = ['Via Martis (Legionär)', 'Via Arenae (Gladiator)', 'Via Imperii (Imperium)'];
  container.innerHTML = branches.map((bName) => {
    const nodes = TALENTS.filter((t) => t.branch === bName);
    return `
      <div class="branch-col">
        <h3>${bName}</h3>
        ${nodes.map((n) => {
          const isUnl = unlocked.has(n.id);
          const canUnl = !isUnl && availPts >= n.cost && (!n.req || unlocked.has(n.req));
          const cls = isUnl ? 'unlocked' : (canUnl ? 'available' : '');
          const icon = isUnl ? '✔' : (canUnl ? '★' : '🔒');
          return `
            <button type="button" class="talent-node ${cls}" data-talent="${n.id}" ${canUnl ? '' : 'disabled'}>
              <strong>${icon} ${n.title} ${isUnl ? '' : `(${n.cost}P)`}</strong>
              <small>${n.desc}</small>
            </button>
          `;
        }).join('')}
      </div>
    `;
  }).join('');

  container.querySelectorAll('[data-talent]').forEach((btn) => {
    btn.addEventListener('click', () => {
      unlocked.add(btn.dataset.talent);
      renderTalents();
    });
  });
}

const gloriaSlider = document.getElementById('gloria-slider');
if (gloriaSlider) {
  gloriaSlider.addEventListener('input', (e) => {
    simGloria = Number(e.target.value);
    renderTalents();
  });
}
const resetBtn = document.getElementById('btn-reset-talents');
if (resetBtn) {
  resetBtn.addEventListener('click', () => {
    unlocked.clear();
    renderTalents();
  });
}

// --- Armory / Cuisine / Villagers Codex ---
function renderCodex(tab = 'weapons') {
  const box = document.getElementById('codex-grid');
  if (!box) return;
  box.innerHTML = (CODEX_DATA[tab] || []).map(([title, desc]) => `
    <article class="card">
      <h3>${title}</h3>
      <p>${desc}</p>
    </article>
  `).join('');
}

document.querySelectorAll('[data-codex]').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('[data-codex]').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    renderCodex(btn.dataset.codex);
  });
});

// --- Copy command buttons ---
document.querySelectorAll('[data-copy]').forEach((btn) => {
  btn.addEventListener('click', async () => {
    try {
      await navigator.clipboard.writeText(btn.dataset.copy);
      const old = btn.textContent;
      btn.textContent = '✔ Kopiert!';
      setTimeout(() => { btn.textContent = old; }, 1400);
    } catch {}
  });
});

// --- Accessible Modal Dialog with Safari closedby fallback (Modern Web Guidance) ---
const infoDialog = document.getElementById('info-dialog');
const openDialogBtn = document.getElementById('btn-open-dialog');
if (openDialogBtn && infoDialog) {
  openDialogBtn.addEventListener('click', () => infoDialog.showModal());
  if (!('closedBy' in HTMLDialogElement.prototype)) {
    infoDialog.addEventListener('click', (event) => {
      if (event.target !== infoDialog) return;
      const rect = infoDialog.getBoundingClientRect();
      const inside = rect.top <= event.clientY && event.clientY <= rect.top + rect.height &&
                     rect.left <= event.clientX && event.clientX <= rect.left + rect.width;
      if (!inside) infoDialog.close();
    });
  }
}

// Init all interactive sections
renderFactions('all');
renderArena(3);
renderTalents();
renderCodex('weapons');
