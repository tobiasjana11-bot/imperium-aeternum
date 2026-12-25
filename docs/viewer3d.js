import * as THREE from 'https://cdn.jsdelivr.net/npm/three@0.170.0/build/three.module.js';

/**
 * IMPERIUM: AETERNUM v2.0.0 — Iris Shader LabPBR 1.3 & GeckoLib 4 3D WebGL Viewer.
 * Supports all 4 GeckoLib 3D Models (War Elephant v2.0 Howdah, Maximus Primus Palus,
 * Atlas Arena Lion Quadruped, Roman Quadriga Chariot) + 3D Bronze Brazier,
 * with authentic Minecraft Box-UV pixel textures, cube-level pivot rotations,
 * ACES Filmic ToneMapping, and dynamic Iris/Vanilla Shader Lighting Toggle.
 */

const canvas = document.getElementById('three-canvas');
const metaEl = document.getElementById('viewer-meta');

let renderer, scene, camera, rootGroup, torchLight1, torchLight2;
let hemiLight, keyLight, rimLight, pedestalMat, ringMat;
let activeModel = 'war_elephant';
let activeAnim = 'idle';
let irisMode = true;
let autoRotate = !window.matchMedia('(prefers-reduced-motion: reduce)').matches;
let wireframe = false;
let bonesMap = new Map();
const textureCache = new Map();
const texLoader = new THREE.TextureLoader();

let isDragging = false;
let prevX = 0, prevY = 0;
let theta = 2.45, phi = 1.15, radius = 6.8;

const MODEL_CAMERA = {
  war_elephant: { radius: 6.8, lookY: 1.75, label: 'Kriegselefant v2.0 (3-Sitzer Howdah)' },
  primus_palus: { radius: 4.3, lookY: 1.25, label: 'Maximus, Primus Palus' },
  arena_lion: { radius: 4.6, lookY: 0.95, label: 'Atlas-Arenalöwe (3D Quadruped)' },
  quadriga: { radius: 5.7, lookY: 1.05, label: 'Römische Quadriga (Streitwagen)' },
  roman_brazier: { radius: 4.5, lookY: 0.9, label: '3D Bronzene Feuerschale' }
};

function initThree() {
  if (!canvas) return;
  renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFSoftShadowMap;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.18;

  scene = new THREE.Scene();
  scene.fog = new THREE.FogExp2(0x140f0a, 0.032);

  camera = new THREE.PerspectiveCamera(40, canvas.clientWidth / Math.max(1, canvas.clientHeight), 0.1, 100);

  // Imperial Golden-Hour / Iris Shader Lighting Rig
  hemiLight = new THREE.HemisphereLight(0xffe6b8, 0x261a12, 1.08);
  scene.add(hemiLight);

  keyLight = new THREE.DirectionalLight(0xffcf86, 2.5);
  keyLight.position.set(7, 11, -8);
  keyLight.castShadow = true;
  keyLight.shadow.mapSize.set(1024, 1024);
  scene.add(keyLight);

  rimLight = new THREE.DirectionalLight(0xe84838, 1.1);
  rimLight.position.set(-8, 5, 7);
  scene.add(rimLight);

  // Dynamic Emissive Point Lights (Iris Torch / Glowing Blade / Glowing Eyes simulation!)
  torchLight1 = new THREE.PointLight(0xff9928, 2.4, 8.5);
  torchLight1.position.set(0, 3.6, -0.6);
  scene.add(torchLight1);

  torchLight2 = new THREE.PointLight(0xffb84d, 1.6, 6.0);
  torchLight2.position.set(-1.0, 1.6, -1.4);
  scene.add(torchLight2);

  // Polished Carrara Marble / Travertine PBR Arena Pedestal
  pedestalMat = new THREE.MeshStandardMaterial({ color: 0xd8c8a8, roughness: 0.24, metalness: 0.12 });
  const pedestal = new THREE.Mesh(new THREE.CylinderGeometry(2.85, 3.15, 0.3, 48), pedestalMat);
  pedestal.position.y = -0.15;
  pedestal.receiveShadow = true;
  scene.add(pedestal);

  ringMat = new THREE.MeshStandardMaterial({ color: 0xf0be48, roughness: 0.18, metalness: 0.92 });
  const goldRing = new THREE.Mesh(new THREE.TorusGeometry(2.89, 0.055, 16, 64), ringMat);
  goldRing.rotation.x = Math.PI / 2;
  goldRing.position.y = 0.01;
  scene.add(goldRing);

  rootGroup = new THREE.Group();
  scene.add(rootGroup);

  applyShaderMode();
  resize();
  window.addEventListener('resize', resize);
  setupPointerControls();
  loadGeoModel(activeModel);
  animate();
}

