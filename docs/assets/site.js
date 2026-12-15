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

/* Galene: the noise colours, the sea line drawn from the chosen one, and noise made here with Web
   Audio (a few seconds of generated noise, looped; faded in and out so it never clicks). */
function horizon() {
  var tones = [].slice.call(document.querySelectorAll('.tones [data-tone]'));
  var line = document.querySelector('.sea .sea-line'), body = document.querySelector('.sea .sea-body');
  var listen = document.getElementById('listen');
  if (!tones.length || !line) return;
  var rough = { violet: 1, blue: .8, white: .6, pink: .4, brown: .22 };
  var tone = (tones.filter(function (b) { return b.getAttribute('aria-pressed') === 'true'; })[0] || tones[tones.length - 1]).getAttribute('data-tone');
  var ctx = null, src = null, gain = null, playing = false;
  function draw() {
    var r = rough[tone] || .4, d = '', seed = 7;
    function rnd() { seed = (seed * 16807) % 2147483647; return seed / 2147483647 - .5; }
    for (var i = 0, y = 0; i <= 240; i++) {
      y = y * (1 - r) + rnd() * 14 * r;
      d += (i ? ' L' : 'M') + (i * 5) + ' ' + (100 + y * (1 + r * 2)).toFixed(1);
    }
    line.setAttribute('d', d);
    if (body) body.setAttribute('d', d + ' L1200 200 L0 200 Z');
  }
  function buffer() {
    var n = ctx.sampleRate * 4, b = ctx.createBuffer(1, n, ctx.sampleRate), x = b.getChannelData(0);
    var b0 = 0, b1 = 0, b2 = 0, b3 = 0, b4 = 0, b5 = 0, b6 = 0, last = 0, prev = 0;
    for (var i = 0; i < n; i++) {
      var w = Math.random() * 2 - 1, v;
      if (tone === 'pink') {
        b0 = .99886 * b0 + w * .0555179; b1 = .99332 * b1 + w * .0750759; b2 = .969 * b2 + w * .153852;
        b3 = .8665 * b3 + w * .3104856; b4 = .55 * b4 + w * .5329522; b5 = -.7616 * b5 - w * .016898;
        v = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * .5362) * .11; b6 = w * .115926;
      } else if (tone === 'brown') { last = (last + .02 * w) / 1.02; v = last * 3.5; }
      else if (tone === 'blue') { v = (w - prev) * .5; prev = w; }
      else if (tone === 'violet') { var d1 = w - prev; v = (d1 - last) * .25; last = d1; prev = w; }
      else v = w * .5;
      x[i] = v;
    }
    var f = Math.floor(ctx.sampleRate * .05);
    for (var k = 0; k < f; k++) { var t = k / f; x[k] = x[k] * t + x[n - f + k] * (1 - t); }
    return b;
  }
  function start() {
    ctx = ctx || new (window.AudioContext || window.webkitAudioContext)();
    gain = ctx.createGain(); gain.gain.value = 0; gain.connect(ctx.destination);
    src = ctx.createBufferSource(); src.buffer = buffer(); src.loop = true; src.loopEnd = src.buffer.duration - .05;
    src.connect(gain); src.start();
    gain.gain.linearRampToValueAtTime(.35, ctx.currentTime + .4);
  }
  function stop() {
    if (!src) return;
    var s = src, g = gain; src = null;
    g.gain.cancelScheduledValues(ctx.currentTime); g.gain.setValueAtTime(g.gain.value, ctx.currentTime);
    g.gain.linearRampToValueAtTime(0, ctx.currentTime + .3);
    setTimeout(function () { s.stop(); g.disconnect(); }, 350);
  }
  function label() {
    if (!listen) return;
    listen.textContent = (playing ? 'Pause ' : 'Listen to ') + tone + ' noise';
    listen.setAttribute('aria-pressed', playing ? 'true' : 'false');
  }
  tones.forEach(function (b) {
    b.addEventListener('click', function () {
      tone = b.getAttribute('data-tone');
      tones.forEach(function (o) { o.setAttribute('aria-pressed', o === b ? 'true' : 'false'); });
      draw(); label();
      if (playing) { stop(); start(); }
    });
  });
  if (listen) listen.addEventListener('click', function () {
    playing = !playing;
    if (playing) start(); else stop();
    label();
  });
  draw(); label();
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
