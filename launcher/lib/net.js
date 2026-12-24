// 작은 HTTP 도우미 (Electron 33의 Node에는 fetch가 내장되어 있습니다)
const fs = require('fs');
const path = require('path');
const { Readable } = require('stream');
const { pipeline } = require('stream/promises');

const UA = 'y692586/cwo-launcher/1.0.0 (github.com/y692586)';

async function getJson(url) {
  const res = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error(`${res.status} ${res.statusText} — ${url}`);
  return res.json();
}

async function postJson(url, body) {
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'User-Agent': UA, 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
  if (!res.ok) throw new Error(`${res.status} ${res.statusText} — ${url}`);
  return res.json();
}

/** 파일 다운로드. onProgress(받은바이트, 전체바이트) */
async function download(url, dest, onProgress) {
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  const res = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!res.ok) throw new Error(`Download failed ${res.status} — ${url}`);
  const total = Number(res.headers.get('content-length')) || 0;
  let got = 0;
  const body = Readable.fromWeb(res.body);
  if (onProgress) {
    body.on('data', (chunk) => {
      got += chunk.length;
      onProgress(got, total);
    });
  }
  const tmp = dest + '.part';
  await pipeline(body, fs.createWriteStream(tmp));
  fs.renameSync(tmp, dest);
  return dest;
}

/** 윈도우 내장 curl.exe(없으면 PowerShell)로 받기 — 앱 안 다운로드가 계속 깨질 때 쓰는 예비 방법 */
async function downloadSystem(url, dest) {
  const { execFile } = require('child_process');
  const run = (cmd, args) => new Promise((resolve, reject) =>
    execFile(cmd, args, { windowsHide: true, maxBuffer: 1 << 24 }, (err, _o, stderr) => (err ? reject(new Error(String(stderr || err.message).trim())) : resolve())));
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  const tmp = dest + '.part';
  fs.rmSync(tmp, { force: true });
  const errors = [];
  const curl = process.platform === 'win32'
    ? path.join(process.env.SystemRoot || 'C:\\Windows', 'System32', 'curl.exe')
    : 'curl';
  if (process.platform !== 'win32' || fs.existsSync(curl)) {
    try {
      await run(curl, ['-fsSL', '--retry', '3', '-A', UA, '-o', tmp, url]);
      fs.renameSync(tmp, dest);
      return dest;
    } catch (e) { errors.push('curl: ' + e.message); }
  }
  if (process.platform === 'win32') {
    try {
      const q = (x) => x.replace(/'/g, "''");
      await run('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command',
        `$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -UseBasicParsing -Uri '${q(url)}' -OutFile '${q(tmp)}'`]);
      fs.renameSync(tmp, dest);
      return dest;
    } catch (e) { errors.push('powershell: ' + e.message); }
  }
  throw new Error(errors.join(' | ') || 'no system downloader');
}

module.exports = { getJson, postJson, download, downloadSystem, UA };
