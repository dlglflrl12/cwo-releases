// 게임 안에서 계정을 바꾸거나 추가할 수 있게, 게임(Cwo 모드)과 런처가 이야기하는 통로.
//
// 계정 토큰은 런처만 보관하고, 게임은 "이 계정으로 바꿔 줘"라고 부탁만 합니다.
// - 내 컴퓨터 안(127.0.0.1)에서만 열리고, 게임이 켜져 있는 동안에만 있음
// - 게임을 켤 때마다 새로 만드는 비밀 키가 있어야 대답함. 키는 파일로 한 번만 건네고, 모드가 읽자마자 지움
//   (실행 명령어에 넣으면 다른 프로그램이 볼 수 있어서)
const http = require('http');
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

/**
 * handlers: { accounts() → {selected, list:[{uuid,name}]}, switchTo(uuid) → 인증 정보, add() → {uuid,name}, cancel() }
 * 반환: { file, close() }  file 경로를 게임에 -Dcwo.bridge=<경로> 로 넘김
 */
async function start(dir, handlers, log = () => {}) {
  const key = crypto.randomBytes(32).toString('hex');
  const want = Buffer.from('Bearer ' + key);

  const session = (a) => ({ name: a.name, uuid: a.uuid, token: a.access_token, xuid: a.meta?.xuid || '' });
  const routes = {
    '/accounts': async () => handlers.accounts(),
    '/switch': async ({ uuid }) => session(await handlers.switchTo(String(uuid || ''))),
    '/add': async () => session(await handlers.switchTo((await handlers.add()).uuid)),
    '/cancel': async () => { handlers.cancel(); return {}; },
  };

  const server = http.createServer((req, res) => {
    const reply = (status, body) => {
      const text = JSON.stringify(body);
      res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', 'Content-Length': Buffer.byteLength(text), 'Cache-Control': 'no-store' });
      res.end(text);
    };
    const got = Buffer.from(String(req.headers.authorization || ''));
    // 웹 페이지가 보낸 요청(Origin이 붙음)은 키가 맞아도 거절
    if (req.headers.origin || got.length !== want.length || !crypto.timingSafeEqual(got, want)) return reply(403, { error: 'Not allowed' });
    const run = req.method === 'POST' && Object.hasOwn(routes, req.url) ? routes[req.url] : null;
    if (!run) return reply(404, { error: 'Unknown request' });
    let body = '';
    req.on('data', (d) => { body += d; if (body.length > 4096) req.destroy(); });
    req.on('end', async () => {
      try {
        reply(200, await run(body ? JSON.parse(body) : {}));
      } catch (e) {
        if (!e.cancelled) log(`[Warning] Account request ${req.url} failed: ${e.message || e}`);
        reply(500, { error: e.message || String(e), cancelled: !!e.cancelled });
      }
    });
  });
  server.requestTimeout = 0; // 로그인 창에서 오래 걸려도 끊지 않음
  await new Promise((resolve, reject) => { server.once('error', reject); server.listen(0, '127.0.0.1', resolve); });

  fs.mkdirSync(dir, { recursive: true });
  for (const old of fs.readdirSync(dir)) if (/^bridge-.*\.json$/.test(old)) fs.rmSync(path.join(dir, old), { force: true }); // 지난번에 남은 것
  const file = path.join(dir, `bridge-${crypto.randomBytes(6).toString('hex')}.json`);
  fs.writeFileSync(file, JSON.stringify({ port: server.address().port, key }), { mode: 0o600 });
  return {
    file,
    close() {
      fs.rmSync(file, { force: true });
      server.close();
      server.closeAllConnections?.();
    },
  };
}

module.exports = { start };