function applyShaderMode() {
  if (!renderer) return;
  if (irisMode) {
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.22;
    keyLight.intensity = 2.6;
    rimLight.intensity = 1.15;
    torchLight1.intensity = 2.6;
    torchLight2.intensity = 1.8;
    pedestalMat.roughness = 0.22;
  } else {
    renderer.toneMapping = THREE.NoToneMapping;
    renderer.toneMappingExposure = 1.0;
    keyLight.intensity = 1.35;
    rimLight.intensity = 0.3;
    torchLight1.intensity = 0.0;
    torchLight2.intensity = 0.0;
    pedestalMat.roughness = 0.85;
  }
  rootGroup.traverse((o) => {
    if (o.isMesh && o.material && o.userData.pbr) {
      const p = o.userData.pbr;
      o.material.roughness = irisMode ? p.roughness : 0.88;
      o.material.metalness = irisMode ? p.metalness : 0.04;
      o.material.emissiveIntensity = irisMode ? p.emissiveIntensity : 0.12;
    }
  });
}

function resize() {
  if (!renderer || !canvas) return;
  const w = canvas.clientWidth || 640;
  const h = canvas.clientHeight || 440;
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
    phi = Math.max(0.32, Math.min(1.48, phi - (e.clientY - prevY) * 0.008));
    prevX = e.clientX;
    prevY = e.clientY;
  });
  canvas.addEventListener('pointerup', () => { isDragging = false; });
  canvas.addEventListener('wheel', (e) => {
    e.preventDefault();
    radius = Math.max(2.6, Math.min(11.0, radius + e.deltaY * 0.004));
  }, { passive: false });
}

function loadModelTexture(modelName) {
  if (textureCache.has(modelName)) return Promise.resolve(textureCache.get(modelName));
  return new Promise((resolve) => {
    texLoader.load(
      `assets/models/${modelName}.png`,
      (tex) => {
        tex.magFilter = THREE.NearestFilter;
        tex.minFilter = THREE.NearestFilter;
        tex.colorSpace = THREE.SRGBColorSpace;
        tex.generateMipmaps = false;
        textureCache.set(modelName, tex);
        resolve(tex);
      },
      undefined,
      () => resolve(null)
    );
  });
}

function applyMinecraftBoxUV(boxGeo, uv, size, texW, texH) {
  const [u, v] = uv || [0, 0];
  const w = Math.max(1, Math.round(size[0]));
  const h = Math.max(1, Math.round(size[1]));
  const d = Math.max(1, Math.round(size[2]));

  // Three.js BoxGeometry face order: 0:+X, 1:-X, 2:+Y, 3:-Y, 4:+Z (back), 5:-Z (front)
  const faces = [
    [u, v + d, d, h],             // +X (left side)
    [u + d + w, v + d, d, h],     // -X (right side)
    [u + d, v, w, d],             // +Y (top)
    [u + d + w, v, w, d],         // -Y (bottom)
    [u + d + w + d, v + d, w, h], // +Z (back)
    [u + d, v + d, w, h]          // -Z (front)
  ];

  const uvAttr = boxGeo.attributes.uv;
  for (let f = 0; f < 6; f++) {
    const [rx, ry, rw, rh] = faces[f];
    const u0 = rx / texW;
    const u1 = (rx + rw) / texW;
    const vTop = 1 - ry / texH;
    const vBot = 1 - (ry + rh) / texH;
    const base = f * 4;
    uvAttr.setXY(base + 0, u0, vTop);
    uvAttr.setXY(base + 1, u1, vTop);
    uvAttr.setXY(base + 2, u0, vBot);
    uvAttr.setXY(base + 3, u1, vBot);
  }
  uvAttr.needsUpdate = true;
}

