import * as THREE from 'https://cdn.jsdelivr.net/npm/three@0.170.0/build/three.module.js';

/**
 * IMPERIUM: AETERNUM v1.3.0 — Live Interactive 3D Ancient Armor Dye & 11-Material Armor Trim Studio!
 * Lets users inspect all 12 historical armor sets on a rotatable 3D Armor Stand,
 * dye the plume/tunic/cape in ANY hex color, and apply ANY of the 11 Minecraft 1.21.4 Armor Trims!
 */

const ARMOR_PRESETS = {
  lorica_segmentata: { name: 'Lorica Segmentata (Rom)', metal: 0xc8d0dc, accent: 0xdfb23a, defaultDye: '#b81c20', crest: 'long', horns: false, visor: 'open', lore: 'Überlappende Stahl-Schienen, Messing-Schnallen, Galea-Helm mit färbbarem Helmbusch & Tunika.' },
  lorica_hamata: { name: 'Lorica Hamata (Kettenhemd)', metal: 0xa6aeb8, accent: 0xcfa036, defaultDye: '#a82424', crest: 'long', horns: false, visor: 'open', lore: 'Klassisches römisches Ringkettenhemd mit doppelten Schulterstücken & Montefortino-Helm.' },
  lorica_squamata: { name: 'Lorica Squamata (Schuppen)', metal: 0xd6a43a, accent: 0xf2cc56, defaultDye: '#a41c22', crest: 'long', horns: false, visor: 'open', lore: 'Vergoldeter römischer Bronze-Schuppenpanzer mit tausenden überlappenden Metallschuppen.' },
  lorica_musculata: { name: 'Lorica Musculata (Kaiser)', metal: 0xeabc3a, accent: 0xffe06c, defaultDye: '#9c1430', crest: 'transverse', horns: false, visor: 'open', lore: 'Anatomischer Gold-Muskelpanzer der Legaten & Zenturionen mit querstehendem Helmbusch & Paludamentum.' },
  praetorian_guard: { name: 'Prätorianer-Garde (Elite)', metal: 0x32303c, accent: 0xecbe38, defaultDye: '#7c1892', crest: 'long', horns: false, visor: 'open', lore: 'Geschwärzter Stahl & Gold-Filigran der Kaiserlichen Leibgarde mit färbbarem Purpur-Umhang.' },
  gladiator_murmillo: { name: 'Murmillo-Gladiator', metal: 0xc4943e, accent: 0xe4be5c, defaultDye: '#ba2e20', crest: 'fin', horns: false, visor: 'grille', lore: 'Schwerer gelochter Bronze-Visierhelm mit Kammflosse, Manica-Armpanzer & Beinschienen.' },
  sacred_band: { name: 'Karthagische Heilige Schar', metal: 0xd0a242, accent: 0xeecc60, defaultDye: '#841c94', crest: 'long', horns: false, visor: 'open', lore: 'Punischer Bronze-Glockenpanzer mit karthagischem Tyrischem Purpur-Busch & Tunika.' },
  greek_hoplite: { name: 'Griechischer Hoplit', metal: 0xd8a638, accent: 0xf4d260, defaultDye: '#2258b0', crest: 'tall', horns: false, visor: 'corinthian', lore: 'Ikonischer korinthischer Bronze-Helm mit T-Visier, hohem Rosshaarkamm & Hopliten-Panzer.' },
  parthian_cataphract: { name: 'Parthischer Kataphrakt', metal: 0xc2baa8, accent: 0xe2b63a, defaultDye: '#b0242c', crest: 'spike', horns: false, visor: 'mail', lore: 'Vollmetall-Lamellenpanzer & konischer Spangenhelm des antiken Ost-Imperiums.' },
  berserker: { name: 'Germanischer Berserker', metal: 0x6c4c30, accent: 0xa8aeb8, defaultDye: '#922622', crest: 'none', horns: false, visor: 'open', lore: 'Bärenfell-Rüstung mit Eisen-Nieten, Pelzkragen & einfärbbarer Stammes-Kriegsbemalung.' },
  celtic_chieftain: { name: 'Keltischer Häuptling', metal: 0xc09840, accent: 0xe2be52, defaultDye: '#26769e', crest: 'none', horns: true, visor: 'open', lore: 'Verzierter keltischer Bronze-Hörnerhelm, goldener Torques-Halsreif & färbbarer Tartan.' },
  egyptian_pharaoh: { name: 'Ägyptischer Pharao-Wächter', metal: 0xf2c638, accent: 0xffe46e, defaultDye: '#1e7eb2', crest: 'nemes', horns: false, visor: 'open', lore: 'Gestreiftes Gold-Nemes-Kopftuch mit Uräus-Kobra, Wesekh-Kragen & Schuppenpanzer.' }
};

