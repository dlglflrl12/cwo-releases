// Cwo Launcher 화면 로직
const $ = (sel) => document.querySelector(sel);
const $$ = (sel) => document.querySelectorAll(sel);

const state = {
  settings: null,
  accounts: { selected: null, list: [] },
  profiles: { selected: null, list: [], covers: [] },
  versions: [],
  modsProfile: null, // Mods 페이지에서 보고 있는 프로필
  tab: 'browse',
  category: '',
  phase: 'idle', // idle | busy | live | error
  log: '',
};

// ===================== 공통 =====================
function el(tag, attrs = {}, ...children) {
  const e = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (v === null || v === undefined || v === false) continue;
    if (k === 'class') e.className = v;
    else if (k === 'style') Object.assign(e.style, v);
    else if (k.startsWith('on')) e.addEventListener(k.slice(2), v);
    else e.setAttribute(k, v === true ? '' : v);
  }
  for (const c of children.flat()) if (c !== null && c !== undefined && c !== '') e.append(c instanceof Node ? c : document.createTextNode(String(c)));
  return e;
}

function toast(msg, isError = false) {
  const t = el('div', { class: 'toast' + (isError ? ' error' : '') }, icon(isError ? 'warn' : 'check'), el('span', {}, msg));
  const box = $('#toasts');
  box.append(t);
  while (box.children.length > 3) box.firstChild.remove();
  setTimeout(() => { t.classList.add('out'); setTimeout(() => t.remove(), 200); }, isError ? 7000 : 3500);
}

const plural = (n, w) => `${n} ${w}${n === 1 ? '' : 's'}`;
const cover = (p, small = false) => `url("covers/${p.cover}${small ? '-s' : ''}.jpg")`;
const selectedProfile = () => state.profiles.list.find((p) => p.id === state.profiles.selected) || state.profiles.list[0];
const modsProfile = () => state.profiles.list.find((p) => p.id === state.modsProfile) || selectedProfile();
const cwoOn = (version) => (state.settings.cwoVersions || []).includes(version);
/** "1.21.4 · 7 mods" — 바닐라면 "1.8.9 · Vanilla" */
const summary = (p) => `${p.version} · ${p.loader !== 'fabric' ? 'Vanilla' : p.mods ? plural(p.mods, 'mod') : 'Fabric'}`;
/** 인터넷이 끊겼을 때의 어려운 문구를 쉬운 말로 */
const netError = (e) => (/fetch failed|ENOTFOUND|ECONN|ETIMEDOUT|EAI_AGAIN|network/i.test(e.message) ? 'Check your internet connection and try again.' : e.message);

function ago(t) {
  if (!t) return 'Never played';
  const m = Math.round((Date.now() - t) / 60000);
  if (m < 1) return 'Played just now';
  if (m < 60) return `Played ${plural(m, 'minute')} ago`;
  const h = Math.round(m / 60);
  if (h < 24) return `Played ${plural(h, 'hour')} ago`;
  const d = Math.round(h / 24);
  return d === 1 ? 'Played yesterday' : `Played ${d} days ago`;
}
function duration(ms) {
  const m = Math.floor(ms / 60000);
  if (m < 1) return 'Just started';
  if (m < 60) return `${m} min`;
  const h = Math.floor(m / 60);
  return h >= 10 || m % 60 === 0 ? plural(h, 'hour') : `${h} h ${m % 60} min`;
}
const shortNum = (n) => (n >= 1e6 ? (n / 1e6).toFixed(n >= 1e7 ? 0 : 1) + 'M' : n >= 1e3 ? Math.round(n / 1e3) + 'K' : String(n));

/** 얼굴 사진. 스킨 서버가 안 되면 이름 첫 글자가 그대로 보임 */
function face(acc, cls = '') {
  const f = el('span', { class: 'face ' + cls }, acc ? acc.name[0].toUpperCase() : icon('user'));
  if (acc) f.append(el('img', { src: `https://mc-heads.net/avatar/${acc.uuid}/72`, alt: '', onerror: (e) => e.target.remove() }));
  return f;
}

function fillRange(input) {
  input.style.setProperty('--p', ((input.value - input.min) / (input.max - input.min)) * 100 + '%');
}

// ===================== 떠 있는 메뉴 =====================
let menuOwner = null;
/** items: [{ icon, thumb, title, sub, tick, danger, run }] 또는 '-' (구분선) */
function openMenu(anchor, items, { width, up, right } = {}) {
  if (menuOwner === anchor) return closeMenu();
  const menu = $('#menu');
  menu.replaceChildren(...items.map((i) => {
    if (i === '-') return el('hr');
    return el('button', { role: 'menuitem', class: i.danger ? 'danger' : null, onclick: () => { closeMenu(); i.run(); } },
      i.thumb ? el('span', { class: 'thumb', style: { backgroundImage: i.thumb } }) : i.icon ? icon(i.icon) : i.node || '',
      i.sub ? el('span', { class: 'two-line' }, el('b', {}, i.title), el('small', {}, i.sub)) : el('span', { class: 'grow' }, i.title),
      i.tick ? icon('check', 'ic tick') : '');
  }));
  menu.style.width = width ? width + 'px' : '';
  menu.hidden = false;
  menu.scrollTop = 0;
  const a = anchor.getBoundingClientRect(), m = menu.getBoundingClientRect();
  const x = right ? a.right - m.width : a.left;
  const below = a.bottom + 6 + m.height <= innerHeight - 8;
  const y = up || !below ? a.top - m.height - 6 : a.bottom + 6;
  menu.style.left = Math.max(8, Math.min(x, innerWidth - m.width - 8)) + 'px';
  menu.style.top = Math.max(44, y) + 'px';
  menuOwner = anchor;
}
function closeMenu() { $('#menu').hidden = true; menuOwner = null; }
document.addEventListener('pointerdown', (e) => {
  if (menuOwner && !e.target.closest('#menu') && !menuOwner.contains(e.target)) closeMenu();
});
addEventListener('resize', closeMenu);
document.addEventListener('scroll', (e) => { if (e.target.id !== 'menu') closeMenu(); }, true);

