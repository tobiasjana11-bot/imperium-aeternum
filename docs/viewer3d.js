import * as THREE from 'https://cdn.jsdelivr.net/npm/three@0.170.0/build/three.module.js';

/**
 * Live 3D GeckoLib / Blockbench .geo.json WebGL Viewer for IMPERIUM: AETERNUM.
 * Parses the actual Minecraft mod .geo.json files (war_elephant & primus_palus)
 * with bone hierarchy, pivot transforms, interactive drag-orbit, zoom, wireframe, and animations.
 */

const canvas = document.getElementById('three-canvas');
const metaEl = document.getElementById('viewer-meta');

let renderer, scene, camera, rootGroup;
let activeModel = 'war_elephant';
let activeAnim = 'idle';
let autoRotate = !window.matchMedia('(prefers-reduced-motion: reduce)').matches;
let wireframe = false;
let bonesMap = new Map();
let boneRestRot = new Map();

// Orbit state
let isDragging = false;
let prevX = 0, prevY = 0;
let theta = 0.65, phi = 1.18, radius = 6.2;

const MODEL_COLORS = {
  war_elephant: {
    body: 0x76726e,
    howdah: 0x7c522e,
    head: 0x7d7974,
    trunk: 0x6f6b67,
    tusks: 0xf2ecda,
    left_ear: 0x6b6764,
    right_ear: 0x6b6764,
    leg_fl: 0x64605c,
    leg_fr: 0x64605c,
    leg_bl: 0x64605c,
    leg_br: 0x64605c,
    blanket: 0x9c1b24,
    armor: 0xc89232
  },
  primus_palus: {
    body: 0xd4a438,
    head: 0xe0b242,
    right_arm: 0xc99630,
    left_arm: 0xc99630,
    right_leg: 0x9e7226,
    left_leg: 0x9e7226,
    plume: 0xc41c22,
    cape: 0xa6161c,
    gladius: 0xfbe588,
    scutum: 0xb82228
  }
};

function initThree() {
  if (!canvas) return;
  renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  renderer.shadowMap.enabled = true;

  scene = new THREE.Scene();

  camera = new THREE.PerspectiveCamera(42, canvas.clientWidth / Math.max(1, canvas.clientHeight), 0.1, 100);

  // Imperial 3-point warm lighting
  const hemi = new THREE.HemisphereLight(0xfff1d6, 0x241a12, 0.95);
  scene.add(hemi);

  const key = new THREE.DirectionalLight(0xffdca0, 1.8);
  key.position.set(6, 10, 7);
  key.castShadow = true;
  scene.add(key);

  const rim = new THREE.DirectionalLight(0xdc3a3f, 0.75);
  rim.position.set(-7, 5, -6);
  scene.add(rim);

  // Travertine Arena Pedestal
  const pedestal = new THREE.Mesh(
    new THREE.CylinderGeometry(2.6, 2.9, 0.28, 32),
    new THREE.MeshStandardMaterial({ color: 0xcbb894, roughness: 0.75, metalness: 0.08 })
  );
  pedestal.position.y = -0.14;
  pedestal.receiveShadow = true;
  scene.add(pedestal);

  const goldRing = new THREE.Mesh(
    new THREE.TorusGeometry(2.65, 0.05, 12, 48),
    new THREE.MeshStandardMaterial({ color: 0xe5b84b, roughness: 0.3, metalness: 0.8 })
  );
  goldRing.rotation.x = Math.PI / 2;
  goldRing.position.y = 0.01;
  scene.add(goldRing);

  rootGroup = new THREE.Group();
  scene.add(rootGroup);

  resize();
  window.addEventListener('resize', resize);
  setupPointerControls();
  loadGeoModel(activeModel);
  animate();
}

function resize() {
  if (!renderer || !canvas) return;
  const w = canvas.clientWidth || 640;
  const h = canvas.clientHeight || 430;
  renderer.setSize(w, h, false);
  camera.aspect = w / h;
  camera.updateProjectionMatrix();
}