const TRIM_COLORS = {
  none: null,
  orichalcum: 0xe5b84b,
  gold: 0xf5cc3e,
  emerald: 0x22d46e,
  diamond: 0x4ee8f5,
  amethyst: 0xb05cff,
  redstone: 0xe82828,
  netherite: 0x443b42,
  quartz: 0xf4ece2,
  copper: 0xdc7246,
  iron: 0xdbe2ea,
  lapis: 0x2a5ad6,
  resin: 0xf58420
};

const canvas = document.getElementById('armor-canvas');
const loreEl = document.getElementById('armor-lore');
const dyeInput = document.getElementById('armor-dye-picker');

let renderer, scene, camera, standGroup;
let activeSet = 'lorica_segmentata';
let activeDye = '#b81c20';
let activeTrim = 'gold';
let theta = 0.45, dragging = false, prevX = 0;

function initArmorStudio() {
  if (!canvas) return;
  renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.22;

  scene = new THREE.Scene();
  camera = new THREE.PerspectiveCamera(38, canvas.clientWidth / Math.max(1, canvas.clientHeight), 0.1, 60);
  camera.position.set(0, 1.55, 4.1);

  scene.add(new THREE.HemisphereLight(0xfff0d4, 0x221810, 1.0));
  const key = new THREE.DirectionalLight(0xffd699, 2.3);
  key.position.set(4, 7, 5);
  scene.add(key);
  const rim = new THREE.DirectionalLight(0xe04838, 0.9);
  rim.position.set(-5, 4, -5);
  scene.add(rim);

  // Marble Plinth
  const plinth = new THREE.Mesh(
    new THREE.CylinderGeometry(1.15, 1.3, 0.24, 32),
    new THREE.MeshStandardMaterial({ color: 0xded4c0, roughness: 0.25, metalness: 0.1 })
  );
  plinth.position.y = -0.12;
  scene.add(plinth);

  standGroup = new THREE.Group();
  scene.add(standGroup);

  canvas.addEventListener('pointerdown', (e) => { dragging = true; prevX = e.clientX; canvas.setPointerCapture(e.pointerId); });
  canvas.addEventListener('pointermove', (e) => { if (dragging) { theta += (e.clientX - prevX) * 0.012; prevX = e.clientX; } });
  canvas.addEventListener('pointerup', () => { dragging = false; });

  const resize = () => {
    const w = canvas.clientWidth || 520, h = canvas.clientHeight || 420;
    renderer.setSize(w, h, false);
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
  };
  resize();
  window.addEventListener('resize', resize);

  rebuildArmorStand();
  animate();
}

function addPart(parent, sx, sy, sz, x, y, z, mat) {
  const m = new THREE.Mesh(new THREE.BoxGeometry(sx, sy, sz), mat);
  m.position.set(x, y, z);
  parent.add(m);
  return m;
}

