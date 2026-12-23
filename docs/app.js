// IMPERIUM: AETERNUM — Interactive Flagship Website Logic (Factions, Arena Simulator, Cursus Honorum, Armory, i18n)

const FACTIONS = [
  { name: 'SPQR (Römisches Reich)', region: 'spqr', relation: 'ally', biome: 'Latium-Ebenen · Toskanische Zypressenhügel · Vesuv-Basaltgipfel', units: 'Römischer Legionär, Zenturio', gear: 'Gladius, Pilum, 3D-Scutum (Testudo), Lorica Segmentata & Musculata', desc: 'Die zentrale Macht der Antiken Welt. Verbündet mit dem Spieler, bekämpft aktiv feindliche Invasoren und Bürgerkriegs-Rebellen.' },
  { name: 'Karthago (Punisches Reich)', region: 'med', relation: 'hostile', biome: 'Punische Küstendünen · Mare Nostrum', units: 'Punischer Speerkämpfer, 3D-Kriegselefant (Boss)', gear: 'Falcata, Punischer Schild, Kriegshorn von Karthago, Heilige-Schar-Rüstung', desc: 'Roms größter Rivale im Mittelmeer. Entsendet gepanzerte Kriegselefanten mit hölzernem Kampfturm!' },
  { name: 'Germania Magna', region: 'north', relation: 'hostile', biome: 'Teutoburger Urwald', units: 'Germanischer Berserker (Enrage <50% HP)', gear: 'Framea, Francisca (Wurfaxt), Seax, Berserker-Rüstung', desc: 'Furchtlose Krieger des dunklen Nordwaldes. Unter 50 % Leben verfallen Berserker in blutigen Kampfrausch.' },
  { name: 'Gallia & Kelten', region: 'north', relation: 'hostile', biome: 'Keltisches Hochland', units: 'Keltischer Schwertkämpfer, Keltischer Druide (Heiler)', gear: 'Keltisches Langschwert, Carnyx-Kriegshorn', desc: 'Stolze keltische Stämme, deren Druiden verbündete Krieger im Gefecht heilen.' },
  { name: 'Parther & Sassaniden', region: 'east', relation: 'hostile', biome: 'Parthische Steppen', units: 'Parthischer Kataphrakt (Schwere Panzerung)', gear: 'Parthischer Kompositbogen, Akinakes', desc: 'Das mächtige Ost-Imperium der Antike (historisches Äquivalent vor den Osmanen 1299) mit extrem gepanzerten Kataphrakten.' },
  { name: 'Ptolemäisches Ägypten', region: 'east', relation: 'hostile', biome: 'Nildelta-Oase', units: 'Ägyptischer Khopesh-Wächter', gear: 'Khopesh-Sichelschwert, Dattel-Honig-Fladen', desc: 'Wächter der goldenen Nil-Oase mit gebogenen Khopesh-Klingen.' },
  { name: 'Hellas / Magna Graecia', region: 'med', relation: 'hostile', biome: 'Ägäische Kalksteinküste', units: 'Griechischer Hoplit (Phalanx-Rüstung)', gear: 'Xiphos, Griechischer Hopliten-Aspis', desc: 'Disziplinierte Hopliten mit schwerer Bronze-Phalanx-Panzerung.' },
  { name: 'Dacia (Daker)', region: 'north', relation: 'hostile', biome: 'Karpatische Daker-Gipfel', units: 'Dakischer Falx-Krieger', gear: 'Dakische Zweihand-Falx (Hoher Schaden)', desc: 'Gefürchtete Gebirgskrieger der Karpaten mit rüstungsbrechenden Falx-Klingen.' },
  { name: 'Römische Bürgerkriegs-Rebellen', region: 'civil', relation: 'hostile', biome: 'Rubikon-Schlachtfeld', units: 'Abtrünniger Rebellen-Legionär (Spartacus / Populares)', gear: 'Gladius, Scutum, dunkle Rebellen-Rüstung', desc: 'Aufständische Legionäre & Spartacus-Kämpfer — führen offene Feldschlachten gegen SPQR und den Spieler!' },
  { name: 'Numidien', region: 'east', relation: 'hostile', biome: 'Numidische Savanne', units: 'Numidischer Speerwerfer, Arena-Löwen', gear: 'Schnelle Wurfspeere, hohe Mobilität', desc: 'Blitzschnelle Wüsten-Plänkler der nordafrikanischen Savanne.' }
];