const profileItems = (current, pick) => [
  ...state.profiles.list.map((p) => ({ thumb: cover(p, true), title: p.name, sub: summary(p), tick: p.id === current, run: () => pick(p) })),
];

// ===================== 창 (모달) =====================
let modalReturn = null;
function openModal(cls, ...children) {
  closeMenu();
  modalReturn = document.activeElement;
  const m = $('#modal');
  m.className = 'modal ' + cls;
  m.replaceChildren(...children.filter(Boolean));
  $('#modal-back').hidden = false;
  (m.querySelector('[autofocus]') || m.querySelector('.m-foot .btn:last-child'))?.focus();
}
function closeModal() {
  if ($('#modal-back').hidden) return;
  $('#modal-back').hidden = true;
  modalReturn?.focus?.();
}
let backDown = false; // 글자를 드래그하다 밖에서 놓아도 안 닫히게: 누른 곳도 바깥일 때만
$('#modal-back').onpointerdown = (e) => (backDown = e.target.id === 'modal-back');
$('#modal-back').onclick = (e) => { if (backDown && e.target.id === 'modal-back') closeModal(); };
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape') { if (menuOwner) closeMenu(); else closeModal(); }
  if (e.key === 'Tab' && !$('#modal-back').hidden) { // 창 안에서만 돌게
    const f = [...$('#modal').querySelectorAll('button, input, select, a[href]')].filter((x) => !x.disabled && x.offsetParent);
    if (!f.length) return;
    const first = f[0], last = f[f.length - 1];
    if (e.shiftKey && document.activeElement === first) { e.preventDefault(); last.focus(); }
    else if (!e.shiftKey && document.activeElement === last) { e.preventDefault(); first.focus(); }
  }
});

/** 되돌리기 어려운 일 확인. extra: 추가 체크 문장. 반환: null(취소) 또는 { checked } */
function ask({ title, text, action, extra }) {
  return new Promise((resolve) => {
    const box = extra ? el('input', { type: 'checkbox', class: 'tickbox' }) : null;
    const done = (v) => { observer.disconnect(); closeModal(); resolve(v); };
    const observer = new MutationObserver(() => { if ($('#modal-back').hidden) { observer.disconnect(); resolve(null); } });
    openModal('slim',
      el('div', { class: 'm-body' }, el('h2', {}, title), el('p', {}, text),
        box ? el('label', { class: 'check-line' }, box, extra) : null),
      el('div', { class: 'm-foot' },
        el('button', { class: 'btn', autofocus: true, onclick: () => done(null) }, 'Cancel'),
        el('button', { class: 'btn danger', onclick: () => done({ checked: !!box?.checked }) }, action)));
    observer.observe($('#modal-back'), { attributes: true, attributeFilter: ['hidden'] });
  });
}

// ===================== 페이지 이동 =====================
$('#btn-min').onclick = () => cwo.window.minimize();
$('#btn-max').onclick = () => cwo.window.maximize();
$('#btn-close').onclick = () => cwo.window.close();

function showPage(name) {
  closeMenu();
  $$('.nav').forEach((b) => {
    b.classList.toggle('active', b.dataset.page === name);
    if (b.dataset.page === name) b.setAttribute('aria-current', 'page'); else b.removeAttribute('aria-current');
  });
  $$('.page').forEach((p) => p.classList.toggle('active', p.id === 'page-' + name));
  if (name === 'mods') renderMods();
  if (name === 'profiles' && state.settings && !state.versions.length) loadVersions(); // 처음에 못 받았으면 다시
}
$$('.nav').forEach((b) => (b.onclick = () => showPage(b.dataset.page)));

// ===================== 계정 =====================
async function loadAccounts() {
  state.accounts = await cwo.accounts.list();
  const { list, selected } = state.accounts;
  const sel = list.find((a) => a.uuid === selected);
  $('#account-chip').replaceChildren(face(sel),
    el('span', { class: 'who' }, el('b', {}, sel ? sel.name : 'Not signed in'), el('small', {}, sel ? 'Signed in' : 'Click to sign in')),
    ...(sel ? [icon('chev')] : []));

  $('#account-list').replaceChildren(
    ...list.map((a) => el('div', { class: 'acc' }, face(a, 's'), el('b', {}, a.name),
      a.uuid === selected ? el('small', {}, 'In use') : el('button', { class: 'btn small', onclick: () => useAccount(a) }, 'Use'),
      el('button', { class: 'icon-btn', 'aria-label': `Remove ${a.name}`, title: 'Remove', onclick: () => removeAccount(a) }, icon('trash')))),
    el('div', { class: 'acc-add' }, el('button', { class: 'btn' + (list.length ? '' : ' primary'), onclick: login }, icon('plus'), list.length ? 'Add another account' : 'Sign in with Microsoft')));
  renderHero();
}
async function useAccount(a) { await cwo.accounts.select(a.uuid); loadAccounts(); }
async function removeAccount(a) {
  if (!(await ask({ title: `Remove ${a.name}?`, text: 'You can sign in again at any time.', action: 'Remove' }))) return;
  await cwo.accounts.remove(a.uuid);
  loadAccounts();
}
let signingIn = false;
async function login() {
  if (signingIn) return;
  signingIn = true;
  renderHero();
  try {
    const acc = await cwo.accounts.login();
    toast(`Welcome, ${acc.name}!`);
    await loadAccounts();
  } catch (e) {
    if (!/cancelled/.test(e.message)) toast('Sign-in failed. ' + netError(e), true);
  } finally {
    signingIn = false;
    renderHero();
  }
}
$('#account-chip').onclick = () => {
  const { list, selected } = state.accounts;
  if (!list.length) return login();
  openMenu($('#account-chip'), [
    ...list.map((a) => ({ node: face(a, 's'), title: a.name, tick: a.uuid === selected, run: () => useAccount(a) })),
    '-',
    { icon: 'plus', title: 'Add account', run: login },
    { icon: 'gear', title: 'Manage accounts', run: () => showPage('settings') },
  ], { up: true, width: 220 });
};