function resolveCubePBR(modelName, boneName, idx, uv) {
  const [u, v] = uv || [0, 0];
  if (modelName === 'war_elephant') {
    if (u >= 110 && v >= 110) return { color: 0xffa828, roughness: 0.15, metalness: 0.0, emissive: 0xff7a12, emissiveIntensity: 2.4 };
    if (u >= 90 && v >= 90 && v < 105) return { color: 0xd89e36, roughness: 0.24, metalness: 0.85, emissive: 0x000000, emissiveIntensity: 0 };
    if (v >= 104 && u >= 58 && u < 92) return { color: 0xf6f0de, roughness: 0.28, metalness: 0.08, emissive: 0x000000, emissiveIntensity: 0 };
    if (v >= 60 && v < 100) return { color: idx === 3 ? 0xe4b242 : 0x9e1b26, roughness: 0.58, metalness: idx === 3 ? 0.65 : 0.08, emissive: 0x000000, emissiveIntensity: 0 };
    if (boneName === 'howdah') return { color: 0x82552e, roughness: 0.68, metalness: 0.08, emissive: 0x000000, emissiveIntensity: 0 };
    return { color: 0x75716c, roughness: 0.78, metalness: 0.05, emissive: 0x000000, emissiveIntensity: 0 };
  }
  if (modelName === 'arena_lion') {
    if (boneName === 'mane' || (boneName === 'tail' && idx === 1)) {
      return { color: 0x553318, roughness: 0.84, metalness: 0.04, emissive: 0x000000, emissiveIntensity: 0 };
    }
    if (boneName === 'head' && idx === 2) {
      return { color: 0xd8a658, roughness: 0.35, metalness: 0.1, emissive: 0xff9418, emissiveIntensity: 0.65 };
    }
    return { color: 0xcd9b55, roughness: 0.68, metalness: 0.06, emissive: 0x000000, emissiveIntensity: 0 };
  }
  if (modelName === 'quadriga') {
    if (boneName === 'basket' && idx === 1) {
      return { color: 0xffdc52, roughness: 0.18, metalness: 0.92, emissive: 0xffaa1d, emissiveIntensity: 0.85 };
    }
    if (boneName === 'basket' && (idx === 2 || idx === 3)) {
      return { color: 0xdbad3a, roughness: 0.24, metalness: 0.82, emissive: 0x000000, emissiveIntensity: 0 };
    }
    if (boneName === 'basket' || (boneName === 'pole' && idx === 1)) {
      return { color: 0x952226, roughness: 0.52, metalness: 0.18, emissive: 0x000000, emissiveIntensity: 0 };
    }
    if (boneName.startsWith('wheel_') && idx >= 1 && idx <= 8) {
      return { color: 0x64666c, roughness: 0.28, metalness: 0.88, emissive: 0x000000, emissiveIntensity: 0 };
    }
    if (boneName.startsWith('wheel_')) {
      return { color: 0xc3913f, roughness: 0.38, metalness: 0.55, emissive: 0x000000, emissiveIntensity: 0 };
    }
    return { color: 0x7d532f, roughness: 0.68, metalness: 0.12, emissive: 0x000000, emissiveIntensity: 0 };
  }
  // Primus Palus
  if (boneName === 'head' && idx === 5) return { color: 0xcc1c24, roughness: 0.72, metalness: 0.05, emissive: 0x000000, emissiveIntensity: 0 };
  if (boneName === 'head' && idx === 6) return { color: 0xffe47a, roughness: 0.1, metalness: 0.2, emissive: 0xffb82e, emissiveIntensity: 2.2 };
  if (boneName === 'body' && idx === 3) return { color: 0xaa161e, roughness: 0.68, metalness: 0.05, emissive: 0x000000, emissiveIntensity: 0 };
  if (boneName === 'body' && idx === 2) return { color: 0x6e3b1e, roughness: 0.65, metalness: 0.1, emissive: 0x000000, emissiveIntensity: 0 };
  if (boneName === 'right_arm' && idx >= 4) return { color: 0xffe478, roughness: 0.15, metalness: 0.92, emissive: 0xffaa1d, emissiveIntensity: 1.8 };
  if (boneName === 'left_arm' && idx >= 2 && idx <= 4) return { color: 0xb61e24, roughness: 0.42, metalness: 0.25, emissive: 0x000000, emissiveIntensity: 0 };
  if (boneName === 'left_arm' && idx === 5) return { color: 0xf6ca4e, roughness: 0.18, metalness: 0.92, emissive: 0xffaa1d, emissiveIntensity: 1.1 };
  return { color: 0xdfb03c, roughness: 0.28, metalness: 0.78, emissive: 0x000000, emissiveIntensity: 0 };
}