const ARENA_TIERS = {
  1: {
    name: 'Bronze-Edikt — Prüfung der Arena',
    boss: '⚔️ Maximus, Primus Palus (180 HP · 3D GeckoLib Boss)',
    gloria: '+150 Gloria-XP',
    chest: '3× Aureus · 12× Denarius · 2× Orichalcum-Barren · Gladius des Primus Palus',
    waves: [
      'Welle 1 — Tirones: 3× Gladiatoren',
      'Welle 2 — Venatio: 2× Arena-Löwen · Gladiator · Numidischer Speerwerfer',
      'Welle 3 — Provinzen I: Karthager · Germanen-Berserker · Kelte · Druide',
      'Welle 4 — Provinzen II: Parther-Kataphrakt · Ägypter · Hoplit · Daker · Rebell',
      'Welle 5 — BOSS: Maximus, Primus Palus + Arena-Löwe & Gladiator'
    ]
  },
  2: {
    name: 'Silber-Edikt — Meisterschaft des Kolosseums',
    boss: '⚔️ Maximus, Primus Palus + verstärkte Elite-Eskorte',
    gloria: '+300 Gloria-XP',
    chest: '6× Aureus · 24× Denarius · 4× Orichalcum-Barren · Gladius des Primus Palus',
    waves: [
      'Welle 1 — Tirones+: 4× Gladiatoren',
      'Welle 2 — Venatio+: 3× Arena-Löwen · Gladiator · Numidier',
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
      'Welle 2 — Große Venatio: Arena-Löwen & Numidische Plänkler',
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
    ['Römischer Gladius & Primus-Palus-Gladius', 'Schnelles Stichschwert mit Schild-Combo-Bonus in Kombination mit dem Scutum.'],
    ['Römisches Pilum & Germanische Francisca', 'Werfbare Wurfspeere & Streitaxt-Projektile für den Eröffnungsschlag.'],
    ['3D-Scutum, Punischer Schild & Hopliten-Aspis', 'Schleichen + Rechtsklick aktiviert die römische TESTUDO-Schildwall-Abwehr!'],
    ['Tridens, Rete (Wurfnetz) & Sica', 'Klassische Gladiatoren-Ausrüstung – das Rete fesselt Gegner im Umkreis!'],
    ['Falcata, Khopesh, Dakische Falx, Akinakes & Parthischer Bogen', 'Einzigartige historische Signatur-Waffen jeder der 10 Fraktionen.'],
    ['Kriegshorn von Karthago & Keltisches Carnyx', 'Verleiht dem Spieler und Verbündeten Stärke- & Tempo-Buffs mit Kriegshorn-Sound.']
  ],
  armor: [
    ['Lorica Segmentata (4 Teile)', 'Ikonische römische Schienenrüstung + Galea-Helm mit rotem Helmbusch.'],
    ['Lorica Musculata (4 Teile)', 'Vergoldete Zenturio- & Legaten-Prunkrüstung mit hoher Zähigkeit.'],
    ['Heilige-Schar-Rüstung (Karthago)', 'Purpur-goldene Elite-Rüstung der punischen Kerntruppen.'],
    ['Germanische Berserker-Rüstung', 'Wilde Fell- und Eisenrüstung aus dem Teutoburger Urwald.'],
    ['Corona Aurea (Goldener Lorbeerkranz)', 'Legendäre Arena-Trophäe mit höchster Verzauberbarkeit & +3 Zähigkeit.']
  ],
  cuisine: [
    ['Panis Quadratus & Puls', 'Authentisches Pompeji-Brot und klassischer Legionärs-Getreidebrei.'],
    ['Mulsum (Honigwein)', 'Verleiht Regeneration – unverzichtbar zwischen Arena-Wellen.'],
    ['Posca (Legionärs-Essigwasser)', 'Erfrischungsgetränk der Legionen mit Resistenz-Buff.'],
    ['Falerner Jahrgangswein', 'Legendärer römischer Spitzenwein mit Stärke II im Kampf!'],
    ['Garum, Moretum, Lucanica, Globuli & Dattel-Honig-Fladen', 'Antike Feinkost mit Tempo-, Eile- und Sättigungs-Effekten.']
  ],
  villagers: [
    ['Fabrus (Waffenschmied · Bronzene Feuerschale)', 'Handelt Gladius, Scutum & Lorica Segmentata gegen Silber-Denare.'],
    ['Lanista (Gladiatoren-Trainer · Ara Arenae)', 'Verkauft Bronze-, Silber- & Gold-Arena-Edikte sowie das Rete-Wurfnetz.'],
    ['Popinarius (Weinhändler & Koch · Culina-Kelter)', 'Verkauft Panis Quadratus, Mulsum, Lucanica & Falerner Wein.'],
    ['Mercator (Fernhändler · Römische Amphore)', 'Tauscht karthagischen Purpur, germanischen Bernstein & ägyptische Khopesh.'],
    ['Praetor (Orichalcum-Block)', 'Vergibt kaiserliche Relikte, Ignis Vestae & Tabula Honorum gegen Gold-Aurei.']
  ]
};

// --- Render Factions ---
function renderFactions(filter = 'all') {
  const grid = document.getElementById('factions-grid');
  if (!grid) return;
  const list = filter === 'all' ? FACTIONS : FACTIONS.filter((f) => f.region === filter);
  grid.innerHTML = list.map((f) => `
    <article class="card">
      <div class="card-top">
        <h3>${f.name}</h3>
        <span class="tag ${f.relation === 'ally' ? 'tag-ally' : 'tag-hostile'}">${f.relation === 'ally' ? 'Verbündet' : 'Feindlich'}</span>
      </div>
      <p><strong>Biom:</strong> ${f.biome}</p>
      <p><strong>Einheiten:</strong> ${f.units}</p>
      <p><strong>Ausrüstung:</strong> ${f.gear}</p>
      <p>${f.desc}</p>
    </article>
  `).join('');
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