// ===================== 버전 =====================
async function loadVersions() {
  try {
    state.versions = await cwo.versions.list(state.settings.showSnapshots);
  } catch (e) {
    state.versions = [];
    toast('Could not load the version list. Check your internet connection.', true);
  }
}
/** 버전 고르기: Cwo가 들어가는 버전을 위에 묶어서 */
function versionSelect(current) {
  const all = state.versions.some((v) => v.id === current) ? state.versions : [{ id: current, type: 'release', cwo: cwoOn(current) }, ...state.versions];
  const opt = (v) => { const o = el('option', { value: v.id }, v.id); o.selected = v.id === current; return o; };
  const withCwo = all.filter((v) => v.cwo), rest = all.filter((v) => !v.cwo);
  return el('select', {},
    withCwo.length ? el('optgroup', { label: 'With Cwo Client' }, withCwo.map(opt)) : null,
    rest.length ? el('optgroup', { label: 'Without Cwo Client' }, rest.map(opt)) : null);
}

// ===================== 프로필 =====================
async function loadProfiles(view) {
  const was = state.profiles.selected;
  state.profiles = view || (await cwo.profiles.list());
  // 프로필을 바꾸거나 새로 만들면 Mods 페이지도 그 프로필로 (엉뚱한 프로필에 설치하지 않게)
  if (state.profiles.selected !== was) state.modsProfile = state.profiles.selected;
  if (!state.profiles.list.some((p) => p.id === state.modsProfile)) state.modsProfile = state.profiles.selected;
  renderHero();
  renderMini();
  renderProfiles();
  if ($('#page-mods').classList.contains('active')) renderMods();
}
async function selectProfile(p) {
  if (p.id !== state.profiles.selected) await loadProfiles(await cwo.profiles.select(p.id));
}

function renderHero() {
  const p = selectedProfile();
  if (!p) return;
  $('#hero-img').style.backgroundImage = cover(p);
  $('#hero-name').textContent = p.name;
  $('#hero-sub').textContent = [summary(p), ago(p.lastPlayed), p.playMs >= 60000 ? `${duration(p.playMs)} in total` : ''].filter(Boolean).join('  ·  ');
  const warn = p.loader === 'fabric' && !p.cwo;
  $('#hero-warn').hidden = !warn;
  $('#hero-warn').textContent = warn ? `Cwo Client isn't made for ${p.version}, so this profile starts with your own mods only.` : '';
  $('#hero-mods').hidden = p.loader !== 'fabric';

  const signedIn = !!state.accounts.selected;
  $('#play-btn').replaceChildren(icon(signedIn ? 'play' : 'user'), signedIn ? 'Play' : signingIn ? 'Finish in the sign-in window…' : 'Sign in with Microsoft');
  $('#play-btn').disabled = signingIn;
  $('#switch-btn').replaceChildren(icon('chev'));
}
$('#switch-btn').onclick = () => openMenu($('#switch-btn'), [
  ...profileItems(state.profiles.selected, selectProfile), '-',
  { icon: 'plus', title: 'New profile', run: () => openProfileModal() },
], { up: true, width: 270 });
$('#hero-mods').onclick = () => { state.modsProfile = state.profiles.selected; showPage('mods'); };
$('#hero-edit').onclick = () => openProfileModal(selectedProfile());
$('#see-profiles').onclick = () => showPage('profiles');

function renderMini() {
  const slots = innerWidth >= 1500 ? 4 : 3;
  const { list, selected } = state.profiles;
  // 최근에 한 순서. 지금 고른 프로필은 항상 보이게
  let show = [...list].sort((a, b) => (b.lastPlayed || 0) - (a.lastPlayed || 0));
  if (show.length > slots) {
    const cut = show.slice(0, slots);
    if (!cut.some((p) => p.id === selected)) cut[slots - 1] = list.find((p) => p.id === selected);
    show = cut;
  }
  $('#mini-grid').replaceChildren(...show.map((p) => el('button', {
    class: 'mini' + (p.id === selected ? ' sel' : ''), style: { backgroundImage: cover(p, true) }, 'aria-pressed': String(p.id === selected),
    onclick: () => selectProfile(p), ondblclick: () => playProfile(p),
  }, p.id === selected ? el('span', { class: 'sel-mark' }, icon('check')) : '', el('b', {}, p.name), el('small', {}, summary(p)))));
  if (show.length < slots) $('#mini-grid').append(el('button', { class: 'mini add', onclick: () => openProfileModal() }, icon('plus'), 'New profile'));
}
addEventListener('resize', renderMini);

