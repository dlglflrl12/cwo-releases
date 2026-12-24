// Cwo Launcher — Electron 메인 프로세스
const { app, BrowserWindow, ipcMain, shell } = require('electron');
const path = require('path');
const store = require('./lib/store');
const auth = require('./lib/auth');
const mc = require('./lib/minecraft');
mc.setApp(require('electron').app);
const modrinth = require('./lib/modrinth');
const profiles = require('./lib/profiles');
const bridge = require('./lib/bridge');
const { autoUpdater } = require('electron-updater');

let win;
const winAlive = () => win && !win.isDestroyed();

function createWindow() {
  const [w, h] = store.getSettings().windowSize || [1180, 740];
  win = new BrowserWindow({
    width: Math.max(940, w),
    height: Math.max(600, h),
    minWidth: 940,
    minHeight: 600,
    show: false,
    frame: false,
    backgroundColor: '#0e0d13',
    title: 'Cwo Launcher',
    icon: path.join(__dirname, 'src', process.platform === 'win32' ? 'icon.ico' : 'icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
    },
  });
  win.loadFile(path.join(__dirname, 'src', 'index.html'));
  win.once('ready-to-show', () => winAlive() && win.show()); // 하얗게 깜빡이지 않게 다 그려진 뒤에 보이기
  win.on('close', () => { if (!win.isMaximized() && !win.isMinimized()) store.setSettings({ windowSize: win.getSize() }); });
  // 외부 링크는 기본 브라우저로
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https:\/\//.test(url)) shell.openExternal(url);
    return { action: 'deny' };
  });
}

// 런처 기록 파일 (설정 → Open logs folder). 문제가 생기면 이 파일을 보면 됩니다.
const fs = require('fs');
const LOG_FILE = () => path.join(app.getPath('userData'), 'logs', 'launcher.log');
function writeLog(line) {
  try {
    fs.mkdirSync(path.dirname(LOG_FILE()), { recursive: true });
    fs.appendFileSync(LOG_FILE(), `[${new Date().toISOString()}] ${line}\n`);
  } catch {}
}

const send = (channel, data) => {
  if (channel === 'log') writeLog(String(data));
  else if (channel === 'status') writeLog('STATUS ' + data.text);
  if (win && !win.isDestroyed()) win.webContents.send(channel, data);
};

// 자동 검사용 (평소에는 꺼져 있음): CWO_TEST_OFFLINE=이름 이면 오프라인 계정으로 실행
const TEST_OFFLINE = process.env.CWO_TEST_OFFLINE || '';

const profilesFor = () => mc.CWO_MC_VERSION;
const profileById = (id) => profiles.get(profilesFor(), id);
const gameDirOf = (p) => profiles.gameDir(store.getSettings().gameRoot, p);
const modsDirOf = (p) => path.join(gameDirOf(p), 'mods');

/** 화면에 보낼 프로필 목록 (모드 개수 포함) */
function profilesView() {
  const data = profiles.list(profilesFor());
  return {
    selected: data.selected,
    covers: profiles.COVERS,
    list: data.list.map((p) => ({ ...p, cover: profiles.coverOf(p), mods: modrinth.count(modsDirOf(p)), cwo: p.loader === 'fabric' && mc.isSupported(p.version) })),
  };
}

// 오류를 { error } 로 감싸 화면에 메시지를 보여줄 수 있게
const handle = (channel, fn) =>
  ipcMain.handle(channel, async (_e, ...args) => {
    try {
      return { ok: true, data: await fn(...args) };
    } catch (e) {
      console.error(channel, e);
      writeLog(`ERROR in ${channel}: ${e.stack || e}`);
      return { ok: false, error: e.message || String(e) };
    }
  });

// ---------- 창 ----------
ipcMain.on('window:minimize', () => win.minimize());
ipcMain.on('window:maximize', () => (win.isMaximized() ? win.unmaximize() : win.maximize()));
ipcMain.on('window:close', () => win.close());

// ---------- 설정 ----------
handle('settings:get', () => ({ ...store.getSettings(), cwoVersion: mc.CWO_MC_VERSION, cwoVersions: mc.supportedVersions(),
  appVersion: app.getVersion(), systemRamGB: Math.round(require('os').totalmem() / 1024 ** 3) }));
handle('settings:set', (patch) => store.setSettings(patch));
handle('folder:open', (which, profileId) => {
  const s = store.getSettings();
  const p = profileById(profileId);
  const target = which === 'mods' ? modsDirOf(p) : which === 'profile' ? gameDirOf(p) : s.gameRoot;
  require('fs').mkdirSync(target, { recursive: true });
  return shell.openPath(target);
});

// ---------- 계정 ----------
handle('accounts:list', () => store.publicAccounts());
handle('accounts:login', () => auth.login());
handle('accounts:select', (uuid) => store.selectAccount(uuid));
handle('accounts:remove', (uuid) => auth.forget(uuid));

// ---------- 버전 ----------
handle('versions:list', (snapshots) => mc.listVersions(snapshots));

