// 화면(renderer)에 안전하게 노출할 함수들
const { contextBridge, ipcRenderer } = require('electron');

const invoke = async (channel, ...args) => {
  const res = await ipcRenderer.invoke(channel, ...args);
  if (!res.ok) throw new Error(res.error);
  return res.data;
};

contextBridge.exposeInMainWorld('cwo', {
  window: {
    minimize: () => ipcRenderer.send('window:minimize'),
    maximize: () => ipcRenderer.send('window:maximize'),
    close: () => ipcRenderer.send('window:close'),
  },
  settings: {
    get: () => invoke('settings:get'),
    set: (patch) => invoke('settings:set', patch),
    openFolder: (which, profileId) => invoke('folder:open', which, profileId),
  },
  accounts: {
    list: () => invoke('accounts:list'),
    login: () => invoke('accounts:login'),
    select: (uuid) => invoke('accounts:select', uuid),
    remove: (uuid) => invoke('accounts:remove', uuid),
  },
  versions: {
    list: (snapshots) => invoke('versions:list', snapshots),
  },
  profiles: {
    list: () => invoke('profiles:list'),
    select: (id) => invoke('profiles:select', id),
    create: (opts) => invoke('profiles:create', opts),
    update: (id, patch) => invoke('profiles:update', id, patch),
    duplicate: (id, withWorlds) => invoke('profiles:duplicate', id, withWorlds),
    remove: (id, deleteFiles) => invoke('profiles:remove', id, deleteFiles),
  },
  mods: {
    search: (q, profileId, opts) => invoke('mods:search', q, profileId, opts),
    packs: (profileId) => invoke('mods:packs', profileId),
    install: (id, profileId) => invoke('mods:install', id, profileId),
    pack: (name, profileId) => invoke('mods:pack', name, profileId),
    list: (profileId) => invoke('mods:list', profileId),
    remove: (profileId, f) => invoke('mods:remove', profileId, f),
    toggle: (profileId, f) => invoke('mods:toggle', profileId, f),
    updateAll: (profileId) => invoke('mods:updateAll', profileId),
  },
  game: {
    launch: (profileId) => invoke('game:launch', profileId),
    running: () => invoke('game:running'),
    stop: () => invoke('game:stop'),
    autoplay: () => invoke('test:autoplay'),
    openLogs: () => invoke('logs:open'),
  },
  update: {
    install: () => invoke('update:install'),
    check: () => invoke('update:check'),
  },
  on: (channel, cb) => {
    const allowed = ['status', 'log', 'game:closed', 'update', 'accounts:changed'];
    if (allowed.includes(channel)) ipcRenderer.on(channel, (_e, data) => cb(data));
  },
});
