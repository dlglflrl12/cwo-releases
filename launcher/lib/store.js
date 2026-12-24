// 런처 설정과 계정을 userData 폴더의 JSON 파일로 저장합니다.
// 계정 갱신 토큰은 가능하면 OS 보안 저장소(safeStorage)로 암호화합니다.
const { app, safeStorage } = require('electron');
const fs = require('fs');
const path = require('path');

const dir = () => app.getPath('userData');
const file = (name) => path.join(dir(), name);

function readJson(name, fallback) {
  try {
    return JSON.parse(fs.readFileSync(file(name), 'utf8'));
  } catch {
    return fallback;
  }
}

function writeJson(name, data) {
  fs.mkdirSync(dir(), { recursive: true });
  fs.writeFileSync(file(name), JSON.stringify(data, null, 2));
}

const DEFAULT_SETTINGS = {
  gameRoot: null,          // null이면 기본 폴더
  ramGB: 4,
  javaPath: '',            // 비우면 자동 다운로드
  lastVersion: '1.21.4',
  useFabric: true,
  showSnapshots: false,
  closeOnLaunch: false,
  windowSize: null,        // 마지막 창 크기 [너비, 높이]
};

function getSettings() {
  const s = { ...DEFAULT_SETTINGS, ...readJson('settings.json', {}) };
  if (!s.gameRoot) s.gameRoot = path.join(app.getPath('appData'), '.cwoclient');
  return s;
}

function setSettings(patch) {
  const next = { ...getSettings(), ...patch };
  writeJson('settings.json', next);
  return next;
}

// ---------- 계정 ----------
function encrypt(text) {
  if (safeStorage.isEncryptionAvailable()) {
    return { enc: true, data: safeStorage.encryptString(text).toString('base64') };
  }
  return { enc: false, data: text };
}

function decrypt(obj) {
  if (!obj) return null;
  try {
    return obj.enc ? safeStorage.decryptString(Buffer.from(obj.data, 'base64')) : obj.data;
  } catch {
    return null;
  }
}

function getAccounts() {
  return readJson('accounts.json', { selected: null, list: [] });
}

function saveAccount({ uuid, name, refresh }) {
  const acc = getAccounts();
  const entry = { uuid, name, refresh: encrypt(refresh) };
  const i = acc.list.findIndex((a) => a.uuid === uuid);
  if (i >= 0) acc.list[i] = entry; // 목록 순서가 바뀌지 않게 제자리에서 교체
  else acc.list.push(entry);
  acc.selected = uuid;
  writeJson('accounts.json', acc);
}

function getRefreshToken(uuid) {
  const a = getAccounts().list.find((x) => x.uuid === uuid);
  return a ? decrypt(a.refresh) : null;
}

function selectAccount(uuid) {
  const acc = getAccounts();
  acc.selected = uuid;
  writeJson('accounts.json', acc);
}

function removeAccount(uuid) {
  const acc = getAccounts();
  acc.list = acc.list.filter((a) => a.uuid !== uuid);
  if (acc.selected === uuid) acc.selected = acc.list[0]?.uuid ?? null;
  writeJson('accounts.json', acc);
}

/** 화면에 보낼 계정 목록 (토큰 제외) */
function publicAccounts() {
  const acc = getAccounts();
  return { selected: acc.selected, list: acc.list.map(({ uuid, name }) => ({ uuid, name })) };
}

module.exports = {
  getSettings, setSettings,
  saveAccount, getRefreshToken, selectAccount, removeAccount, publicAccounts,
};
