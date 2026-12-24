// Modrinth에서 모드를 검색하고, 필요한 의존 모드까지 함께 설치합니다.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { getJson, postJson, download } = require('./net');

const API = 'https://api.modrinth.com/v2';
const INDEX = '.cwo-mods.json'; // 어떤 파일이 어떤 프로젝트인지 기록

// 버튼 한 번으로 설치하는 묶음: [slug, 제목] (제목은 "이미 설치됨" 확인에 씀)
const PACKS = {
  performance: [['sodium', 'Sodium'], ['lithium', 'Lithium'], ['ferrite-core', 'FerriteCore'], ['entityculling', 'Entity Culling'], ['immediatelyfast', 'ImmediatelyFast']],
  shaders: [['iris', 'Iris Shaders']],
  handy: [['modmenu', 'Mod Menu'], ['appleskin', 'AppleSkin'], ['mouse-tweaks', 'Mouse Tweaks'], ['shulkerboxtooltip', 'Shulker Box Tooltip']],
  looks: [['3dskinlayers', '3D Skin Layers'], ['not-enough-animations', 'Not Enough Animations'], ['lambdynamiclights', 'LambDynamicLights']],
  minimap: [['xaeros-minimap', "Xaero's Minimap"]],
  voice: [['simple-voice-chat', 'Simple Voice Chat']],
};
const norm = (t) => String(t || '').toLowerCase().replace(/[^a-z0-9]/g, '');

function readIndex(modsDir) {
  try {
    return JSON.parse(fs.readFileSync(path.join(modsDir, INDEX), 'utf8'));
  } catch {
    return {};
  }
}

function writeIndex(modsDir, idx) {
  fs.writeFileSync(path.join(modsDir, INDEX), JSON.stringify(idx, null, 2));
}

const PAGE = 24;

/**
 * 모드 찾기. query가 비어 있으면 인기 순. category: Modrinth 분류 이름(없으면 전체)
 * 반환: { hits, total, next(다음 offset, 없으면 null) }
 */
async function search(query, gameVersion, { category = '', offset = 0, loader = 'fabric' } = {}) {
  const q = String(query || '').trim();
  const facets = [['project_type:mod'], [`categories:${loader}`], [`versions:${gameVersion}`]];
  if (category) facets.push([`categories:${category}`]);
  if (!q) facets.push(['categories!=library']); // 인기 목록에는 혼자서는 쓸모없는 "라이브러리"를 빼기
  const url = `${API}/search?limit=${PAGE}&offset=${offset}&index=${q ? 'relevance' : 'downloads'}&query=${encodeURIComponent(q)}&facets=${encodeURIComponent(JSON.stringify(facets))}`;
  const res = await getJson(url);
  return {
    total: res.total_hits,
    next: offset + res.hits.length < res.total_hits && res.hits.length ? offset + res.hits.length : null,
    hits: res.hits.map((h) => ({
      id: h.project_id,
      slug: h.slug,
      title: h.title,
      description: h.description,
      icon: h.icon_url,
      downloads: h.downloads,
      author: h.author,
    })),
  };
}

/**
 * 프로젝트(id 또는 slug)를 modsDir에 설치. 필수 의존 모드도 재귀적으로 설치합니다.
 * 반환: 새로 설치한 모드 제목 목록
 */
async function install(idOrSlug, gameVersion, modsDir, loader = 'fabric', seen = new Set(), log = () => {}) {
  fs.mkdirSync(modsDir, { recursive: true });
  const project = await getJson(`${API}/project/${encodeURIComponent(idOrSlug)}`);
  if (seen.has(project.id)) return [];
  seen.add(project.id);

  const idx = readIndex(modsDir);
  const q = `game_versions=${encodeURIComponent(JSON.stringify([gameVersion]))}&loaders=${encodeURIComponent(JSON.stringify([loader]))}`;
  const versions = await getJson(`${API}/project/${project.id}/version?${q}`);
  if (!versions.length) throw new Error(`${project.title} has no version for ${gameVersion} (${loader})`);
  const v = versions.find((x) => x.version_type === 'release') || versions[0];
  const file = v.files.find((f) => f.primary) || v.files[0];

  const installed = [];
  const prev = idx[project.id];
  if (!(prev && prev.file === file.filename && fs.existsSync(path.join(modsDir, file.filename)))) {
    if (prev && prev.file !== file.filename) fs.rmSync(path.join(modsDir, prev.file), { force: true });
    log(`Downloading ${project.title} ${v.version_number}`);
    await download(file.url, path.join(modsDir, file.filename));
    idx[project.id] = { file: file.filename, slug: project.slug, title: project.title, version: v.version_number, icon: project.icon_url };
    writeIndex(modsDir, idx);
    installed.push(project.title);
  }

  for (const dep of v.dependencies || []) {
    if (dep.dependency_type === 'required' && dep.project_id) {
      installed.push(...(await install(dep.project_id, gameVersion, modsDir, loader, seen, log)));
    }
  }
  return installed;
}

async function installPack(name, gameVersion, modsDir, log) {
  const ids = PACKS[name];
  if (!ids) throw new Error('Unknown pack: ' + name);
  const seen = new Set();
  const done = [];
  const failed = [];
  for (const [id, title] of ids) {
    try {
      done.push(...(await install(id, gameVersion, modsDir, 'fabric', seen, log)));
    } catch (e) {
      failed.push(title); // 화면에는 이름만, 자세한 이유는 기록에
      log(`[Warning] ${title}: ${e.message}`);
    }
  }
  return { done, failed };
}

