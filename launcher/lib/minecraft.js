// 버전 목록, 자바 자동 설치, Fabric 설치, 게임 실행
const fs = require('fs');
const path = require('path');
const os = require('os');
const { Client } = require('minecraft-launcher-core');
const AdmZip = require('adm-zip');
const tar = require('tar');
const { getJson, download, downloadSystem } = require('./net');
const modrinth = require('./modrinth');

const MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const FABRIC_META = 'https://meta.fabricmc.net/v2';
const CWO_MC_VERSION = '1.21.4'; // 새 프로필의 기본 버전

// ---------- Cwo 모드 jar (버전마다 따로: cwo-client-<모드버전>+<마크버전>.jar) ----------
let appRef = null;
function setApp(app) { appRef = app; }

function bundledJars() {
  if (!appRef) return [];
  const dir = bundledModsDir(appRef);
  try { return fs.readdirSync(dir).filter((f) => f.startsWith('cwo-client') && f.endsWith('.jar')).map((f) => path.join(dir, f)); }
  catch { return []; }
}

/** 이 마인크래프트 버전용 Cwo jar 경로 (없으면 null) */
function cwoJarFor(version) {
  return bundledJars().find((p) => path.basename(p).endsWith('+' + version + '.jar')) || null;
}

/** Cwo 모드를 쓸 수 있는 버전인지 */
function isSupported(version) {
  return !!cwoJarFor(version);
}

/** Cwo 모드가 들어 있는 버전 목록 */
function supportedVersions() {
  return bundledJars().map((p) => path.basename(p).replace(/^.*\+/, '').replace(/\.jar$/, ''));
}

let manifestCache = null;

async function manifest() {
  if (!manifestCache) manifestCache = await getJson(MANIFEST);
  return manifestCache;
}

async function listVersions(includeSnapshots) {
  const m = await manifest();
  return m.versions
    .filter((v) => v.type === 'release' || (includeSnapshots && v.type === 'snapshot'))
    .map((v) => ({ id: v.id, type: v.type, cwo: isSupported(v.id) }));
}

async function versionJson(id) {
  const m = await manifest();
  const entry = m.versions.find((v) => v.id === id);
  if (!entry) throw new Error('Unknown version: ' + id);
  return getJson(entry.url);
}

// ---------- 자바 ----------
function findJavaBinary(dir) {
  const exe = process.platform === 'win32' ? 'javaw.exe' : 'java';
  const stack = [dir];
  while (stack.length) {
    const d = stack.pop();
    let entries;
    try { entries = fs.readdirSync(d, { withFileTypes: true }); } catch { continue; }
    for (const e of entries) {
      const p = path.join(d, e.name);
      if (e.isDirectory()) stack.push(p);
      else if (e.name === exe && path.basename(path.dirname(p)) === 'bin') return p;
    }
  }
  return null;
}

/** 압축 파일이 진짜 zip/tar.gz 인지 앞부분만 보고 확인 (중간에 끊긴 다운로드·차단 페이지 거르기) */
function looksLikeArchive(file, zip) {
  const fd = fs.openSync(file, 'r');
  const head = Buffer.alloc(4);
  fs.readSync(fd, head, 0, 4, 0);
  fs.closeSync(fd);
  return zip ? head[0] === 0x50 && head[1] === 0x4b : head[0] === 0x1f && head[1] === 0x8b;
}

function sha256(file) {
  const crypto = require('crypto');
  return new Promise((resolve, reject) => {
    const h = crypto.createHash('sha256');
    fs.createReadStream(file).on('data', (d) => h.update(d)).on('error', reject).on('end', () => resolve(h.digest('hex')));
  });
}

/** zip 풀기: 윈도우 내장 tar.exe → PowerShell → adm-zip 순서로 시도 (adm-zip은 큰 zip에서 가끔 실패) */
async function extractZip(archive, dir) {
  const { execFile } = require('child_process');
  const run = (cmd, args) => new Promise((resolve, reject) =>
    execFile(cmd, args, { windowsHide: true, maxBuffer: 1 << 24 }, (err, _o, stderr) => (err ? reject(new Error(stderr || err.message)) : resolve())));
  const errors = [];
  if (process.platform === 'win32') {
    const sysTar = path.join(process.env.SystemRoot || 'C:\\Windows', 'System32', 'tar.exe');
    if (fs.existsSync(sysTar)) {
      try { await run(sysTar, ['-xf', archive, '-C', dir]); return; } catch (e) { errors.push('tar: ' + e.message); }
    }
    try {
      await run('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command',
        `Expand-Archive -LiteralPath '${archive.replace(/'/g, "''")}' -DestinationPath '${dir.replace(/'/g, "''")}' -Force`]);
      return;
    } catch (e) { errors.push('powershell: ' + e.message); }
  }
  try { new AdmZip(archive).extractAllTo(dir, true); return; } catch (e) { errors.push('adm-zip: ' + e.message); }
  throw new Error('Could not unzip Java (' + errors.join(' | ') + ')');
}

