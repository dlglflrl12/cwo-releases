// 마이크로소프트 계정 로그인 (msmc 라이브러리 사용)
const { app } = require('electron');
const { Auth } = require('msmc');
const store = require('./store');

const authManager = new Auth('select_account');

// 이번 실행 동안 쓸 MCLC 인증 객체 캐시 (uuid -> { auth, at })
const sessions = new Map();

let loginOpen = false;
let loginWindow = null;
/** 로그인 창을 띄워 새 계정을 추가합니다. inFront: 게임 안에서 부른 경우 (다른 창보다 위에) */
async function login({ inFront = false } = {}) {
  if (loginOpen) throw new Error('A sign-in window is already open.');
  loginOpen = true;
  const remember = (_e, w) => { loginWindow = w; };
  app.once('browser-window-created', remember);
  let xbox;
  try {
    xbox = await authManager.launch('electron', {
      width: 520,
      height: 680,
      title: 'Sign in with Microsoft',
      alwaysOnTop: inFront, // 게임에서 부른 경우: 게임 창에 가려지지 않게
    });
  } catch (e) {
    const code = String((e && (e.name || e.message)) || e);
    if (/gui\.closed/.test(code) || /closed by user/i.test(code)) throw Object.assign(new Error('Sign-in was cancelled.'), { cancelled: true });
    throw e;
  } finally {
    app.removeListener('browser-window-created', remember);
    loginWindow = null;
    loginOpen = false;
  }
  const mc = await xbox.getMinecraft();
  const profile = mc.profile;
  if (!profile) throw new Error('This account does not own Minecraft: Java Edition.');
  store.saveAccount({ uuid: profile.id, name: profile.name, refresh: xbox.save() });
  sessions.set(profile.id, { auth: mc.mclc(), at: Date.now() });
  return { uuid: profile.id, name: profile.name };
}

/** 저장된 계정으로 실행용 인증 정보를 얻습니다 (만료 시 자동 갱신) */
async function getAuth(uuid) {
  const cached = sessions.get(uuid);
  // 게임 토큰은 약 24시간 유효하지만, 1시간 지나면 안전하게 새로 받습니다
  if (cached && Date.now() - cached.at < 60 * 60 * 1000) return cached.auth;
  const refresh = store.getRefreshToken(uuid);
  if (!refresh) throw new Error('No saved sign-in found. Please sign in again.');
  try {
    const xbox = await authManager.refresh(refresh);
    const mc = await xbox.getMinecraft();
    store.saveAccount({ uuid, name: mc.profile.name, refresh: xbox.save() });
    const auth = mc.mclc();
    sessions.set(uuid, { auth, at: Date.now() });
    return auth;
  } catch (e) {
    if (/fetch failed|ENOTFOUND|ECONN|ETIMEDOUT|EAI_AGAIN|network/i.test(e.message || e)) throw new Error('Could not reach Microsoft. Check your internet connection and try again.');
    throw new Error('Your sign-in expired. Please add the account again. (' + (e.message || e) + ')');
  }
}

function forget(uuid) {
  sessions.delete(uuid);
  store.removeAccount(uuid);
}

/** 열려 있는 로그인 창 닫기 → login() 은 '취소됨'으로 끝남 */
function cancelLogin() {
  if (loginWindow && !loginWindow.isDestroyed()) loginWindow.close();
}

module.exports = { login, cancelLogin, getAuth, forget };
