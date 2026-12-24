// 프로필: 이름 + 마인크래프트 버전 + 로더(Fabric/바닐라) + 자기만의 게임 폴더(모드·설정·월드)
// 페더 클라이언트처럼 프로필마다 다른 버전, 다른 모드 구성을 따로 가질 수 있습니다.
const { app } = require('electron');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const COLORS = ['#8b5cf6', '#ec4899', '#3b82f6', '#22c55e', '#f59e0b', '#ef4444', '#14b8a6', '#a855f7'];

// 프로필 커버 그림 (src/covers/<이름>.jpg). 안 고르면 프로필마다 하나씩 자동으로 정해짐
const COVERS = ['dusk', 'frost', 'blossom', 'mesa', 'lagoon', 'void'];
function coverOf(p) {
  if (COVERS.includes(p.cover)) return p.cover;
  let h = 0;
  for (const c of String(p.id)) h = (h * 31 + c.charCodeAt(0)) >>> 0;
  return p.dir && p.dir.endsWith('-fabric') ? COVERS[0] : COVERS[h % COVERS.length];
}
const cleanRam = (v) => (v ? Math.max(1, Math.min(64, Number(v))) : null);

const file = () => path.join(app.getPath('userData'), 'profiles.json');

function read() {
  try {
    return JSON.parse(fs.readFileSync(file(), 'utf8'));
  } catch {
    return null;
  }
}

function write(data) {
  fs.mkdirSync(path.dirname(file()), { recursive: true });
  fs.writeFileSync(file(), JSON.stringify(data, null, 2));
}

function newId() {
  return crypto.randomBytes(4).toString('hex');
}

/** 처음 실행이면 기본 프로필을 만들어 둡니다 (예전 버전별 폴더가 있으면 그대로 이어서 씀) */
function load(cwoVersion) {
  let data = read();
  if (data && Array.isArray(data.list) && data.list.length) return data;
  const p = {
    id: newId(),
    name: 'Cwo Client',
    version: cwoVersion,
    loader: 'fabric',
    color: COLORS[0],
    dir: `${cwoVersion}-fabric`, // 예전 런처가 쓰던 폴더 이름과 같게
    ramGB: null,
    created: Date.now(),
    lastPlayed: null,
  };
  data = { selected: p.id, list: [p] };
  write(data);
  return data;
}

function list(cwoVersion) {
  return load(cwoVersion);
}

function get(cwoVersion, id) {
  const data = load(cwoVersion);
  const p = data.list.find((x) => x.id === (id || data.selected)) || data.list[0];
  return p;
}

function gameDir(root, profile) {
  return path.join(root, 'profiles', profile.dir);
}

function cleanName(name) {
  const n = String(name || '').trim().slice(0, 32);
  if (!n) throw new Error('Give the profile a name');
  return n;
}

function create(cwoVersion, { name, version, loader, color, cover, ramGB }) {
  const data = load(cwoVersion);
  const id = newId();
  const p = {
    id,
    name: cleanName(name),
    version: String(version),
    loader: loader === 'vanilla' ? 'vanilla' : 'fabric',
    color: COLORS.includes(color) ? color : COLORS[data.list.length % COLORS.length],
    cover: COVERS.includes(cover) ? cover : undefined,
    dir: `profile-${id}`,
    ramGB: cleanRam(ramGB),
    created: Date.now(),
    lastPlayed: null,
  };
  data.list.push(p);
  data.selected = id;
  write(data);
  return p;
}

function update(cwoVersion, id, patch) {
  const data = load(cwoVersion);
  const p = data.list.find((x) => x.id === id);
  if (!p) throw new Error('Profile not found');
  if (patch.name !== undefined) p.name = cleanName(patch.name);
  if (patch.version !== undefined) p.version = String(patch.version);
  if (patch.loader !== undefined) p.loader = patch.loader === 'vanilla' ? 'vanilla' : 'fabric';
  if (patch.color !== undefined && COLORS.includes(patch.color)) p.color = patch.color;
  if (patch.cover !== undefined && COVERS.includes(patch.cover)) p.cover = patch.cover;
  if (patch.ramGB !== undefined) p.ramGB = cleanRam(patch.ramGB);
  if (patch.addPlayMs) p.playMs = (p.playMs || 0) + patch.addPlayMs;
  if (patch.lastPlayed !== undefined) p.lastPlayed = patch.lastPlayed;
  write(data);
  return p;
}

function select(cwoVersion, id) {
  const data = load(cwoVersion);
  if (!data.list.some((x) => x.id === id)) throw new Error('Profile not found');
  data.selected = id;
  write(data);
  return data;
}

/** 폴더(모드·설정)까지 통째로 복사. 월드(saves)는 크기가 커서 선택 */
function duplicate(cwoVersion, root, id, { withWorlds = false } = {}) {
  const data = load(cwoVersion);
  const src = data.list.find((x) => x.id === id);
  if (!src) throw new Error('Profile not found');
  const copy = { ...src, id: newId(), name: `${src.name} (copy)`.slice(0, 32), created: Date.now(), lastPlayed: null, playMs: 0 };
  copy.dir = `profile-${copy.id}`;
  const from = gameDir(root, src);
  const to = gameDir(root, copy);
  if (fs.existsSync(from)) {
    fs.cpSync(from, to, {
      recursive: true,
      filter: (p) => withWorlds || !path.relative(from, p).split(path.sep).includes('saves'),
    });
  }
  data.list.push(copy);
  data.selected = copy.id;
  write(data);
  return copy;
}

/** 프로필 삭제. deleteFiles면 그 프로필 폴더(모드·월드)도 지웁니다 */
function remove(cwoVersion, root, id, deleteFiles) {
  const data = load(cwoVersion);
  if (data.list.length <= 1) throw new Error('You need at least one profile');
  const p = data.list.find((x) => x.id === id);
  if (!p) throw new Error('Profile not found');
  data.list = data.list.filter((x) => x.id !== id);
  if (data.selected === id) data.selected = data.list[0].id;
  write(data);
  if (deleteFiles) {
    const dir = gameDir(root, p);
    // 프로필 폴더 밖은 절대 지우지 않게 확인
    if (path.dirname(dir) === path.join(root, 'profiles')) fs.rmSync(dir, { recursive: true, force: true });
  }
  return data;
}

module.exports = { COLORS, COVERS, coverOf, list, get, gameDir, create, update, select, duplicate, remove };