function renderProfiles() {
  $('#profile-grid').replaceChildren(...state.profiles.list.map((p) => {
    const sel = p.id === state.profiles.selected;
    const more = el('button', { class: 'icon-btn', 'aria-label': `More for ${p.name}`, 'aria-haspopup': 'menu' }, icon('dots'));
    more.onclick = () => openMenu(more, [
      { icon: 'pencil', title: 'Edit', run: () => openProfileModal(p) },
      { icon: 'copy', title: 'Duplicate', run: () => duplicateProfile(p) },
      { icon: 'folder', title: 'Open folder', run: () => cwo.settings.openFolder('profile', p.id) },
      '-',
      { icon: 'trash', title: 'Delete', danger: true, run: () => deleteProfile(p) },
    ], { right: true });
    return el('article', { class: 'pcard' + (sel ? ' sel' : '') },
      el('button', { class: 'pcover', style: { backgroundImage: cover(p, true) }, 'aria-label': `Select ${p.name}`, 'aria-pressed': String(sel), onclick: () => selectProfile(p) },
        sel ? el('span', { class: 'sel-mark' }, icon('check')) : ''),
      el('div', { class: 'pbody' },
        el('div', { class: 'ptitle' }, el('b', { title: p.name }, p.name), more),
        el('p', { class: 'pmeta' }, summary(p) + (p.cwo ? ' · Cwo Client' : '')),
        el('p', { class: 'pmeta2' }, ago(p.lastPlayed)),
        el('div', { class: 'pactions' },
          el('button', { class: 'btn' + (sel ? ' primary' : ''), onclick: () => playProfile(p) }, icon('play'), 'Play'),
          p.loader === 'fabric'
            ? el('button', { class: 'btn', onclick: () => { state.modsProfile = p.id; showPage('mods'); } }, 'Mods')
            : el('button', { class: 'btn', onclick: () => openProfileModal(p) }, 'Edit'))));
  }), el('button', { class: 'pcard new', onclick: () => openProfileModal() }, icon('plus'), el('b', {}, 'New profile'), el('small', {}, 'Another version or another set of mods')));
}
$('#new-profile').onclick = () => openProfileModal();

async function playProfile(p) {
  if (state.phase === 'busy' || state.phase === 'live') return toast('Minecraft is already running.', true);
  await selectProfile(p);
  showPage('home');
  play();
}
async function duplicateProfile(p) {
  try {
    await loadProfiles(await cwo.profiles.duplicate(p.id, false));
    toast(`Copied ${p.name} with its mods and settings. Worlds stay in the original.`);
  } catch (e) { toast(e.message, true); }
}
async function deleteProfile(p) {
  if (state.profiles.list.length <= 1) return toast('You need at least one profile.', true);
  const r = await ask({ title: `Delete ${p.name}?`, text: 'The profile disappears from the launcher. Its files stay on your computer unless you tick the box.', action: 'Delete', extra: 'Also delete its worlds, mods and settings' });
  if (!r) return;
  try {
    await loadProfiles(await cwo.profiles.remove(p.id, r.checked));
    toast(`Deleted ${p.name}`);
  } catch (e) { toast(e.message, true); }
}

const PACKS = [
  ['performance', 'bolt', 'More FPS', 'Sodium, Lithium and 3 more'],
  ['handy', 'tools', 'Handy extras', 'Mod Menu, AppleSkin, 2 more'],
  ['looks', 'sparkle', 'Better looks', '3D skins, smoother animations'],
  ['shaders', 'sun', 'Shaders', 'Iris, for shader packs'],
  ['minimap', 'map', 'Minimap', "Xaero's Minimap"],
  ['voice', 'mic', 'Voice chat', 'Works if the server has it too'],
];