// ---------- 프로필 ----------
handle('profiles:list', () => profilesView());
handle('profiles:select', (id) => { profiles.select(profilesFor(), id); return profilesView(); });
handle('profiles:create', async (opts) => {
  const p = profiles.create(profilesFor(), opts);
  const report = { installed: [], failed: [] };
  if (p.loader === 'fabric') {
    const dir = modsDirOf(p);
    // 다른 프로필의 모드를 가져오기
    if (opts.copyFrom) {
      const src = profileById(opts.copyFrom);
      const fs = require('fs');
      const from = modsDirOf(src);
      if (fs.existsSync(from)) {
        fs.mkdirSync(dir, { recursive: true });
        for (const f of fs.readdirSync(from)) {
          if (f.startsWith('cwo-client')) continue; // Cwo 모드는 실행할 때 알맞게 넣음
          fs.copyFileSync(path.join(from, f), path.join(dir, f));
        }
        if (src.version !== p.version) {
          send('status', { text: `Updating copied mods for ${p.version}...`, progress: 0 });
          const r = await modrinth.updateAll(dir, p.version, (l) => send('log', l));
          report.failed.push(...r.disabled);
        }
      }
    }
    // 시작 묶음 (성능 팩 등)
    for (const pack of opts.packs || []) {
      send('status', { text: `Installing ${pack} pack...`, progress: 0 });
      try {
        const r = await modrinth.installPack(pack, p.version, dir, (l) => send('log', l));
        report.installed.push(...r.done);
        report.failed.push(...r.failed);
      } catch (e) {
        report.failed.push(e.message);
      }
    }
  }
  return { profile: p, report, view: profilesView() };
});
handle('profiles:update', async (id, patch) => {
  const before = profileById(id);
  const p = profiles.update(profilesFor(), id, patch);
  let report = null;
  // 버전을 바꾸면 모드도 새 버전용으로 바꿔줌
  if (patch.version && patch.version !== before.version && p.loader === 'fabric') {
    send('status', { text: `Updating mods for ${p.version}...`, progress: 0 });
    report = await modrinth.updateAll(modsDirOf(p), p.version, (l) => send('log', l));
  }
  return { profile: p, report, view: profilesView() };
});
handle('profiles:duplicate', (id, withWorlds) => {
  profiles.duplicate(profilesFor(), store.getSettings().gameRoot, id, { withWorlds });
  return profilesView();
});
handle('profiles:remove', (id, deleteFiles) => {
  profiles.remove(profilesFor(), store.getSettings().gameRoot, id, deleteFiles);
  return profilesView();
});

// ---------- 모드 (항상 어떤 프로필에 대해) ----------
handle('mods:search', async (query, profileId, opts) => {
  const p = profileById(profileId);
  const res = await modrinth.search(query, p.version, opts);
  const have = new Set(modrinth.installedIds(modsDirOf(p)));
  return { ...res, hits: res.hits.map((h) => ({ ...h, installed: have.has(h.id) })) };
});
handle('mods:packs', (profileId) => modrinth.packStatus(modsDirOf(profileById(profileId))));
handle('mods:install', (id, profileId) => {
  const p = profileById(profileId);
  return modrinth.install(id, p.version, modsDirOf(p), 'fabric', new Set(), (l) => send('log', l));
});
handle('mods:pack', (name, profileId) => {
  const p = profileById(profileId);
  return modrinth.installPack(name, p.version, modsDirOf(p), (l) => send('log', l));
});
handle('mods:list', (profileId) => modrinth.list(modsDirOf(profileById(profileId))));
handle('mods:remove', (profileId, file) => modrinth.remove(modsDirOf(profileById(profileId)), file));
handle('mods:toggle', (profileId, file) => modrinth.toggle(modsDirOf(profileById(profileId)), file));
handle('mods:updateAll', (profileId) => {
  const p = profileById(profileId);
  return modrinth.updateAll(modsDirOf(p), p.version, (l) => send('log', l));
});