/** 필요한 자바 메이저 버전을 root/runtime 에 받아두고 경로를 돌려줍니다 (Adoptium Temurin JRE)
 *  같은 자바를 동시에 두 번 받으면 같은 파일에 겹쳐 써서 깨지므로, 진행 중이면 그걸 기다립니다 */
const javaJobs = new Map();
function ensureJava(root, major, onStatus) {
  const key = path.join(root, 'runtime', `java-${major}`);
  if (!javaJobs.has(key)) {
    javaJobs.set(key, ensureJavaNow(root, major, onStatus).finally(() => javaJobs.delete(key)));
  }
  return javaJobs.get(key);
}

async function ensureJavaNow(root, major, onStatus) {
  const dir = path.join(root, 'runtime', `java-${major}`);
  const okMark = path.join(dir, '.cwo-ok');
  // 설치가 끝까지 된 것만 믿기 (중간에 실패한 폴더는 지우고 다시)
  if (fs.existsSync(okMark)) {
    const existing = findJavaBinary(dir);
    if (existing) return existing;
  }
  fs.rmSync(dir, { recursive: true, force: true });

  const osName = { win32: 'windows', darwin: 'mac', linux: 'linux' }[process.platform];
  const arch = { x64: 'x64', arm64: 'aarch64' }[process.arch] || 'x64';
  const zip = process.platform === 'win32';
  // 받을 때마다 다른 파일 이름 (예전에 남은 파일·다른 창과 안 겹치게)
  const archive = path.join(root, 'runtime', `java-${major}-${process.pid}-${Date.now()}${zip ? '.zip' : '.tar.gz'}`);

  // 파일 주소·크기·체크섬을 먼저 받아서 다운로드가 온전한지 확인
  let pkg = null;
  try {
    const assets = await getJson(`https://api.adoptium.net/v3/assets/latest/${major}/hotspot?architecture=${arch}&image_type=jre&os=${osName}&vendor=eclipse`);
    pkg = assets?.[0]?.binary?.package || null;
  } catch { /* 아래 기본 주소로 */ }
  const url = pkg?.link || `https://api.adoptium.net/v3/binary/latest/${major}/ga/${osName}/${arch}/jre/hotspot/normal/eclipse`;

  // 압축 풀고 java 가 실제로 켜지는지까지 확인
  const unpack = async () => {
    onStatus(`Extracting Java ${major}...`, 1);
    fs.rmSync(dir, { recursive: true, force: true });
    fs.mkdirSync(dir, { recursive: true });
    if (zip) await extractZip(archive, dir);
    else await tar.x({ file: archive, cwd: dir });
    const bin = findJavaBinary(dir);
    if (!bin) throw new Error('Java was unpacked but javaw was not found');
    if (process.platform !== 'win32') fs.chmodSync(bin, 0o755);
    await checkJavaRuns(bin);
    fs.writeFileSync(okMark, url);
    fs.rmSync(archive, { force: true });
    return bin;
  };

  // 1·3번째는 앱 안에서, 2번째는 윈도우 내장 curl 로 받기 (한 방법이 계속 깨지는 PC 대비)
  const tries = [
    { how: 'app', label: `Downloading Java ${major}...` },
    { how: 'system', label: `Downloading Java ${major} (retry 1)...` },
    { how: 'app', label: `Downloading Java ${major} (retry 2)...` },
  ];
  // 체크섬은 API 값 + GitHub 의 공식 .sha256.txt 둘 다 받아 둠 (어느 쪽과든 맞으면 통과, 안 맞으면 절대 설치 안 함)
  const expected = new Set();
  if (pkg?.checksum) expected.add(pkg.checksum.toLowerCase());
  const officialSums = async () => {
    if (!pkg?.checksum_link) return;
    try {
      const res = await fetch(pkg.checksum_link);
      const m = res.ok && (await res.text()).match(/[0-9a-f]{64}/i);
      if (m) expected.add(m[0].toLowerCase());
    } catch { /* API 값만으로 */ }
  };
  const errors = [];
  for (const t of tries) {
    try {
      fs.rmSync(archive, { force: true });
      onStatus(t.label, 0);
      if (t.how === 'system') await downloadSystem(url, archive);
      else await download(url, archive, (got, total) => total && onStatus(t.label, got / total));

      const size = fs.statSync(archive).size;
      if (pkg?.size && size !== pkg.size) throw new Error(`download was cut off (${size} of ${pkg.size} bytes)`);
      if (!looksLikeArchive(archive, zip)) throw new Error('downloaded file is not a Java archive (blocked by network or antivirus?)');
      if (expected.size) {
        onStatus(`Checking Java ${major}...`, 1);
        const got = await sha256(archive);
        if (!expected.has(got)) {
          await officialSums();
          if (!expected.has(got)) throw new Error(`checksum mismatch (got ${got.slice(0, 12)}…)`);
        }
      }
      return await unpack();
    } catch (e) {
      errors.push(`[${t.how}] ${e.message || e}`);
    }
  }

  fs.rmSync(archive, { force: true });
  fs.rmSync(dir, { recursive: true, force: true });
  const hint = errors.every((e) => /checksum mismatch/.test(e))
    ? ' — the file keeps arriving changed. Antivirus, a VPN or a network filter may be altering downloads; try pausing it or another network.'
    : '';
  throw new Error(errors.join(' / ') + hint);
}