function buildProceduralBrazier() {
  let cubeCount = 0;
  const addBox = (x1, y1, z1, x2, y2, z2, pbr) => {
    cubeCount++;
    const s = 1 / 8;
    const geo = new THREE.BoxGeometry((x2 - x1) * s, (y2 - y1) * s, (z2 - z1) * s);
    const mat = new THREE.MeshStandardMaterial({
      color: pbr.color, roughness: pbr.roughness, metalness: pbr.metalness,
      emissive: pbr.emissive || 0x000000, emissiveIntensity: pbr.emissiveIntensity || 0, wireframe
    });
    const m = new THREE.Mesh(geo, mat);
    m.userData.pbr = pbr;
    m.position.set(((x1 + x2) / 2 - 8) * s, ((y1 + y2) / 2) * s, ((z1 + z2) / 2 - 8) * s);
    m.castShadow = true; m.receiveShadow = true;
    rootGroup.add(m);
  };
  const marble = { color: 0xe6dac2, roughness: 0.28, metalness: 0.08, emissive: 0, emissiveIntensity: 0 };
  const bronze = { color: 0xc98f32, roughness: 0.24, metalness: 0.9, emissive: 0, emissiveIntensity: 0 };
  const fire = { color: 0xff9a1f, roughness: 0.1, metalness: 0.0, emissive: 0xff6a00, emissiveIntensity: 2.6 };
  addBox(2, 0, 2, 14, 2, 14, marble);
  addBox(3, 2, 3, 5, 9, 5, bronze);
  addBox(11, 2, 3, 13, 9, 5, bronze);
  addBox(3, 2, 11, 5, 9, 13, bronze);
  addBox(11, 2, 11, 13, 9, 13, bronze);
  addBox(1, 9, 1, 15, 13, 15, bronze);
  addBox(3, 13, 3, 13, 16, 13, fire);
  radius = MODEL_CAMERA.roman_brazier.radius;
  applyShaderMode();
  if (metaEl) metaEl.textContent = `3D Voxel Block · LabPBR 1.3 Emissive + Bronze F0=238 · ${cubeCount} Elemente`;
}

