/* Shared by every page: header, footer, the reactor canvas, and helpers for talking to the Java server. */
(function () {
  const PAGES = [
    { href: '/encrypt.html', label: 'Encrypt' },
    { href: '/compare.html', label: 'Compare' },
    { href: '/break.html', label: 'Break it' },
    { href: '/insecure.html', label: 'Why it fails' },
  ];
  const clean = (p) => p.replace(/\.html$/, '').replace(/\/$/, '') || '/';
  const here = clean(location.pathname);

  const lockIcon =
    '<svg viewBox="0 0 24 24" aria-hidden="true"><defs><linearGradient id="bg1" x1="0" y1="0" x2="1" y2="1">' +
    '<stop offset="0" stop-color="#8b5cf6"/><stop offset="1" stop-color="#3b82f6"/></linearGradient></defs>' +
    '<path d="M8 11V8a4 4 0 0 1 8 0v3" fill="none" stroke="url(#bg1)" stroke-width="2" stroke-linecap="round"/>' +
    '<rect x="5" y="10.5" width="14" height="10" rx="2.6" fill="url(#bg1)"/></svg>';

  const links = PAGES.map((p) =>
    '<a href="' + p.href + '"' + (clean(p.href) === here ? ' aria-current="page"' : '') + '>' + p.label + '</a>').join('');

  document.body.insertAdjacentHTML('afterbegin',
    '<a class="skip" href="#main">Skip to content</a>' +
    '<canvas id="stage" aria-hidden="true"></canvas>' +
    '<header class="site-top"><a class="brand" href="/">' + lockIcon + '<span>Cipher Toolkit</span></a>' +
    '<nav class="pill-nav" aria-label="Main">' + links + '</nav></header>');
  document.body.insertAdjacentHTML('beforeend',
    '<footer class="foot">Classical Cipher Learning Toolkit. Every cipher and every attack on this site runs in Java on this computer.</footer>');

  const reactor = document.createElement('script');
  reactor.type = 'module';
  reactor.src = '/js/scene.js';
  document.body.appendChild(reactor);

  const L = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';
  const SUP = { 0: '⁰', 1: '¹', 2: '²', 3: '³', 4: '⁴', 5: '⁵', 6: '⁶', 7: '⁷', 8: '⁸', 9: '⁹' };

  const CT = {
    L,
    SAMPLE:
      'Classical ciphers were used for centuries to protect secret messages. Julius Caesar shifted letters to hide his ' +
      'military orders, and later people invented more complicated systems. However, every one of these methods leaves ' +
      'patterns in the text, and a patient analyst can use those patterns to recover the original message without ever ' +
      'knowing the key. During the sixteenth century, a French diplomat described a cipher that uses a keyword to change ' +
      'the shift for every letter. For almost three hundred years, many people believed that this system could never be ' +
      'broken. Then a retired army officer noticed that repeating keywords create repeating patterns, and he found a way ' +
      'to measure the length of the key. Once the length is known, the problem turns into several simple Caesar ciphers, ' +
      'and each of them can be solved by counting letters. Modern encryption was designed to avoid exactly these ' +
      'weaknesses, which is why computers today rely on mathematics instead of simple letter substitutions.',

    esc(s) {
      return String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
    },

    /** Tell the reactor something happened: 'lock', 'unlock', 'error', 'break' or 'tick'. */
    pulse(kind) {
      window.dispatchEvent(new CustomEvent('ct:pulse', { detail: { kind } }));
    },

    /** Send a form to the Java server and return its JSON answer. Throws an Error with a readable message. */
    async api(url, params) {
      let res;
      try {
        res = await fetch(url, { method: 'POST', body: new URLSearchParams(params) });
      } catch (e) {
        throw new Error('Cannot reach the Java server. Check that WebServer is still running.');
      }
      let data;
      try {
        data = await res.json();
      } catch (e) {
        throw new Error('The server sent a reply this page could not read.');
      }
      if (!res.ok || data.error) throw new Error(data.error || 'Something went wrong on the server.');
      return data;
    },

    /** Draw a 26-bar letter frequency chart into `el`. */
    bars(el, counts) {
      const total = counts.reduce((a, b) => a + b, 0) || 1;
      const max = Math.max(...counts, 1);
      const peaks = counts.map((c, i) => [c, i]).sort((a, b) => b[0] - a[0]).slice(0, 3).filter((x) => x[0] > 0).map((x) => x[1]);
      let html = '<div class="bars" role="img" aria-label="Letter frequency chart">';
      counts.forEach((c, i) => {
        html += '<i class="bar' + (peaks.includes(i) ? ' peak' : '') + '" style="--h:0;--i:' + i + '" data-h="' + (c / max * 100).toFixed(1) +
          '" title="' + L[i] + ': ' + (c / total * 100).toFixed(1) + '%"></i>';
      });
      html += '</div><div class="letters">' + [...L].map((ch) => '<span>' + ch + '</span>').join('') + '</div>';
      el.innerHTML = html;
      requestAnimationFrame(() => requestAnimationFrame(() =>
        el.querySelectorAll('.bar').forEach((b) => b.style.setProperty('--h', b.dataset.h))));
    },

    /** "12.1%" style peak letter description for a set of counts. */
    peak(counts) {
      const total = counts.reduce((a, b) => a + b, 0) || 1;
      let best = 0;
      counts.forEach((c, i) => { if (c > counts[best]) best = i; });
      return { letter: L[best], pct: (counts[best] / total * 100).toFixed(1) };
    },

    /** 403291461126605635584000000 -> "4.03 × 10²⁶" */
    sci(digits) {
      const s = String(digits);
      if (s.length <= 6) return Number(s).toLocaleString('en-US');
      let m = Math.round(Number(s.slice(0, 4)) / 10) / 100;
      let e = s.length - 1;
      if (m >= 10) { m /= 10; e += 1; }
      return m.toFixed(2) + ' × 10' + String(e).split('').map((d) => SUP[d]).join('');
    },

    /** Seconds -> a short readable duration. */
    duration(seconds) {
      if (seconds < 1) return 'under a second';
      const units = [['year', 31557600], ['day', 86400], ['hour', 3600], ['minute', 60], ['second', 1]];
      for (const [name, size] of units) {
        if (seconds >= size) {
          const v = seconds / size;
          if (name === 'year' && v >= 1e6) {
            const e = Math.floor(Math.log10(v));
            return (v / Math.pow(10, e)).toFixed(1) + ' × 10' + String(e).split('').map((d) => SUP[d]).join('') + ' years';
          }
          const n = v >= 100 ? Math.round(v).toLocaleString('en-US') : v.toFixed(v < 10 ? 1 : 0);
          return n + ' ' + name + (Number(n.replace(/,/g, '')) === 1 ? '' : 's');
        }
      }
      return 'under a second';
    },

    ms(v) {
      const n = Number(v);
      return (n < 10 ? n.toFixed(2) : n.toFixed(1)) + ' ms';
    },
  };
  window.CT = CT;
})();