/** 받은 자바가 진짜 실행되는지 (java -version) */
function checkJavaRuns(bin) {
  const { execFile } = require('child_process');
  const javaExe = process.platform === 'win32' ? bin.replace(/javaw\.exe$/i, 'java.exe') : bin;
  return new Promise((resolve, reject) =>
    execFile(javaExe, ['-version'], { windowsHide: true, timeout: 30000 }, (err, _o, stderr) =>
      err ? reject(new Error('Java does not start: ' + String(stderr || err.message).trim().split('\n')[0])) : resolve()));
}

// ---------- Fabric ----------
async function installFabric(root, gameVersion) {
  const loaders = await getJson(`${FABRIC_META}/versions/loader/${encodeURIComponent(gameVersion)}`);
  if (!loaders.length) throw new Error(`Fabric does not support ${gameVersion} yet`);
  const loader = (loaders.find((l) => l.loader.stable) || loaders[0]).loader.version;
  const id = `fabric-loader-${loader}-${gameVersion}`;
  const file = path.join(root, 'versions', id, `${id}.json`);
  if (!fs.existsSync(file)) {
    const profile = await getJson(`${FABRIC_META}/versions/loader/${encodeURIComponent(gameVersion)}/${loader}/profile/json`);
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, JSON.stringify(profile, null, 2));
  }
  return id;
}

function bundledModsDir(app) {
  return app.isPackaged
    ? path.join(process.resourcesPath, 'bundled-mods')
    : path.join(__dirname, '..', 'bundled-mods');
}

/** 버전별 게임 폴더 (월드/설정/모드가 버전끼리 섞이지 않게) */
function profileDir(root, version, fabric) {
  return path.join(root, 'profiles', fabric ? `${version}-fabric` : version);
}

// ---------- 실행 ----------
let running = null;
let runningProc = null;
let startedAt = 0;
let stopping = false;

const FILE_KINDS = { assets: 'sounds and textures', 'assets-copy': 'sounds and textures', classes: 'libraries', natives: 'system files', 'classes-custom': 'Fabric', 'classes-maven-custom': 'Fabric' };

/**
 * opts: { root, version, fabric, ramGB, javaPath, auth, gameDir, bridgeFile }
 *   gameDir: 프로필 폴더 (모드·설정·월드). 없으면 버전별 폴더
 * hooks: { status(text, progress), log(line), closed(code) }
 */