function setupPointerControls() {
  canvas.addEventListener('pointerdown', (e) => {
    isDragging = true;
    prevX = e.clientX;
    prevY = e.clientY;
    canvas.setPointerCapture(e.pointerId);
  });
  canvas.addEventListener('pointermove', (e) => {
    if (!isDragging) return;
    theta -= (e.clientX - prevX) * 0.01;
    phi = Math.max(0.35, Math.min(1.48, phi - (e.clientY - prevY) * 0.008));
    prevX = e.clientX;
    prevY = e.clientY;
  });
  canvas.addEventListener('pointerup', () => { isDragging = false; });
  canvas.addEventListener('wheel', (e) => {
    e.preventDefault();
    radius = Math.max(2.8, Math.min(10.5, radius + e.deltaY * 0.004));
  }, { passive: false });
}

function pickCubeColor(modelName, boneName, cubeIndex) {
  const palette = MODEL_COLORS[modelName] || {};
  if (modelName === 'war_elephant') {
    if (boneName === 'body' && cubeIndex === 1) return palette.blanket;
    if (boneName === 'head' && cubeIndex === 1) return palette.armor;
  }
  if (modelName === 'primus_palus') {
    if (boneName === 'body' && cubeIndex === 1) return palette.cape;
    if (boneName === 'head' && cubeIndex === 1) return palette.plume;
    if (boneName === 'right_arm' && cubeIndex === 1) return palette.gladius;
    if (boneName === 'left_arm' && cubeIndex === 1) return palette.scutum;
  }
  return palette[boneName] ?? 0xd4a438;
}

async function loadGeoModel(modelName) {
  activeModel = modelName;
  while (rootGroup.children.length > 0) rootGroup.remove(rootGroup.children[0]);
  bonesMap.clear();
  boneRestRot.clear();

  try {
    const res = await fetch(`assets/models/${modelName}.geo.json`);
    const data = await res.json();
    const geom = data['minecraft:geometry'][0];
    const scale = 1 / 16; // 16 Bedrock units = 1 Minecraft block

    let cubeCount = 0;
    const boneDefs = geom.bones || [];

    // Pass 1: create Three.js groups for all bones
    for (const b of boneDefs) {
      const g = new THREE.Group();
      g.name = b.name;
      const piv = b.pivot || [0, 0, 0];
      g.userData.pivot = piv;
      bonesMap.set(b.name, g);
      boneRestRot.set(b.name, new THREE.Euler(0, 0, 0));
    }

    // Pass 2: parent hierarchy & add cubes with exact Bedrock coordinates
    for (const b of boneDefs) {
      const g = bonesMap.get(b.name);
      const piv = b.pivot || [0, 0, 0];
      const parentGroup = b.parent ? bonesMap.get(b.parent) : null;
      const parentPiv = b.parent && parentGroup ? parentGroup.userData.pivot : [0, 0, 0];

      g.position.set(
        (piv[0] - parentPiv[0]) * scale,
        (piv[1] - parentPiv[1]) * scale,
        (piv[2] - parentPiv[2]) * scale
      );

      if (parentGroup) parentGroup.add(g);
      else rootGroup.add(g);

      const cubes = b.cubes || [];
      cubes.forEach((c, idx) => {
        cubeCount++;
        const [sx, sy, sz] = c.size;
        const [ox, oy, oz] = c.origin;
        const boxGeo = new THREE.BoxGeometry(sx * scale, sy * scale, sz * scale);
        const col = pickCubeColor(modelName, b.name, idx);
        const isGold = col === 0xd4a438 || col === 0xe0b242 || col === 0xc89232 || col === 0xfbe588;
        const mat = new THREE.MeshStandardMaterial({
          color: col,
          roughness: isGold ? 0.32 : 0.72,
          metalness: isGold ? 0.65 : 0.1,
          wireframe
        });
        const mesh = new THREE.Mesh(boxGeo, mat);
        mesh.position.set(
          (ox + sx / 2 - piv[0]) * scale,
          (oy + sy / 2 - piv[1]) * scale,
          (oz + sz / 2 - piv[2]) * scale
        );
        mesh.castShadow = true;
        mesh.receiveShadow = true;
        g.add(mesh);
      });
    }

    radius = modelName === 'war_elephant' ? 6.6 : 4.2;
    if (metaEl) {
      metaEl.textContent = `GeckoLib 4 (.geo.json) · ${boneDefs.length} Bones · ${cubeCount} Voxel-Cubes · Live WebGL`;
    }
  } catch (err) {
    if (metaEl) metaEl.textContent = '3D-Modell konnte nicht geladen werden.';
    console.error(err);
  }
}