/** 새 프로필 / 프로필 편집 */
function openProfileModal(p) {
  const editing = !!p;
  const used = state.profiles.list.map((x) => x.cover);
  const cur = p || {
    name: '', version: selectedProfile()?.version || state.settings.cwoVersion, loader: 'fabric', ramGB: null,
    cover: state.profiles.covers.find((c) => !used.includes(c)) || state.profiles.covers[used.length % state.profiles.covers.length],
  };
  let chosen = cur.cover, loader = cur.loader;

  const head = el('div', { class: 'm-cover', style: { backgroundImage: cover({ cover: chosen }) } }, el('h2', {}, editing ? 'Edit profile' : 'New profile'));
  const covers = el('div', { class: 'covers' }, state.profiles.covers.map((c) => el('button', {
    class: c === chosen ? 'on' : null, 'aria-label': `Cover: ${c}`, style: { backgroundImage: cover({ cover: c }, true) },
    onclick: (e) => {
      chosen = c;
      covers.querySelectorAll('button').forEach((b) => b.classList.toggle('on', b === e.currentTarget));
      head.style.backgroundImage = cover({ cover: c });
    },
  })));
  const name = el('input', { type: 'text', value: cur.name, placeholder: 'PvP, Survival, Friends…', maxlength: 32, autofocus: true, spellcheck: 'false' });
  const version = versionSelect(cur.version);
  const note = el('small');
  const fabricOnly = [];
  const refresh = () => {
    const ok = cwoOn(version.value);
    note.className = loader !== 'fabric' ? '' : ok ? 'ok' : 'warn';
    note.textContent = loader !== 'fabric' ? 'Plain Minecraft, no mods.' : ok ? 'Cwo Client is included.' : 'Cwo Client is not made for this version. Other mods still work.';
    fabricOnly.forEach((x) => (x.hidden = loader !== 'fabric'));
  };
  const seg = el('div', { class: 'seg' }, [['fabric', 'Fabric (mods)'], ['vanilla', 'Vanilla']].map(([v, label]) => el('button', {
    class: v === loader ? 'on' : null,
    onclick: (e) => { loader = v; seg.querySelectorAll('button').forEach((b) => b.classList.toggle('on', b === e.currentTarget)); refresh(); },
  }, label)));
  version.onchange = refresh;

  const body = [
    el('label', { class: 'field' }, el('span', {}, 'Name'), name),
    el('div', { class: 'field' }, el('span', {}, 'Cover'), covers),
    el('div', { class: 'two' },
      el('label', { class: 'field' }, el('span', {}, 'Minecraft version'), version, note),
      el('div', { class: 'field' }, el('span', {}, 'Type'), seg)),
  ];

  let packBox, copy;
  if (!editing) {
    packBox = el('div', { class: 'opts' }, PACKS.map(([id, , label, sub]) => {
      const cb = el('input', { type: 'checkbox', class: 'tickbox', value: id });
      cb.checked = id === 'performance';
      return el('label', { class: 'opt' }, cb, el('span', { class: 'two-line' }, el('b', {}, label), el('small', {}, sub)));
    }));
    const start = el('div', { class: 'field' }, el('span', {}, 'Start with'), packBox);
    fabricOnly.push(start);
    body.push(start);
    const sources = state.profiles.list.filter((x) => x.loader === 'fabric' && x.mods > 0);
    if (sources.length) {
      copy = el('select', {}, el('option', { value: '' }, "Don't copy"), sources.map((x) => el('option', { value: x.id }, `${x.name} (${plural(x.mods, 'mod')})`)));
      const box = el('label', { class: 'field' }, el('span', {}, 'Copy mods from'), copy, el('small', {}, 'They are switched to the new version for you.'));
      fabricOnly.push(box);
      body.push(box);
    }
  }

  const ramOn = el('input', { type: 'checkbox', class: 'tickbox' });
  ramOn.checked = !!cur.ramGB;
  const ram = el('input', { type: 'range', min: 2, max: ramMax(), step: 1, value: cur.ramGB || state.settings.ramGB, 'aria-label': 'Memory for this profile' });
  const ramVal = el('b');
  const ramRefresh = () => { ram.disabled = !ramOn.checked; if (!ramOn.checked) ram.value = state.settings.ramGB; ramVal.textContent = ram.value + ' GB'; fillRange(ram); };
  ram.oninput = ramRefresh;
  ramOn.onchange = ramRefresh;
  ramRefresh();
  body.push(el('div', { class: 'field' }, el('span', {}, 'Memory'),
    el('label', { class: 'check-line' }, ramOn, 'Use a different amount for this profile'), el('div', { class: 'ram-line' }, ram, ramVal)));

  const save = el('button', { class: 'btn primary' }, editing ? 'Save' : 'Create');
  save.onclick = async () => {
    if (!name.value.trim()) { name.focus(); return toast('Give the profile a name first.', true); }
    save.disabled = true;
    save.textContent = editing ? 'Saving…' : 'Creating…';
    const data = { name: name.value, version: version.value, loader, cover: chosen, ramGB: ramOn.checked ? Number(ram.value) : null };
    try {
      if (editing) {
        const r = await cwo.profiles.update(p.id, data);
        await loadProfiles(r.view);
        closeModal();
        const off = r.report?.disabled || [];
        if (off.length) toast(`Saved. Not out for ${data.version} yet, so turned off: ${off.join(', ')}`, true);
        else toast(r.report ? `Saved. ${plural(r.report.updated.length, 'mod')} switched to ${data.version}` : 'Saved');
      } else {
        const packs = loader === 'fabric' ? [...packBox.querySelectorAll(':checked')].map((x) => x.value) : [];
        const r = await cwo.profiles.create({ ...data, packs, copyFrom: loader === 'fabric' ? copy?.value || null : null });
        await loadProfiles(r.view);
        closeModal();
        const { failed } = r.report;
        if (failed.length) toast(`${r.profile.name} is ready. Not out for ${data.version} yet: ${failed.join(', ')}`, true);
        else toast(`${r.profile.name} is ready`);
        showPage('home');
      }
    } catch (e) {
      save.disabled = false;
      save.textContent = editing ? 'Save' : 'Create';
      toast(e.message, true);
    }
  };
  name.onkeydown = (e) => e.key === 'Enter' && save.click();
  refresh();
  openModal('', head, el('div', { class: 'm-body' }, body), el('div', { class: 'm-foot' }, el('button', { class: 'btn', onclick: closeModal }, 'Cancel'), save));
}

// ===================== 실행 =====================
let liveTimer, liveSince = 0;
function setPhase(phase) {
  state.phase = phase;
  $('#launch-idle').hidden = phase !== 'idle';
  $('#launch-busy').hidden = phase !== 'busy';
  $('#launch-live').hidden = phase !== 'live';
  $('#launch-error').hidden = phase !== 'error';
  clearInterval(liveTimer);
  if (phase === 'live') {
    const tick = () => ($('#live-time').textContent = `${selectedProfile()?.name || ''} · ${duration(Date.now() - liveSince)}`);
    tick();
    liveTimer = setInterval(tick, 15000);
  }
}
function setBusy(text, progress) {
  $('#busy-text').textContent = text.replace(/\.\.\.$/, '…');
  const known = progress > 0 && progress < 1;
  $('#busy-pct').textContent = known ? Math.floor(progress * 100) + '%' : '';
  $('#busy-bar').parentElement.classList.toggle('wait', !known);
  $('#busy-bar').style.width = known ? progress * 100 + '%' : '';
}

async function play() {
  if (state.phase === 'busy' || state.phase === 'live') return;
  if (!state.accounts.selected) return login();
  state.log = '';
  setBusy('Getting ready…', 0);
  setPhase('busy');
  try {
    await cwo.game.launch(state.profiles.selected);
    liveSince = Date.now();
    if (state.phase === 'busy') setPhase('live');
    loadProfiles();
  } catch (e) {
    showError('Could not start the game', e.message);
  }
}
$('#play-btn').onclick = play;
$('#error-retry').onclick = play;
$('#error-dismiss').onclick = () => setPhase('idle');
$('#stop-btn').onclick = async () => {
  if (await ask({ title: 'Force stop Minecraft?', text: "Anything that hasn't been saved in your world is lost. Quit from the game menu if it still responds.", action: 'Force stop' })) cwo.game.stop();
};

/** 실패 이유를 사라지지 않게 보여주고, 복사할 수 있게 */
function showError(title, msg) {
  $('#error-title').textContent = title;
  $('#error-text').textContent = msg;
  setPhase('error');
}
$('#error-copy').onclick = async () => {
  const text = `Cwo Launcher ${state.settings.appVersion}\n${$('#error-title').textContent}\n${$('#error-text').textContent}\n\n--- log ---\n${state.log.slice(-6000)}`;
  try { await navigator.clipboard.writeText(text); toast('Copied'); } catch { toast('Could not copy', true); }
};