async function loadGeoModel(modelName) {
  activeModel = modelName;
  while (rootGroup.children.length > 0) rootGroup.remove(rootGroup.children[0]);
  bonesMap.clear();

  if (modelName === 'roman_brazier') {
    buildProceduralBrazier();
    return;
  }

  try {
    const [res, tex] = await Promise.all([
      fetch(`assets/models/${modelName}.geo.json`),
      loadModelTexture(modelName)
    ]);
    const data = await res.json();
    const geom = data['minecraft:geometry'][0];
    const texW = geom.description?.texture_width || 128;
    const texH = geom.description?.texture_height || 128;
    const scale = 1 / 16;
    const deg = Math.PI / 180;

    let cubeCount = 0;
    const boneDefs = geom.bones || [];

    for (const b of boneDefs) {
      const g = new THREE.Group();
      g.name = b.name;
      g.userData.pivot = b.pivot || [0, 0, 0];
      const br = b.rotation || [0, 0, 0];
      g.userData.baseRot = [br[0] * deg, br[1] * deg, br[2] * deg];
      bonesMap.set(b.name, g);
    }

    for (const b of boneDefs) {
      const g = bonesMap.get(b.name);
      const piv = b.pivot || [0, 0, 0];
      const parentGroup = b.parent ? bonesMap.get(b.parent) : null;
      const parentPiv = b.parent && parentGroup ? parentGroup.userData.pivot : [0, 0, 0];

      g.position.set((piv[0] - parentPiv[0]) * scale, (piv[1] - parentPiv[1]) * scale, (piv[2] - parentPiv[2]) * scale);
      g.rotation.set(...g.userData.baseRot);
      if (parentGroup) parentGroup.add(g);
      else rootGroup.add(g);

      (b.cubes || []).forEach((c, idx) => {
        cubeCount++;
        const [sx, sy, sz] = c.size;
        const [ox, oy, oz] = c.origin;
        const pbr = resolveCubePBR(modelName, b.name, idx, c.uv);
        const boxGeo = new THREE.BoxGeometry(sx * scale, sy * scale, sz * scale);
        if (tex) {
          applyMinecraftBoxUV(boxGeo, c.uv, c.size, texW, texH);
        }
        const mat = new THREE.MeshStandardMaterial({
          map: tex || null,
          color: tex ? 0xffffff : pbr.color,
          roughness: pbr.roughness,
          metalness: pbr.metalness,
          emissive: pbr.emissive || 0x000000,
          emissiveIntensity: pbr.emissiveIntensity || 0,
          wireframe
        });
        const mesh = new THREE.Mesh(boxGeo, mat);
        mesh.userData.pbr = pbr;
        mesh.castShadow = true;
        mesh.receiveShadow = true;

        if (c.rotation) {
          const cp = c.pivot || [ox + sx / 2, oy + sy / 2, oz + sz / 2];
          const holder = new THREE.Group();
          holder.position.set((cp[0] - piv[0]) * scale, (cp[1] - piv[1]) * scale, (cp[2] - piv[2]) * scale);
          holder.rotation.set(c.rotation[0] * deg, c.rotation[1] * deg, c.rotation[2] * deg);
          mesh.position.set((ox + sx / 2 - cp[0]) * scale, (oy + sy / 2 - cp[1]) * scale, (oz + sz / 2 - cp[2]) * scale);
          holder.add(mesh);
          g.add(holder);
        } else {
          mesh.position.set((ox + sx / 2 - piv[0]) * scale, (oy + sy / 2 - piv[1]) * scale, (oz + sz / 2 - piv[2]) * scale);
          g.add(mesh);
        }
      });
    }

    const camCfg = MODEL_CAMERA[modelName] || MODEL_CAMERA.primus_palus;
    radius = camCfg.radius;
    applyShaderMode();
    if (metaEl) {
      metaEl.textContent = `${camCfg.label} · ${boneDefs.length} Bones · ${cubeCount} Cubes · ${irisMode ? 'Iris LabPBR + Glow' : 'Vanilla 64x'}`;
    }
  } catch (err) {
    if (metaEl) metaEl.textContent = '3D-Modell konnte nicht geladen werden.';
    console.error(err);
  }
}