function updateProceduralAnim(t) {
  const rad = Math.PI / 180;
  for (const [name, g] of bonesMap) {
    g.rotation.set(0, 0, 0);
  }

  if (activeModel === 'war_elephant') {
    const trunk = bonesMap.get('trunk');
    const earL = bonesMap.get('left_ear');
    const earR = bonesMap.get('right_ear');
    const head = bonesMap.get('head');
    const fl = bonesMap.get('leg_fl');
    const fr = bonesMap.get('leg_fr');
    const bl = bonesMap.get('leg_bl');
    const br = bonesMap.get('leg_br');

    if (activeAnim === 'idle') {
      if (trunk) trunk.rotation.x = Math.sin(t * 2) * 10 * rad;
      if (earL) earL.rotation.y = Math.sin(t * 1.8) * 12 * rad;
      if (earR) earR.rotation.y = -Math.sin(t * 1.8) * 12 * rad;
    } else if (activeAnim === 'walk') {
      const s = Math.sin(t * 5) * 22 * rad;
      if (fl) fl.rotation.x = s;
      if (br) br.rotation.x = s;
      if (fr) fr.rotation.x = -s;
      if (bl) bl.rotation.x = -s;
      if (trunk) trunk.rotation.x = Math.sin(t * 5) * 12 * rad;
    } else if (activeAnim === 'attack') {
      const swing = Math.sin(t * 6.5);
      if (head) head.rotation.x = -Math.max(0, swing) * 26 * rad;
      if (trunk) trunk.rotation.x = -swing * 38 * rad;
    }
  } else {
    const rArm = bonesMap.get('right_arm');
    const lArm = bonesMap.get('left_arm');
    const rLeg = bonesMap.get('right_leg');
    const lLeg = bonesMap.get('left_leg');
    const body = bonesMap.get('body');

    if (activeAnim === 'idle') {
      if (rArm) rArm.rotation.x = Math.sin(t * 2) * 6 * rad;
      if (lArm) lArm.rotation.x = -Math.sin(t * 2) * 4 * rad;
    } else if (activeAnim === 'walk') {
      const s = Math.sin(t * 6) * 28 * rad;
      if (rLeg) rLeg.rotation.x = s;
      if (lLeg) lLeg.rotation.x = -s;
      if (rArm) rArm.rotation.x = -s * 0.7;
    } else if (activeAnim === 'attack') {
      const strike = Math.sin(t * 8);
      if (rArm) rArm.rotation.x = (-45 + strike * 55) * rad;
      if (body) body.rotation.y = strike * 18 * rad;
    }
  }
}

const clock = new THREE.Clock();
function animate() {
  requestAnimationFrame(animate);
  const t = clock.getElapsedTime();
  if (autoRotate && !isDragging) {
    theta += 0.0045;
  }
  updateProceduralAnim(t);

  const lookY = activeModel === 'war_elephant' ? 1.6 : 1.2;
  camera.position.set(
    radius * Math.sin(phi) * Math.sin(theta),
    lookY + radius * Math.cos(phi),
    radius * Math.sin(phi) * Math.cos(theta)
  );
  camera.lookAt(0, lookY, 0);
  renderer.render(scene, camera);
}

// UI Bindings
document.querySelectorAll('[data-model]').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('[data-model]').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    loadGeoModel(btn.dataset.model);
  });
});

document.querySelectorAll('[data-anim]').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('[data-anim]').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    activeAnim = btn.dataset.anim;
  });
});

const wireBtn = document.getElementById('btn-wireframe');
if (wireBtn) {
  wireBtn.addEventListener('click', () => {
    wireframe = !wireframe;
    wireBtn.classList.toggle('active', wireframe);
    rootGroup.traverse((o) => {
      if (o.isMesh && o.material) o.material.wireframe = wireframe;
    });
  });
}

const rotBtn = document.getElementById('btn-autorotate');
if (rotBtn) {
  rotBtn.textContent = autoRotate ? '⏸ Pause Rotation' : '▶ Play Rotation';
  rotBtn.addEventListener('click', () => {
    autoRotate = !autoRotate;
    rotBtn.textContent = autoRotate ? '⏸ Pause Rotation' : '▶ Play Rotation';
  });
}

initThree();