function appendLog(line) {
  state.log += line + '\n';
  if (state.log.length > 200000) state.log = state.log.slice(-150000);
  const v = $('#modal .log-view');
  if (!v) return;
  const atEnd = v.scrollTop + v.clientHeight >= v.scrollHeight - 30;
  v.textContent = state.log;
  if (atEnd) v.scrollTop = v.scrollHeight;
}
function openLog() {
  const v = el('div', { class: 'log-view', tabindex: 0 }, state.log || 'Nothing yet.');
  openModal('wide', el('div', { class: 'm-body' }, el('h2', {}, 'Launch log'), v),
    el('div', { class: 'm-foot' },
      el('button', { class: 'btn', onclick: () => cwo.game.openLogs() }, icon('folder'), 'Open logs folder'),
      el('button', { class: 'btn', onclick: async () => { await navigator.clipboard.writeText(state.log); toast('Copied'); } }, icon('copy'), 'Copy'),
      el('button', { class: 'btn primary', onclick: closeModal }, 'Close')));
  v.scrollTop = v.scrollHeight;
}
$$('[data-log]').forEach((b) => (b.onclick = openLog));

cwo.on('status', ({ text, progress }) => { if (state.phase === 'busy') setBusy(text, progress); });
cwo.on('log', appendLog);
cwo.on('accounts:changed', loadAccounts); // 게임 안에서 계정을 바꾸거나 추가함
cwo.on('game:closed', ({ code, stopped }) => {
  loadProfiles();
  if (code === 0 || stopped) return setPhase('idle');
  const why = state.log.split('\n').reverse().find((l) => /Exception|Error:|requires|incompatible/i.test(l));
  showError('Minecraft closed unexpectedly', (why ? why.trim().slice(0, 400) + '\n' : '') + `Exit code ${code}. The log has the details.`);
});

// ===================== 자동 업데이트 =====================
let updateVersion = '';
function showUpdate(u) {
  if (u.version) updateVersion = u.version;
  $('#update-card').hidden = false;
  const ready = u.state === 'ready';
  $('#update-title').textContent = ready ? `Version ${updateVersion} is ready` : `Downloading ${updateVersion}`;
  $('#update-barbox').hidden = ready;
  $('#update-bar').style.width = (u.percent || 0) + '%';
  $('#update-btn').hidden = !ready;
}
cwo.on('update', showUpdate);
$('#update-btn').onclick = async () => { try { await cwo.update.install(); } catch (e) { toast(e.message, true); } };
$('#check-update').onclick = async () => {
  const b = $('#check-update');
  b.disabled = true;
  try {
    const r = await cwo.update.check();
    if (r.state === 'latest') toast('You have the newest version');
    else showUpdate(r);
  } catch (e) { toast('Could not check for updates. ' + netError(e), true); }
  b.disabled = false;
};

// ===================== 모드 =====================
const CATEGORIES = [['', 'Popular'], ['optimization', 'Performance'], ['utility', 'Utility'], ['decoration', 'Building'], ['adventure', 'Adventure'], ['worldgen', 'World'], ['mobs', 'Mobs'], ['social', 'Social']];

function modIcon(src, title) {
  const i = el('span', { class: 'mod-icon' }, (title.trim()[0] || '?').toUpperCase());
  if (src) i.append(el('img', { src, alt: '', loading: 'lazy', onerror: (e) => e.target.remove() }));
  return i;
}
const doneMark = (text) => el('span', { class: 'done' }, icon('check'), text);
const message = (title, text, button) => el('div', { class: 'msg' }, el('b', {}, title), text || '', button ? el('div', {}, button) : '');

let modsShown = ''; // 어떤 프로필·버전의 목록이 떠 있는지 (바뀌면 다시 찾기)
function renderMods() {
  const p = modsProfile();
  if (!p) return;
  $('#mods-picker').replaceChildren(el('span', { class: 'thumb', style: { backgroundImage: cover(p, true) } }),
    el('span', { class: 'two-line' }, el('b', {}, p.name), el('small', {}, `${p.version} · ${p.loader === 'fabric' ? 'Fabric' : 'Vanilla'}`)), icon('chev'));
  const vanilla = p.loader !== 'fabric';
  $('#vanilla-notice').hidden = !vanilla;
  $('#mods-tabs').hidden = vanilla;
  $('#mods-browse').hidden = vanilla || state.tab !== 'browse';
  $('#mods-installed').hidden = vanilla || state.tab !== 'installed';
  if (vanilla) return;
  $$('#mods-tabs button').forEach((b) => { b.classList.toggle('on', b.dataset.tab === state.tab); b.setAttribute('aria-selected', String(b.dataset.tab === state.tab)); });
  $('#mod-search').placeholder = `Search mods for ${p.version}`;
  loadInstalled();
  loadPacks();
  const key = p.id + p.version;
  if (modsShown !== key) { modsShown = key; runSearch(); }
}
$('#mods-picker').onclick = () => openMenu($('#mods-picker'), profileItems(modsProfile().id, (p) => { state.modsProfile = p.id; renderMods(); }), { width: 270 });
$$('#mods-tabs button').forEach((b) => (b.onclick = () => { state.tab = b.dataset.tab; renderMods(); }));
$('#mod-cats').replaceChildren(...CATEGORIES.map(([id, label]) => el('button', { class: id === '' ? 'on' : null, 'data-cat': id, onclick: () => { state.category = id; runSearch(); } }, label)));

