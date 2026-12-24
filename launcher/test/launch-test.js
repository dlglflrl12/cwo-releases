// GitHub의 Windows 테스트 컴퓨터에서 런처와 똑같은 과정으로 게임을 켜 보는 검사
// (마이크로소프트 로그인 대신 오프라인 계정)
const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');
const mc = require('../lib/minecraft');
const { Authenticator } = require('minecraft-launcher-core');

const OUT = process.env.OUT_DIR;
const ROOT = path.join(process.env.RUNNER_TEMP || '/tmp', 'cwo-root');
const GAME = path.join(ROOT, 'profiles', 'test-profile');
const MESA = process.env.MESA_DIR;
const log = (s) => { const line = `[${new Date().toISOString().slice(11, 19)}] ${s}`; console.log(line); fs.appendFileSync(path.join(OUT, 'launcher-log.txt'), line + '\n'); };
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function shot(name) {
  try {
    execSync(`powershell -NoProfile -Command "Add-Type -AssemblyName System.Windows.Forms,System.Drawing; $b=[System.Windows.Forms.Screen]::PrimaryScreen.Bounds; $bmp=New-Object System.Drawing.Bitmap $b.Width,$b.Height; $g=[System.Drawing.Graphics]::FromImage($bmp); $g.CopyFromScreen($b.Location,[System.Drawing.Point]::Empty,$b.Size); $bmp.Save('${path.join(OUT, name)}')"`);
    log('screenshot ' + name);
  } catch (e) { log('screenshot failed: ' + e.message); }
}

(async () => {
  fs.mkdirSync(OUT, { recursive: true });
  const app = { isPackaged: false };
  try {
    log('STEP java');
    const java = await mc.ensureJava(ROOT, 21, (t, p) => log(`status: ${t} ${p != null ? Math.round(p * 100) + '%' : ''}`));
    log('java = ' + java);
    if (MESA) { // 그래픽카드 없는 테스트 컴퓨터용 소프트웨어 OpenGL
      for (const f of fs.readdirSync(MESA)) if (f.endsWith('.dll')) fs.copyFileSync(path.join(MESA, f), path.join(path.dirname(java), f));
      log('mesa copied');
    }
    log('STEP launch');
    let lastStatus = '';
    await mc.launch(app, {
      root: ROOT, version: '1.21.4', fabric: true, ramGB: 3, javaPath: java,
      auth: Authenticator.getAuth('CwoTester'), gameDir: GAME,
    }, {
      status: (t) => { if (t !== lastStatus && !/^Downloading game files/.test(t)) log('status: ' + t); lastStatus = t; },
      log: (l) => fs.appendFileSync(path.join(OUT, 'game-stdout.txt'), l + '\n'),
      closed: (code) => log('GAME CLOSED code=' + code),
    });
    log('launch() returned');
  } catch (e) {
    log('LAUNCH ERROR: ' + (e.stack || e));
  }
  for (const t of [45, 90, 140]) {
    await sleep((t - (t === 45 ? 0 : t === 90 ? 45 : 90)) * 1000);
    shot(`screen-${t}s.png`);
  }
  // 결과 모으기
  const copy = (src, dst) => { try { fs.cpSync(src, path.join(OUT, dst), { recursive: true }); } catch {} };
  copy(path.join(GAME, 'logs', 'latest.log'), 'latest.log');
  copy(path.join(GAME, 'crash-reports'), 'crash-reports');
  try { fs.writeFileSync(path.join(OUT, 'mods.txt'), fs.readdirSync(path.join(GAME, 'mods')).join('\n')); } catch {}
  try { execSync('taskkill /IM javaw.exe /F'); } catch {}
  try { execSync('taskkill /IM java.exe /F'); } catch {}
  log('DONE');
  process.exit(0);
})();