async function launch(app, opts, hooks) {
  if (running) throw new Error('The game is already running');
  const { root, version, fabric, ramGB, auth } = opts;
  fs.mkdirSync(root, { recursive: true });

  const step = async (name, fn) => {
    try { return await fn(); } catch (e) { throw new Error(`${name} failed: ${e.message || e}`); }
  };
  hooks.status('Checking version info...', 0);
  const vjson = await step('Reading Minecraft version info', () => versionJson(version));
  const major = vjson.javaVersion?.majorVersion || 8;
  const javaPath = opts.javaPath || (await step('Installing Java ' + major, () => ensureJava(root, major, hooks.status)));

  const gameDir = opts.gameDir || profileDir(root, version, fabric);
  const modsDir = path.join(gameDir, 'mods');
  let custom;

  if (fabric) {
    hooks.status('Installing Fabric...', 0);
    custom = await step('Installing Fabric', () => installFabric(root, version));
    fs.mkdirSync(modsDir, { recursive: true });

    hooks.status('Checking Fabric API...', 0);
    try {
      await modrinth.install('fabric-api', version, modsDir, 'fabric', new Set(), hooks.log);
    } catch (e) {
      hooks.log('[Warning] Fabric API install failed: ' + e.message);
    }

    // 이 버전에 맞는 Cwo jar 하나만 두기 (다른 버전용·예전 jar는 지움)
    setApp(app);
    const jar = cwoJarFor(version);
    const keep = jar ? path.basename(jar) : null;
    const cwoFiles = fs.readdirSync(modsDir).filter((f) => f.startsWith('cwo-client'));
    // Mods 페이지에서 Cwo를 꺼 두었으면(.disabled) 그대로 꺼 둠. 켜진 파일이 같이 있으면 켜진 것으로 봄
    const turnedOff = cwoFiles.some((f) => f.endsWith('.jar.disabled')) && !cwoFiles.some((f) => f.endsWith('.jar'));
    const want = keep && (turnedOff ? keep + '.disabled' : keep);
    for (const old of cwoFiles) if (old !== want) fs.rmSync(path.join(modsDir, old), { force: true });
    if (jar) fs.copyFileSync(jar, path.join(modsDir, want));
    if (jar && turnedOff) hooks.log('[Info] Cwo Client is turned off for this profile (Mods page)');
    else if (jar) hooks.log(`[Info] Using ${keep}`);
    else hooks.log(`[Info] Cwo Client is not available for ${version} — starting Fabric without it`);
  }

  const client = new Client();
  running = client;
  client.on('debug', (e) => hooks.log(String(e)));
  client.on('data', (e) => hooks.log(String(e).trimEnd()));
  client.on('progress', (e) => {
    const p = e.total ? e.task / e.total : 0;
    hooks.status(`Downloading ${FILE_KINDS[e.type] || 'game files'} (${e.task} of ${e.total})`, p);
  });
  client.on('close', (code) => {
    running = null;
    runningProc = null;
    hooks.closed(code, { stopped: stopping, playMs: startedAt ? Date.now() - startedAt : 0 });
    stopping = false;
    startedAt = 0;
  });

  hooks.status('Starting game...', 1);
  let proc;
  try {
    proc = await client.launch({
      authorization: auth,
      root,
      javaPath,
      version: { number: version, type: vjson.type === 'snapshot' ? 'snapshot' : 'release', custom },
      memory: { max: `${ramGB}G`, min: '1G' },
      // 자동 검사 때만: 모든 믹스인을 시작하자마자 적용해 봐서 틀린 곳이 있으면 바로 드러나게
      customArgs: [
        ...(process.env.CWO_TEST_OFFLINE ? ['-Dcwo.mixinAudit=true'] : []),
        ...(opts.bridgeFile ? [`-Dcwo.bridge=${opts.bridgeFile}`] : []), // 게임 안에서 계정 바꾸기 (bridge.js)
      ],
      overrides: { gameDirectory: gameDir, detached: false },
    });
  } catch (e) {
    running = null;
    throw e;
  }
  if (!proc) {
    running = null;
    throw new Error('Could not start the game. Check the log.');
  }
  runningProc = proc;
  startedAt = Date.now();
  hooks.status('Running', 1);
  return { gameDir };
}

function isRunning() {
  return !!running;
}

/** 켜져 있는 게임의 상태 { since } (준비 중이면 since=0, 안 켜져 있으면 null) */
function runningInfo() {
  return running ? { since: startedAt } : null;
}

/** 게임 강제로 끄기 (멈췄을 때) */
function stop() {
  if (!runningProc) return false;
  stopping = true;
  runningProc.kill();
  return true;
}

module.exports = {
  CWO_MC_VERSION, supportedVersions, listVersions, launch, isRunning, runningInfo, stop, profileDir, ensureJava, setApp, isSupported,
};