$('#to-fabric').onclick = async () => {
  try {
    const r = await cwo.profiles.update(modsProfile().id, { loader: 'fabric' });
    await loadProfiles(r.view);
    toast(`${r.profile.name} can use mods now`);
  } catch (e) { toast(e.message, true); }
};

async function loadPacks() {
  const p = modsProfile();
  let status = {};
  try { status = await cwo.mods.packs(p.id); } catch { /* 표시만 못 함 */ }
  if (modsProfile().id !== p.id) return;
  $('#packs').replaceChildren(...PACKS.map(([id, ic, title, sub]) => {
    const s = status[id] || { have: 0, total: 1 };
    const full = s.have >= s.total;
    const btn = full ? doneMark('Added') : el('button', { class: 'btn small', onclick: () => addPack(id, title, btn) }, s.have ? 'Add rest' : 'Add');
    return el('div', { class: 'pack' }, icon(ic), el('span', { class: 'two-line' }, el('b', {}, title), el('small', {}, sub)), btn);
  }));
}
async function addPack(id, title, btn) {
  const p = modsProfile();
  btn.disabled = true;
  btn.textContent = 'Adding…';
  try {
    const { done, failed } = await cwo.mods.pack(id, p.id);
    if (failed.length) toast(`${done.length ? `${title} added, but not` : 'Not'} out for ${p.version} yet: ${failed.join(', ')}`, true);
    else toast(`${title} added to ${p.name}`);
  } catch (e) { toast(e.message, true); }
  loadProfiles();
}

// ---------- 찾기 ----------
let searchSeq = 0;
async function runSearch(offset = 0) {
  const seq = ++searchSeq;
  const p = modsProfile();
  const q = $('#mod-search').value.trim();
  $$('#mod-cats button').forEach((b) => b.classList.toggle('on', b.dataset.cat === state.category));
  const cat = CATEGORIES.find((c) => c[0] === state.category)[1];
  const plain = !q && !state.category;
  $('#packs-block').querySelectorAll('.sec:first-child, .packs').forEach((x) => (x.hidden = !plain));
  $('#results-title').textContent = q ? `Results for “${q}”` : state.category ? cat : `Popular for ${p.version}`;
  const box = $('#mod-results');
  if (!offset) {
    box.replaceChildren(...Array.from({ length: 6 }, () => el('div', { class: 'sk' })));
    $('#browse-scroll').scrollTop = 0;
  } else box.querySelector('.more-row')?.remove();
  try {
    const res = await cwo.mods.search(q, p.id, { category: state.category, offset });
    if (seq !== searchSeq) return; // 그 사이 다른 것을 찾음
    if (!offset) box.replaceChildren();
    if (!res.hits.length && !offset) {
      box.append(message(q ? `Nothing found for “${q}”` : 'Nothing here yet', `No matching Fabric mods for ${p.version}.`));
      return;
    }
    box.append(...res.hits.map((h) => searchRow(h, p)));
    if (res.next) box.append(el('div', { class: 'more-row' }, el('button', { class: 'btn', onclick: () => runSearch(res.next) }, 'Show more')));
  } catch (e) {
    if (seq !== searchSeq) return;
    if (!offset) box.replaceChildren();
    box.append(message('Could not reach Modrinth', netError(e), el('button', { class: 'btn', onclick: () => runSearch(offset) }, 'Try again')));
  }
}
function searchRow(h, p) {
  const slot = el('span');
  const button = () => el('button', { class: 'btn small', 'aria-label': `Install ${h.title}`, onclick: async (e) => {
    const b = e.currentTarget;
    b.disabled = true;
    b.textContent = 'Installing…';
    try {
      const done = await cwo.mods.install(h.id, p.id);
      const others = done.filter((t) => t !== h.title);
      toast(`${h.title} installed` + (others.length ? ` with ${others.join(', ')}` : ''));
      h.installed = true;
      slot.replaceChildren(doneMark('Installed'));
      loadProfiles();
    } catch (err) {
      toast(netError(err), true);
      slot.replaceChildren(button());
    }
  } }, 'Install');
  slot.append(h.installed ? doneMark('Installed') : button());
  return el('div', { class: 'mod' }, modIcon(h.icon, h.title),
    el('div', { class: 'mod-info' },
      el('div', { class: 't' }, el('a', { href: `https://modrinth.com/mod/${h.slug || h.id}`, target: '_blank', title: 'Open on Modrinth' }, h.title), el('small', {}, `by ${h.author}`)),
      el('p', { title: h.description }, h.description)),
    el('span', { class: 'num', title: `${h.downloads.toLocaleString()} downloads` }, icon('dl'), shortNum(h.downloads)), slot);
}
let typing;
$('#mod-search').oninput = () => { clearTimeout(typing); typing = setTimeout(runSearch, 300); };
$('#mod-search').onkeydown = (e) => { if (e.key === 'Enter') { clearTimeout(typing); runSearch(); } };