function rebuildArmorStand() {
  if (!standGroup) return;
  while (standGroup.children.length) standGroup.remove(standGroup.children[0]);

  const cfg = ARMOR_PRESETS[activeSet];
  const metalMat = new THREE.MeshStandardMaterial({ color: cfg.metal, roughness: 0.26, metalness: 0.86 });
  const accentMat = new THREE.MeshStandardMaterial({ color: cfg.accent, roughness: 0.2, metalness: 0.92 });
  const dyeMat = new THREE.MeshStandardMaterial({ color: new THREE.Color(activeDye), roughness: 0.68, metalness: 0.08 });
  const woodMat = new THREE.MeshStandardMaterial({ color: 0x6b4829, roughness: 0.8, metalness: 0.05 });
  const leatherMat = new THREE.MeshStandardMaterial({ color: 0x5c341d, roughness: 0.72, metalness: 0.08 });
  const trimHex = TRIM_COLORS[activeTrim];
  const trimMat = trimHex ? new THREE.MeshStandardMaterial({
    color: trimHex, roughness: 0.16, metalness: 0.94, emissive: trimHex, emissiveIntensity: 0.22
  }) : null;

  // Inner Armor Stand Wooden Mannequin
  addPart(standGroup, 0.22, 0.22, 0.22, 0, 2.02, 0, woodMat);
  addPart(standGroup, 0.12, 0.75, 0.12, 0, 1.35, 0, woodMat);

  // HELMET
  addPart(standGroup, 0.64, 0.62, 0.64, 0, 2.15, 0, metalMat);
  addPart(standGroup, 0.68, 0.11, 0.68, 0, 2.34, 0, accentMat);
  if (cfg.visor === 'grille') {
    addPart(standGroup, 0.48, 0.34, 0.08, 0, 2.05, 0.33, accentMat);
  } else if (cfg.visor === 'corinthian') {
    addPart(standGroup, 0.12, 0.32, 0.08, 0, 2.05, 0.33, accentMat);
    addPart(standGroup, 0.18, 0.32, 0.08, -0.22, 2.03, 0.33, metalMat);
    addPart(standGroup, 0.18, 0.32, 0.08, 0.22, 2.03, 0.33, metalMat);
  }
  // Dyeable Crest / Plume / Nemes!
  if (cfg.crest === 'long' || cfg.crest === 'tall' || cfg.crest === 'fin') {
    const ch = cfg.crest === 'tall' ? 0.36 : 0.26;
    addPart(standGroup, 0.14, ch, 0.82, 0, 2.48 + ch / 2, -0.05, dyeMat);
    addPart(standGroup, 0.14, 0.38, 0.16, 0, 2.28, -0.42, dyeMat);
  } else if (cfg.crest === 'transverse') {
    addPart(standGroup, 0.96, 0.28, 0.16, 0, 2.6, 0, dyeMat);
  } else if (cfg.crest === 'nemes') {
    addPart(standGroup, 0.86, 0.52, 0.68, 0, 2.18, -0.04, dyeMat);
    addPart(standGroup, 0.90, 0.1, 0.72, 0, 2.36, -0.04, accentMat);
    addPart(standGroup, 0.90, 0.1, 0.72, 0, 2.12, -0.04, accentMat);
  } else if (cfg.crest === 'spike') {
    addPart(standGroup, 0.12, 0.36, 0.12, 0, 2.62, 0, accentMat);
  }
  if (cfg.horns) {
    addPart(standGroup, 0.12, 0.38, 0.12, -0.38, 2.52, 0, accentMat);
    addPart(standGroup, 0.12, 0.38, 0.12, 0.38, 2.52, 0, accentMat);
  }

  // CHESTPLATE + DYEABLE TUNIC & CAPE
  addPart(standGroup, 0.78, 0.82, 0.44, 0, 1.42, 0, metalMat);
  // Flowing Dyeable Imperial Cape on Back!
  addPart(standGroup, 0.76, 1.15, 0.08, 0, 1.18, -0.27, dyeMat);
  // Shoulder Pauldrons + Dyeable Sleeves
  addPart(standGroup, 0.36, 0.32, 0.46, -0.56, 1.66, 0, metalMat);
  addPart(standGroup, 0.36, 0.32, 0.46, 0.56, 1.66, 0, metalMat);
  addPart(standGroup, 0.30, 0.42, 0.36, -0.56, 1.32, 0, dyeMat);
  addPart(standGroup, 0.30, 0.42, 0.36, 0.56, 1.32, 0, dyeMat);
  addPart(standGroup, 0.33, 0.20, 0.39, -0.56, 1.06, 0, accentMat);
  addPart(standGroup, 0.33, 0.20, 0.39, 0.56, 1.06, 0, accentMat);

  // CINGULUM BELT + DYEABLE TUNIC SKIRT + PTERUGES
  addPart(standGroup, 0.82, 0.14, 0.48, 0, 0.98, 0, accentMat);
  addPart(standGroup, 0.74, 0.40, 0.42, 0, 0.74, 0, dyeMat);
  for (let i = -2; i <= 2; i++) {
    addPart(standGroup, 0.11, 0.34, 0.06, i * 0.15, 0.76, 0.23, leatherMat);
  }

  // LEGS & CALIGAE GREAVES / BOOTS
  addPart(standGroup, 0.32, 0.52, 0.36, -0.2, 0.30, 0, metalMat);
  addPart(standGroup, 0.32, 0.52, 0.36, 0.2, 0.30, 0, metalMat);
  addPart(standGroup, 0.34, 0.14, 0.42, -0.2, 0.08, 0.03, leatherMat);
  addPart(standGroup, 0.34, 0.14, 0.42, 0.2, 0.08, 0.03, leatherMat);

  // LIVE ARMOR TRIM OVERLAY (Minecraft 1.21.4 Smithing Table Trim Filigree!)
  if (trimMat) {
    // Helmet brow & crown trim
    addPart(standGroup, 0.69, 0.07, 0.69, 0, 2.24, 0, trimMat);
    // Chestplate V-filigree & imperial breastplate trim
    addPart(standGroup, 0.81, 0.07, 0.47, 0, 1.72, 0, trimMat);
    addPart(standGroup, 0.81, 0.07, 0.47, 0, 1.42, 0, trimMat);
    addPart(standGroup, 0.14, 0.62, 0.47, 0, 1.44, 0, trimMat);
    // Pauldron trim rings
    addPart(standGroup, 0.38, 0.06, 0.48, -0.56, 1.54, 0, trimMat);
    addPart(standGroup, 0.38, 0.06, 0.48, 0.56, 1.54, 0, trimMat);
    // Greave & boot trim
    addPart(standGroup, 0.35, 0.07, 0.39, -0.2, 0.48, 0, trimMat);
    addPart(standGroup, 0.35, 0.07, 0.39, 0.2, 0.48, 0, trimMat);
  }

  if (loreEl) {
    loreEl.innerHTML = `<strong>${cfg.name}</strong> — ${cfg.lore}<br><small style="color:var(--gold);">Färbe-Farbe: <code>${activeDye.toUpperCase()}</code> · Armor Trim: <code>${activeTrim.toUpperCase()}</code></small>`;
  }
}

function animate() {
  requestAnimationFrame(animate);
  if (!dragging && !window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
    theta += 0.006;
  }
  standGroup.rotation.y = theta;
  camera.lookAt(0, 1.28, 0);
  renderer.render(scene, camera);
}

// UI Bindings
document.querySelectorAll('[data-armor-set]').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('[data-armor-set]').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    activeSet = btn.dataset.armorSet;
    activeDye = ARMOR_PRESETS[activeSet].defaultDye;
    if (dyeInput) dyeInput.value = activeDye;
    rebuildArmorStand();
  });
});

if (dyeInput) {
  dyeInput.addEventListener('input', (e) => {
    activeDye = e.target.value;
    rebuildArmorStand();
  });
}

document.querySelectorAll('[data-dye-preset]').forEach((btn) => {
  btn.addEventListener('click', () => {
    activeDye = btn.dataset.dyePreset;
    if (dyeInput) dyeInput.value = activeDye;
    rebuildArmorStand();
  });
});

document.querySelectorAll('[data-trim]').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('[data-trim]').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    activeTrim = btn.dataset.trim;
    rebuildArmorStand();
  });
});

initArmorStudio();