// ---------- 실행 ----------
handle('game:launch', async (profileId) => {
  const s = store.getSettings();
  const p = profileById(profileId);
  const accounts = store.publicAccounts();
  writeLog(`PLAY profile="${p.name}" version=${p.version} loader=${p.loader} root=${s.gameRoot}`);

  let authorization;
  if (TEST_OFFLINE) {
    authorization = require('minecraft-launcher-core').Authenticator.getAuth(TEST_OFFLINE);
  } else {
    if (!accounts.selected) throw new Error('Please sign in with a Microsoft account first.');
    send('status', { text: 'Checking sign-in...', progress: 0 });
    try {
      authorization = await auth.getAuth(accounts.selected);
    } catch (e) {
      throw new Error('Sign-in step failed: ' + e.message);
    }
  }

  // 게임 안에서 계정을 바꾸거나 추가할 때 쓰는 통로 (안 열려도 게임은 그대로 켬)
  let link = null;
  if (p.loader === 'fabric' && mc.isSupported(p.version)) {
    try {
      link = await bridge.start(path.join(app.getPath('userData'), 'run'), {
        accounts: () => store.publicAccounts(),
        switchTo: async (uuid) => {
          if (!store.publicAccounts().list.some((a) => a.uuid === uuid)) throw new Error('This account is not in the launcher.');
          const session = await auth.getAuth(uuid);
          store.selectAccount(uuid); // 다음에 켤 때도 이 계정으로
          send('accounts:changed');
          return session;
        },
        add: async () => {
          const acc = await auth.login({ inFront: true });
          send('accounts:changed');
          return acc;
        },
        cancel: () => auth.cancelLogin(),
      }, (l) => send('log', l));
    } catch (e) {
      writeLog('BRIDGE ERROR ' + (e.stack || e));
    }
  }

  const launching = mc.launch(app, {
    root: s.gameRoot,
    version: p.version,
    fabric: p.loader === 'fabric',
    ramGB: p.ramGB || s.ramGB,
    javaPath: s.javaPath,
    auth: authorization,
    gameDir: gameDirOf(p),
    bridgeFile: link?.file,
  }, {
    status: (text, progress) => send('status', { text, progress }),
    log: (line) => send('log', line),
    closed: (code, info) => {
      link?.close();
      try { profiles.update(profilesFor(), p.id, { addPlayMs: info.playMs }); } catch { /* 게임 중에 지운 프로필 */ }
      send('game:closed', { code, ...info });
      if (!winAlive()) return app.quit(); // 게임 중에 런처 창을 닫아 둔 경우: 이제 완전히 종료
      if (!win.isVisible()) win.show();
    },
  });
  const result = await launching.catch((e) => { link?.close(); throw e; });

  profiles.update(profilesFor(), p.id, { lastPlayed: Date.now() });
  if (s.closeOnLaunch && winAlive()) win.hide();
  return result;
});
handle('game:running', () => mc.runningInfo());
handle('game:stop', () => mc.stop());
handle('test:autoplay', () => !!TEST_OFFLINE);

// ---------- 자동 업데이트 ----------
// GitHub Releases에 새 버전이 올라오면 뒤에서 받아 두고, 화면에 "Restart to update"를 띄웁니다.
// 바로 누르지 않아도 런처를 닫을 때 알아서 설치됩니다.
let updateReady = false;
function setupUpdates() {
  if (!app.isPackaged || TEST_OFFLINE) return;
  autoUpdater.autoDownload = true;
  autoUpdater.autoInstallOnAppQuit = true;
  autoUpdater.logger = { info: (m) => writeLog('UPDATE ' + m), warn: (m) => writeLog('UPDATE ' + m), error: (m) => writeLog('UPDATE ERROR ' + m), debug: () => {} };
  autoUpdater.on('update-available', (info) => send('update', { state: 'downloading', version: info.version, percent: 0 }));
  autoUpdater.on('download-progress', (p) => send('update', { state: 'downloading', percent: Math.round(p.percent) }));
  autoUpdater.on('update-downloaded', (info) => {
    updateReady = true;
    send('update', { state: 'ready', version: info.version });
  });
  autoUpdater.on('error', (e) => writeLog('UPDATE ERROR ' + (e && e.message || e)));
  const check = () => autoUpdater.checkForUpdates().catch((e) => writeLog('UPDATE CHECK FAILED ' + e.message));
  check();
  setInterval(check, 30 * 60 * 1000); // 켜 둔 동안 30분마다
}
handle('update:check', async () => {
  if (!app.isPackaged) return { state: 'latest' };
  if (updateReady) return { state: 'ready' };
  const r = await autoUpdater.checkForUpdates();
  return r && r.updateInfo && r.updateInfo.version !== app.getVersion() ? { state: 'downloading', version: r.updateInfo.version } : { state: 'latest' };
});
handle('update:install', () => {
  if (!updateReady) return false;
  if (mc.isRunning()) throw new Error('Close Minecraft first, then restart the launcher to update.');
  setImmediate(() => autoUpdater.quitAndInstall(true, true));
  return true;
});
handle('logs:open', () => {
  fs.mkdirSync(path.dirname(LOG_FILE()), { recursive: true });
  return shell.openPath(path.dirname(LOG_FILE()));
});

// 런처는 한 개만 (두 개 켜지면 같은 파일을 동시에 받아서 깨질 수 있음) — 두 번째로 켜면 기존 창을 앞으로
if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (!app.isReady()) return;
    if (!winAlive()) return createWindow(); // 게임 중에 창을 닫았다가 다시 켠 경우
    if (win.isMinimized()) win.restore();
    win.show();
    win.focus();
  });
}

app.whenReady().then(() => {
  if (!app.hasSingleInstanceLock()) return;
  writeLog(`---- Cwo Launcher ${app.getVersion()} started (${process.platform} ${process.arch}, Electron ${process.versions.electron})`);
  createWindow();
  setupUpdates();
});
process.on('uncaughtException', (e) => writeLog('UNCAUGHT ' + (e.stack || e)));
process.on('unhandledRejection', (e) => writeLog('UNHANDLED ' + (e && e.stack || e)));
app.on('window-all-closed', () => {
  if (!mc.isRunning()) app.quit();
});