function updateProceduralAnim(t) {
  const rad = Math.PI / 180;
  for (const [, g] of bonesMap) {
    const br = g.userData.baseRot || [0, 0, 0];
    g.rotation.set(br[0], br[1], br[2]);
  }

  // Subtle torch flicker in Iris mode
  if (irisMode && torchLight1) {
    torchLight1.intensity = 2.4 + Math.sin(t * 11) * 0.35;
  }

  if (activeModel === 'war_elephant') {
    const trunk = bonesMap.get('trunk');
    const trunkMid = bonesMap.get('trunk_mid');
    const trunkTip = bonesMap.get('trunk_tip');
    const earL = bonesMap.get('left_ear');
    const earR = bonesMap.get('right_ear');
    const tail = bonesMap.get('tail');
    const head = bonesMap.get('head');
    const fl = bonesMap.get('leg_fl'), fr = bonesMap.get('leg_fr'), bl = bonesMap.get('leg_bl'), br = bonesMap.get('leg_br');

    if (activeAnim === 'idle') {
      const s = Math.sin(t * 1.9);
      if (trunk) trunk.rotation.x += s * 8 * rad;
      if (trunkMid) trunkMid.rotation.x += s * 12 * rad;
      if (trunkTip) trunkTip.rotation.x += s * 16 * rad;
      if (earL) earL.rotation.y += Math.sin(t * 1.7) * 14 * rad;
      if (earR) earR.rotation.y -= Math.sin(t * 1.7) * 14 * rad;
      if (tail) tail.rotation.z += Math.sin(t * 2.5) * 8 * rad;
    } else if (activeAnim === 'walk') {
      const s = Math.sin(t * 5) * 22 * rad;
      if (fl) fl.rotation.x += s;
      if (br) br.rotation.x += s;
      if (fr) fr.rotation.x -= s;
      if (bl) bl.rotation.x -= s;
      if (trunk) trunk.rotation.x += Math.sin(t * 5) * 10 * rad;
      if (trunkMid) trunkMid.rotation.x += Math.sin(t * 5 - 0.5) * 14 * rad;
    } else if (activeAnim === 'attack') {
      const swing = Math.sin(t * 6.5);
      if (head) head.rotation.x -= Math.max(0, swing) * 28 * rad;
      if (trunk) trunk.rotation.x -= swing * 35 * rad;
      if (trunkMid) trunkMid.rotation.x -= swing * 28 * rad;
      if (trunkTip) trunkTip.rotation.x -= swing * 22 * rad;
    }
  } else if (activeModel === 'primus_palus') {
    const rArm = bonesMap.get('right_arm'), lArm = bonesMap.get('left_arm');
    const rLeg = bonesMap.get('right_leg'), lLeg = bonesMap.get('left_leg'), body = bonesMap.get('body');

    if (activeAnim === 'idle') {
      if (rArm) rArm.rotation.x += Math.sin(t * 2) * 7 * rad;
      if (lArm) lArm.rotation.x -= Math.sin(t * 2) * 5 * rad;
    } else if (activeAnim === 'walk') {
      const s = Math.sin(t * 6) * 28 * rad;
      if (rLeg) rLeg.rotation.x += s;
      if (lLeg) lLeg.rotation.x -= s;
      if (rArm) rArm.rotation.x -= s * 0.7;
    } else if (activeAnim === 'attack') {
      const strike = Math.sin(t * 8);
      if (rArm) rArm.rotation.x += (-48 + strike * 58) * rad;
      if (body) body.rotation.y += strike * 20 * rad;
    }
  } else if (activeModel === 'arena_lion') {
    const head = bonesMap.get('head'), jaw = bonesMap.get('jaw'), mane = bonesMap.get('mane'), tail = bonesMap.get('tail'), body = bonesMap.get('body');
    const fl = bonesMap.get('leg_fl'), fr = bonesMap.get('leg_fr'), bl = bonesMap.get('leg_bl'), br = bonesMap.get('leg_br');

    if (activeAnim === 'idle') {
      if (head) head.rotation.x += Math.sin(t * 2.1) * 5 * rad;
      if (jaw) jaw.rotation.x += (4 + Math.sin(t * 2.1) * 4) * rad;
      if (tail) tail.rotation.z += Math.sin(t * 2.8) * 16 * rad;
      if (mane) mane.rotation.z += Math.sin(t * 1.6) * 2 * rad;
    } else if (activeAnim === 'walk') {
      const s = Math.sin(t * 7) * 28 * rad;
      if (fl) fl.rotation.x += s;
      if (br) br.rotation.x += s;
      if (fr) fr.rotation.x -= s;
      if (bl) bl.rotation.x -= s;
      if (tail) tail.rotation.x += Math.sin(t * 7) * 10 * rad;
      if (head) head.rotation.x += Math.cos(t * 7) * 4 * rad;
    } else if (activeAnim === 'attack') {
      const pounce = Math.sin(t * 7.5);
      if (body) body.rotation.x -= Math.max(0, pounce) * 16 * rad;
      if (jaw) jaw.rotation.x += (18 + Math.max(0, pounce) * 24) * rad;
      if (fl) fl.rotation.x -= Math.max(0, pounce) * 42 * rad;
      if (fr) fr.rotation.x -= Math.max(0, pounce) * 42 * rad;
      if (tail) tail.rotation.z += Math.sin(t * 11) * 22 * rad;
    }
  } else if (activeModel === 'quadriga') {
    const wheelL = bonesMap.get('wheel_left');
    const wheelR = bonesMap.get('wheel_right');
    const chassis = bonesMap.get('chassis');
    const pole = bonesMap.get('pole');

    if (activeAnim === 'idle') {
      if (chassis) chassis.rotation.x += Math.sin(t * 1.8) * 1.5 * rad;
      if (pole) pole.rotation.x += Math.sin(t * 1.8) * 2 * rad;
    } else if (activeAnim === 'walk') {
      const spin = -t * 5.2;
      if (wheelL) wheelL.rotation.x = spin;
      if (wheelR) wheelR.rotation.x = spin;
      if (chassis) chassis.rotation.z += Math.sin(t * 9) * 1.6 * rad;
    } else if (activeAnim === 'attack') {
      const spin = -t * 12.5;
      if (wheelL) wheelL.rotation.x = spin;
      if (wheelR) wheelR.rotation.x = spin;
      if (chassis) {
        chassis.rotation.x += Math.sin(t * 14) * 3.2 * rad;
        chassis.rotation.z += Math.cos(t * 11) * 2.4 * rad;
      }
    }
  }
}

