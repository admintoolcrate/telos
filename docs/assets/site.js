/* The ToolCrate family website: the light/dark toggle, the phone on the home page (swipe
   between the app's screens, or use the dots, the arrows or the arrow keys), and the working
   parts of each app's own opening (family-look.md, "Each app's own"): Galene's noise, Stagira's
   tallies, Lyceum's page, Telos's quick add. Kairos's breathing circle is CSS only.
   Nothing here is sent anywhere or kept: no network, no storage beyond the light/dark choice.
   This file is the same in Stagira, Lyceum, Telos, Kairos and Galene (docs/assets/site.js); its
   one source is admintoolcrate/toolcrate-family. */
(function () {
  var root = document.documentElement, btn = document.getElementById('theme');
  var key = root.getAttribute('data-theme-key') || 'theme';
  function current() { return root.getAttribute('data-theme') || (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'); }
  if (btn) btn.addEventListener('click', function () {
    var t = current() === 'dark' ? 'light' : 'dark';
    root.setAttribute('data-theme', t);
    try { localStorage.setItem(key, t); } catch (e) {}
  });

  phone(); horizon(); ledger(); journal(); quickAdd();
})();

function phone() {
  var slides = document.getElementById('slides');
  if (!slides) return;
  var all = [].slice.call(slides.children);
  var dots = [].slice.call(document.querySelectorAll('.dot-btn'));
  var prev = document.getElementById('prev'), next = document.getElementById('next');
  var cap = document.getElementById('caption-name'), desc = document.getElementById('caption-desc');
  var reduced = function () { return matchMedia('(prefers-reduced-motion: reduce)').matches; };
  var go = function (i) { slides.scrollTo({ left: i * slides.clientWidth, behavior: reduced() ? 'auto' : 'smooth' }); };
  var at = function () { return Math.max(0, Math.min(all.length - 1, Math.round(slides.scrollLeft / slides.clientWidth))); };
  var shown = -1;
  var sync = function () {
    var i = at();
    if (i === shown) return;
    shown = i;
    dots.forEach(function (d, j) { if (j === i) d.setAttribute('aria-current', 'true'); else d.removeAttribute('aria-current'); });
    prev.disabled = i === 0; next.disabled = i === all.length - 1;
    if (cap) cap.textContent = all[i].getAttribute('data-name') || '';
    if (desc) desc.textContent = all[i].getAttribute('data-desc') || '';
  };
  dots.forEach(function (d, i) { d.addEventListener('click', function () { go(i); }); });
  slides.addEventListener('scroll', sync, { passive: true });
  prev.addEventListener('click', function () { go(Math.max(at() - 1, 0)); });
  next.addEventListener('click', function () { go(Math.min(at() + 1, all.length - 1)); });
  slides.addEventListener('keydown', function (e) {
    if (e.key === 'ArrowRight') { go(Math.min(at() + 1, all.length - 1)); e.preventDefault(); }
    if (e.key === 'ArrowLeft') { go(Math.max(at() - 1, 0)); e.preventDefault(); }
  });
  /* Drag with a mouse, too: phones swipe natively. */
  var dragX = null, startLeft = 0;
  slides.addEventListener('pointerdown', function (e) {
    if (e.pointerType !== 'mouse') return;
    dragX = e.clientX; startLeft = slides.scrollLeft; slides.style.scrollSnapType = 'none';
  });
  addEventListener('pointermove', function (e) { if (dragX !== null) slides.scrollLeft = startLeft - (e.clientX - dragX); });
  addEventListener('pointerup', function (e) {
    if (dragX === null) return;
    var moved = e.clientX - dragX; dragX = null; slides.style.scrollSnapType = '';
    var i = Math.round(startLeft / slides.clientWidth) + (moved < -40 ? 1 : moved > 40 ? -1 : 0);
    go(Math.max(0, Math.min(all.length - 1, i)));
  });
  sync();
}

/* Galene: one smooth sea line across the page, a few long, slow swells (the same every visit).
   The site plays no sound: the app is where to listen. */
function horizon() {
  var line = document.querySelector('.sea .sea-line'), body = document.querySelector('.sea .sea-body');
  if (!line) return;
  var waves = [[1.1, 14, .6], [2.3, 7, 2.1], [3.7, 3, 4.0]], d = '';
  for (var i = 0; i <= 240; i++) {
    var x = i / 240, y = 100;
    waves.forEach(function (w) { y += w[1] * Math.sin(2 * Math.PI * w[0] * x + w[2]); });
    d += (i ? ' L' : 'M') + (i * 5) + ' ' + y.toFixed(1);
  }
  line.setAttribute('d', d);
  if (body) body.setAttribute('d', d + ' L1200 200 L0 200 Z');
}

/* Stagira: a year of tallies from data-days, crossed in fives; "Strike a day" adds one. */
function ledger() {
  var year = document.querySelector('.year[data-days]');
  if (!year) return;
  var count = document.querySelector('.ledger-count .count'), meta = document.querySelector('[data-of-year]');
  var strike = document.getElementById('strike'), ns = 'http://www.w3.org/2000/svg';
  var days = parseInt(year.getAttribute('data-days'), 10) || 0, groups = [];
  var strokes = ['M3 1v12', 'M8 1v12', 'M13 1v12', 'M18 1v12', 'M0 11L22 3'];
  for (var g = 0; g < 73; g++) {
    var svg = document.createElementNS(ns, 'svg'), paths = [];
    svg.setAttribute('viewBox', '0 0 24 14'); svg.setAttribute('aria-hidden', 'true');
    strokes.forEach(function (d, k) {
      var p = document.createElementNS(ns, 'path'); p.setAttribute('d', d);
      if (k === 4) p.setAttribute('class', 'slash');
      svg.appendChild(p); paths.push(p);
    });
    year.appendChild(svg); groups.push(paths);
  }
  function show() {
    groups.forEach(function (paths, g) {
      var n = Math.max(0, Math.min(5, days - g * 5));
      paths.forEach(function (p, k) { p.classList.toggle('on', k < n); });
    });
    year.setAttribute('aria-label', days + ' of 365 days kept, in tallies of five');
    if (count) count.textContent = days;
    if (meta) meta.textContent = days + ' of 365';
  }
  year.setAttribute('role', 'img');
  if (strike) strike.addEventListener('click', function () { if (days < 365) { days++; show(); } });
  show();
}

/* Lyceum: try today's question. Nothing is saved; keeping the page only shows the passage. */
function journal() {
  var keep = document.getElementById('keep'), field = document.getElementById('try-page');
  var kept = document.querySelector('.kept'), tryBox = document.querySelector('.try');
  if (!keep || !field || !kept) return;
  keep.addEventListener('click', function () {
    var words = kept.querySelector('.kept-words');
    if (words) words.textContent = field.value.trim() || 'A few lines, kept.';
    if (tryBox) tryBox.hidden = true;
    kept.hidden = false;
    var q = kept.querySelector('blockquote'); if (q) { q.setAttribute('tabindex', '-1'); q.focus(); }
  });
}

/* Telos: quick add, understood as you type. The same kinds of token the app reads: a day, a
   time, #tag, @context, ~estimate and ! for important. */
function quickAdd() {
  var input = document.getElementById('qa'), chips = document.querySelector('.quick-add .chips');
  var title = document.querySelector('.quick-add .qa-title');
  if (!input || !chips) return;
  var rules = [
    [/\b(today|tonight|tomorrow|monday|tuesday|wednesday|thursday|friday|saturday|sunday)\b/i, function (m) { return m[1].toLowerCase(); }],
    [/\b(\d{1,2})(:\d\d)?\s?(am|pm)\b/i, function (m) { return m[0].replace(/\s/g, '').toLowerCase(); }],
    [/#([\w-]+)/, function (m) { return '#' + m[1].toLowerCase(); }],
    [/@([\w-]+)/, function (m) { return '@' + m[1].toLowerCase(); }],
    [/~\s?(\d+)\s?(m|h)\b/i, function (m) { return '~' + m[1] + m[2].toLowerCase(); }],
    [/(^|\s)!(?=\s|$)/, function () { return 'important'; }]
  ];
  function parse() {
    var rest = input.value, found = [];
    rules.forEach(function (r) {
      var m = rest.match(r[0]);
      if (m) { found.push(r[1](m)); rest = rest.replace(m[0], ' '); }
    });
    chips.textContent = '';
    found.forEach(function (c) { var li = document.createElement('li'); li.textContent = c; chips.appendChild(li); });
    rest = rest.replace(/\s+/g, ' ').trim();
    if (title) title.textContent = rest ? 'Task: ' + rest : '';
  }
  input.addEventListener('input', parse);
  parse();
}