// ---------- 설치된 모드 ----------
let installed = [];
async function loadInstalled() {
  const p = modsProfile();
  try {
    const list = await cwo.mods.list(p.id);
    if (modsProfile().id !== p.id) return;
    installed = list;
    $('#installed-count').textContent = list.length || '';
    drawInstalled();
  } catch (e) {
    $('#mod-installed').replaceChildren(message('Could not read the mods folder', e.message));
  }
}
function drawInstalled() {
  const p = modsProfile();
  const q = $('#inst-search').value.trim().toLowerCase();
  const show = installed.filter((m) => !q || m.title.toLowerCase().includes(q));
  const box = $('#mod-installed');
  if (!installed.length) {
    return box.replaceChildren(message('No mods yet', p.cwo ? 'Cwo Client and Fabric API are added when you press Play.' : 'Fabric API is added when you press Play.',
      el('button', { class: 'btn primary', onclick: () => { state.tab = 'browse'; renderMods(); } }, 'Browse mods')));
  }
  if (!show.length) return box.replaceChildren(message(`Nothing called “${q}”`, ''));
  box.replaceChildren(...show.map((m) => {
    const sw = el('input', { type: 'checkbox', class: 'switch', 'aria-label': `${m.title} on` });
    sw.checked = m.enabled;
    sw.onchange = async () => {
      sw.disabled = true;
      try { await cwo.mods.toggle(p.id, m.file); } catch (e) { toast(e.message, true); }
      loadProfiles();
    };
    return el('div', { class: 'mod' + (m.enabled ? '' : ' off') }, modIcon(m.cwo ? 'icon.png' : m.icon, m.title),
      el('div', { class: 'mod-info' }, el('div', { class: 't' }, el('b', {}, m.title)), el('p', {}, m.version || m.file.replace(/\.disabled$/, ''))),
      m.required ? el('span', { class: 'req' }, m.cwo ? 'Included with the launcher' : 'Needed by other mods')
        : el('button', { class: 'icon-btn', 'aria-label': `Delete ${m.title}`, title: 'Delete', onclick: () => deleteMod(m, p) }, icon('trash')),
      sw);
  }));
}
$('#inst-search').oninput = drawInstalled;
async function deleteMod(m, p) {
  if (!(await ask({ title: `Delete ${m.title}?`, text: `It is removed from ${p.name}. You can install it again at any time.`, action: 'Delete' }))) return;
  try { await cwo.mods.remove(p.id, m.file); modsShown = ''; } catch (e) { toast(e.message, true); }
  loadProfiles();
}
$('#open-mods').onclick = () => cwo.settings.openFolder('mods', modsProfile().id);
$('#update-all').onclick = async () => {
  const b = $('#update-all'), p = modsProfile();
  b.disabled = true;
  b.lastChild.textContent = 'Updating…';
  try {
    const { updated, disabled } = await cwo.mods.updateAll(p.id);
    if (disabled.length) toast(`Not out for ${p.version} yet, so turned off: ${disabled.join(', ')}`, true);
    else toast(updated.length ? `Updated ${updated.join(', ')}` : 'Everything is up to date');
    loadProfiles();
  } catch (e) { toast(e.message, true); }
  b.disabled = false;
  b.lastChild.textContent = 'Update all';
};

// ===================== 설정 =====================
const ramMax = () => Math.max(4, Math.min(32, state.settings.systemRamGB || 16));
function ramText() {
  const v = Number($('#ram').value), sys = state.settings.systemRamGB || 16;
  $('#ram-value').textContent = v + ' GB';
  const high = v > sys * 0.75;
  $('#ram-note').textContent = high ? `That leaves little for Windows (your PC has ${sys} GB) and can make the game slower.` : `Your PC has ${sys} GB. 4 to 6 GB is plenty for most mods.`;
  $('#ram-note').className = high ? 'warn' : '';
  fillRange($('#ram'));
}
function bindSettings() {
  const s = state.settings;
  $('#ram').max = ramMax();
  $('#ram').value = s.ramGB;
  ramText();
  $('#java-path').value = s.javaPath || '';
  $('#snapshots').checked = s.showSnapshots;
  $('#close-on-launch').checked = s.closeOnLaunch;
  $('#root-path').textContent = s.gameRoot;
  $('#about-version').textContent = `Cwo Launcher ${s.appVersion}`;
}
async function saveSetting(patch) {
  try { state.settings = { ...state.settings, ...(await cwo.settings.set(patch)) }; } catch (e) { toast('Could not save: ' + e.message, true); }
}
$('#ram').oninput = ramText;
$('#ram').onchange = () => saveSetting({ ramGB: Number($('#ram').value) });
$('#java-path').onchange = () => saveSetting({ javaPath: $('#java-path').value.trim() });
$('#close-on-launch').onchange = () => saveSetting({ closeOnLaunch: $('#close-on-launch').checked });
$('#snapshots').onchange = async () => { await saveSetting({ showSnapshots: $('#snapshots').checked }); loadVersions(); };
$('#open-root').onclick = () => cwo.settings.openFolder('root');
$('#open-logs').onclick = () => cwo.game.openLogs();

// ===================== 새 소식 =====================
const seen = { get: () => { try { return localStorage.getItem('news'); } catch { return null; } }, set: (v) => { try { localStorage.setItem('news', v); } catch { /* 저장 못 해도 괜찮음 */ } } };
function openNews() {
  seen.set(WHATS_NEW.id);
  $('#news-chip').classList.remove('unread');
  openModal('', el('div', { class: 'm-cover', style: { backgroundImage: 'url("covers/lagoon.jpg")' } }, el('h2', {}, WHATS_NEW.title)),
    el('div', { class: 'm-body' }, el('div', { class: 'news' }, WHATS_NEW.items.map(([t, d]) => el('div', {}, el('b', {}, t), el('p', {}, d))))),
    el('div', { class: 'm-foot' }, el('button', { class: 'btn primary', onclick: closeModal }, 'Got it')));
}
$('#news-chip').onclick = openNews;
if (seen.get() !== WHATS_NEW.id) $('#news-chip').classList.add('unread');

// ===================== 시작 =====================
(async () => {
  state.settings = await cwo.settings.get();
  bindSettings();
  setPhase('idle');
  await Promise.all([loadProfiles(), loadAccounts(), loadVersions()]);
  const run = await cwo.game.running();
  if (run) { // 게임 중에 창을 닫았다가 다시 연 경우
    liveSince = run.since || Date.now();
    if (run.since) setPhase('live'); else { setBusy('Starting Minecraft…', 0); setPhase('busy'); }
  }
  // 자동 검사 모드에서는 스스로 Play를 누름
  if (await cwo.game.autoplay()) {
    state.accounts.selected = state.accounts.selected || 'test';
    setTimeout(play, 1500);
  }
})();