const clock = new THREE.Clock();
function animate() {
  requestAnimationFrame(animate);
  const t = clock.getElapsedTime();
  if (autoRotate && !isDragging) theta += 0.0045;
  updateProceduralAnim(t);

  const lookY = (MODEL_CAMERA[activeModel] || MODEL_CAMERA.primus_palus).lookY;
  camera.position.set(
    radius * Math.sin(phi) * Math.sin(theta),
    lookY + radius * Math.cos(phi),
    radius * Math.sin(phi) * Math.cos(theta)
  );
  camera.lookAt(0, lookY, 0);
  renderer.render(scene, camera);
}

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

const irisBtn = document.getElementById('btn-iris-mode');
if (irisBtn) {
  irisBtn.addEventListener('click', () => {
    irisMode = !irisMode;
    irisBtn.classList.toggle('active', irisMode);
    irisBtn.textContent = irisMode ? '✨ Iris LabPBR Lighting: AN' : '🌑 Vanilla 64x Lighting';
    applyShaderMode();
    loadGeoModel(activeModel);
  });
}

const wireBtn = document.getElementById('btn-wireframe');
if (wireBtn) {
  wireBtn.addEventListener('click', () => {
    wireframe = !wireframe;
    wireBtn.classList.toggle('active', wireframe);
    rootGroup.traverse((o) => { if (o.isMesh && o.material) o.material.wireframe = wireframe; });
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