/** 묶음마다 이미 몇 개가 설치되어 있는지 { performance: { have, total }, ... } */
function packStatus(modsDir) {
  const have = new Set();
  for (const info of Object.values(readIndex(modsDir))) { have.add(info.slug); have.add(norm(info.title)); }
  const out = {};
  for (const [name, mods] of Object.entries(PACKS)) {
    out[name] = { have: mods.filter(([slug, title]) => have.has(slug) || have.has(norm(title))).length, total: mods.length };
  }
  return out;
}

/** 설치된 jar 목록 (Modrinth에서 받은 건 제목/아이콘 포함) */
function list(modsDir) {
  if (!fs.existsSync(modsDir)) return [];
  const idx = readIndex(modsDir);
  const byFile = {};
  for (const [id, info] of Object.entries(idx)) byFile[info.file] = { id, ...info };
  return fs.readdirSync(modsDir)
    .filter((f) => f.endsWith('.jar') || f.endsWith('.jar.disabled'))
    .map((f) => {
      const base = f.replace(/\.disabled$/, '');
      const info = byFile[base] || {};
      const cwo = f.startsWith('cwo-client');
      return {
        file: f,
        title: info.title || (cwo ? 'Cwo Client' : base.replace(/\.jar$/, '')),
        version: info.version || '',
        icon: info.icon || null,
        enabled: !f.endsWith('.disabled'),
        cwo,
        required: cwo || info.slug === 'fabric-api' || info.title === 'Fabric API',
      };
    })
    .sort((a, b) => Number(b.cwo) - Number(a.cwo) || Number(b.required) - Number(a.required) || a.title.localeCompare(b.title));
}

/** 이 폴더에 Modrinth로 설치된 프로젝트 id 목록 (검색 결과에 "Installed" 표시용) */
function installedIds(modsDir) {
  return Object.keys(readIndex(modsDir));
}

/** 켜져 있는 모드 개수 */
function count(modsDir) {
  if (!fs.existsSync(modsDir)) return 0;
  return fs.readdirSync(modsDir).filter((f) => f.endsWith('.jar')).length;
}

function sha1(file) {
  return crypto.createHash('sha1').update(fs.readFileSync(file)).digest('hex');
}

/**
 * Modrinth로 받은 모드를 전부 gameVersion용 최신 파일로 바꿉니다.
 * 모드마다 두 번씩 묻지 않고, 파일 해시로 한 번에 물어봅니다 (POST /version_files/update).
 * 새 버전용 파일이 없는 모드는 꺼둡니다(.disabled).
 */
async function updateAll(modsDir, gameVersion, log = () => {}) {
  const idx = readIndex(modsDir);
  const byHash = {};
  for (const [id, info] of Object.entries(idx)) {
    const p = path.join(modsDir, info.file);
    if (fs.existsSync(p)) byHash[sha1(p)] = id; // 꺼둔 모드(.disabled)는 그대로 둠
  }
  const hashes = Object.keys(byHash);
  if (!hashes.length) return { updated: [], disabled: [] };

  const latest = await postJson(`${API}/version_files/update`, {
    hashes, algorithm: 'sha1', loaders: ['fabric'], game_versions: [gameVersion],
  });

  const updated = [];
  const disabled = [];
  const seen = new Set(Object.values(byHash));
  const deps = [];
  for (const [hash, id] of Object.entries(byHash)) {
    const info = idx[id];
    const v = latest[hash];
    if (!v) { // 이 버전용 파일이 아직 없음
      const p = path.join(modsDir, info.file);
      fs.renameSync(p, p + '.disabled');
      disabled.push(info.title || id);
      log(`[Warning] ${info.title || id} has no version for ${gameVersion} — disabled`);
      continue;
    }
    if (v.version_type !== 'release') { // 정식판을 고르는 규칙은 install()에 맡김
      try { updated.push(...(await install(id, gameVersion, modsDir, 'fabric', seen, log))); } catch (e) { log(`[Warning] ${info.title}: ${e.message}`); }
      continue;
    }
    const file = v.files.find((f) => f.primary) || v.files[0];
    if (file.filename !== info.file) {
      log(`Downloading ${info.title} ${v.version_number}`);
      await download(file.url, path.join(modsDir, file.filename));
      fs.rmSync(path.join(modsDir, info.file), { force: true });
      idx[id] = { ...info, file: file.filename, version: v.version_number };
      updated.push(info.title);
    }
    for (const d of v.dependencies || []) if (d.dependency_type === 'required' && d.project_id) deps.push(d.project_id);
  }
  writeIndex(modsDir, idx);
  // 새 버전에서 새로 필요해진 의존 모드
  for (const dep of deps) {
    if (idx[dep] || seen.has(dep)) continue;
    try { updated.push(...(await install(dep, gameVersion, modsDir, 'fabric', seen, log))); } catch (e) { log(`[Warning] ${e.message}`); }
  }
  return { updated, disabled };
}

function remove(modsDir, file) {
  const safe = path.basename(file);
  fs.rmSync(path.join(modsDir, safe), { force: true });
  const idx = readIndex(modsDir);
  for (const [id, info] of Object.entries(idx)) {
    if (info.file === safe.replace(/\.disabled$/, '')) delete idx[id];
  }
  writeIndex(modsDir, idx);
}

/** 모드 켜기/끄기: 파일 이름 끝에 .disabled 를 붙였다 뗐다 합니다 */
function toggle(modsDir, file) {
  const safe = path.basename(file);
  const from = path.join(modsDir, safe);
  const to = safe.endsWith('.disabled') ? from.replace(/\.disabled$/, '') : from + '.disabled';
  fs.rmSync(to, { force: true }); // 같은 이름이 남아 있으면 윈도우에서 이름 바꾸기가 실패함
  fs.renameSync(from, to);
}

module.exports = { packStatus, search, install, installPack, list, remove, toggle, installedIds, count, updateAll, PACKS };
