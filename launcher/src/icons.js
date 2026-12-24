// 선 아이콘 모음 (24칸, 굵기 1.8). data-icon="이름" 이 붙은 요소 앞에 자동으로 들어감
const ICONS = {
  home: '<path d="M4 11l8-7 8 7v8a1.5 1.5 0 01-1.5 1.5H15V15H9v5.5H5.5A1.5 1.5 0 014 19z"/>',
  layers: '<path d="M12 3.5l8.5 4.5-8.5 4.5L3.5 8zM3.5 12.200l8.5 4.5 8.5-4.5M3.5 16.200l8.5 4.5 8.5-4.5"/>',
  box: '<path d="M12 3l8 4.5v9L12 21l-8-4.5v-9zM4.3 7.700L12 12l7.7-4.300M12 12v8.7"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 3v2.5M12 18.5V21M21 12h-2.5M5.5 12H3M18.4 5.600l-1.8 1.800M7.4 16.600l-1.8 1.800M18.4 18.400l-1.8-1.800M7.4 7.400L5.6 5.6"/><circle cx="12" cy="12" r="6.5"/>',
  play: '<path d="M8 5.200v13.600L19 12z" fill="currentColor"/>',
  chev: '<path d="M7 10l5 5 5-5"/>',
  pencil: '<path d="M4.5 19.5l.8-3.700L16.2 4.900a1.5 1.5 0 012.1 0l.8.8a1.5 1.5 0 010 2.100L8.2 18.700z"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  search: '<circle cx="11" cy="11" r="6.5"/><path d="M16 16l4 4"/>',
  folder: '<path d="M3.5 7A1.5 1.5 0 015 5.5h4l2 2.300h8A1.5 1.5 0 0120.5 9.300V17A1.5 1.5 0 0119 18.5H5A1.5 1.5 0 013.5 17z"/>',
  refresh: '<path d="M19.5 12a7.5 7.5 0 11-2.3-5.400M19.5 4v4h-4"/>',
  copy: '<rect x="8.5" y="8.5" width="11" height="11" rx="2"/><path d="M15.5 8.5V6.300A1.8 1.8 0 0013.7 4.5H6.300A1.8 1.8 0 004.5 6.300v7.400a1.8 1.8 0 001.8 1.800h2.2"/>',
  trash: '<path d="M5 7h14M10 7V4.5h4V7M6.5 7l.8 12.5h9.400L17.5 7M10.2 10.5v5.5M13.8 10.5v5.5"/>',
  dots: '<g fill="currentColor" stroke="none"><circle cx="5.5" cy="12" r="1.7"/><circle cx="12" cy="12" r="1.7"/><circle cx="18.5" cy="12" r="1.7"/></g>',
  check: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  sparkle: '<path d="M12 4l1.9 5.100L19 11l-5.1 1.900L12 18l-1.9-5.100L5 11l5.1-1.900z"/>',
  bolt: '<path d="M13 3L5.5 13.5H11L10 21l8-11h-5.5z"/>',
  sun: '<circle cx="12" cy="12" r="3.8"/><path d="M12 3.5v2M12 18.5v2M20.5 12h-2M5.5 12h-2M18 6l-1.4 1.4M7.4 16.600L6 18M18 18l-1.4-1.4M7.4 7.400L6 6"/>',
  mic: '<rect x="9" y="3.5" width="6" height="11" rx="3"/><path d="M5.5 11.5a6.5 6.5 0 0013 0M12 18v2.5"/>',
  map: '<path d="M4 6.5l5.5-2 5 2 5.5-2v13l-5.5 2-5-2-5.5 2zM9.5 4.5v13M14.5 6.5v13"/>',
  tools: '<path d="M14.5 6.5a4 4 0 015-1L17 8l-1 2 2 1 2.5-2.5a4 4 0 01-5.5 4L8 19.5A2.1 2.1 0 015 16.5l7-7a4 4 0 012.5-3z"/>',
  user: '<circle cx="12" cy="8.5" r="3.8"/><path d="M4.8 20a7.2 7.2 0 0114.4 0"/>',
  dl: '<path d="M12 4.5v10M7.5 10.5L12 15l4.5-4.5M5 19.5h14"/>',
  warn: '<path d="M12 4l9 16H3zM12 10v4.5M12 17.300v.2"/>',
};
function icon(name, cls = 'ic') {
  const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  s.setAttribute('viewBox', '0 0 24 24');
  s.setAttribute('class', cls);
  s.setAttribute('aria-hidden', 'true');
  s.innerHTML = ICONS[name] || '';
  return s;
}
document.querySelectorAll('[data-icon]').forEach((e) => e.prepend(icon(e.dataset.icon)));
