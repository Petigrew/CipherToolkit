(function () {
  const { api, pulse, esc } = CT;
  const $ = (id) => document.getElementById(id);

  const INFO = {
    caesar: {
      key: '3',
      hint: 'A whole number: how many places every letter moves along the alphabet.',
      explain: 'Every letter moves the same number of places, and Z wraps round to A. With only 26 possible keys, trying them all takes a blink.',
    },
    substitution: {
      key: 'QWERTYUIOPASDFGHJKLZXCVBNM',
      hint: '26 different letters, A to Z in a scrambled order.',
      explain: 'The top row is the normal alphabet and the bottom row is what each letter becomes. A given letter always turns into the same letter, so the letter counts survive.',
    },
    vigenere: {
      key: 'LEMON',
      hint: 'A word made only of letters. Each key letter is a different Caesar shift.',
      explain: 'The keyword repeats under the message, and each key letter shifts the letter above it by its own amount (A=0, B=1, and so on). Spaces and punctuation do not use up a key letter.',
    },
  };

  let cipher = 'caesar';
  const out = $('out');

  function show(text, kind) {
    out.textContent = text;
    out.className = 'out' + (kind ? ' ' + kind : '');
  }

  function setCipher(c) {
    cipher = c;
    document.querySelectorAll('#cipher button').forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.c === c)));
    $('key').value = INFO[c].key;
    $('hint').textContent = INFO[c].hint;
    $('hint').classList.remove('bad');
    $('explain').textContent = INFO[c].explain;
    $('randomKey').hidden = c !== 'substitution';
    drawStrip();
  }

  async function run(mode) {
    try {
      const d = await api('/api/crypt', { cipher, key: $('key').value, text: $('text').value, mode });
      show(d.result);
      pulse(mode === 'encrypt' ? 'lock' : 'unlock');
    } catch (e) {
      show(e.message, 'error');
      pulse('error');
    }
  }

  /* the strip under the result: how the current key rewrites the alphabet (asked from Java) */
  let timer = 0;
  function drawStrip() {
    clearTimeout(timer);
    timer = setTimeout(async () => {
      const strip = $('strip');
      const hint = $('hint');
      hint.classList.remove('bad');
      hint.textContent = INFO[cipher].hint;
      if (cipher === 'vigenere') {
        const letters = [...$('text').value].filter((ch) => /[a-z]/i.test(ch)).slice(0, 26).map((ch) => ch.toUpperCase());
        const key = $('key').value.toUpperCase();
        if (!/^[A-Z]+$/.test(key)) {
          strip.innerHTML = '';
          if (key) { hint.textContent = 'The keyword must use letters only.'; hint.classList.add('bad'); }
          return;
        }
        let top = '', bottom = '';
        letters.forEach((ch, i) => { top += '<span class="a">' + ch + '</span>'; bottom += '<span class="c">' + key[i % key.length] + '</span>'; });
        strip.innerHTML = '<div class="strip" title="message letters">' + top + '</div><div class="strip" title="key letters" style="margin-top:3px">' + bottom + '</div>' +
          '<p class="hint">Top: your message. Bottom: the key letter that shifts it.</p>';
        return;
      }
      try {
        const d = await api('/api/crypt', { cipher, key: $('key').value, text: CT.L, mode: 'encrypt' });
        let a = '', b = '';
        for (let i = 0; i < 26; i++) { a += '<span class="a">' + CT.L[i] + '</span>'; b += '<span class="b">' + esc(d.result[i]) + '</span>'; }
        strip.innerHTML = '<div class="strip">' + a + '</div><div class="strip" style="margin-top:3px">' + b + '</div>' +
          '<p class="hint">Top: the plain letter. Bottom: what it becomes.</p>';
      } catch (e) {
        strip.innerHTML = '';
        hint.textContent = e.message;
        hint.classList.add('bad');
      }
    }, 220);
  }

  document.querySelectorAll('#cipher button').forEach((b) => b.addEventListener('click', () => setCipher(b.dataset.c)));
  $('enc').addEventListener('click', () => run('encrypt'));
  $('dec').addEventListener('click', () => run('decrypt'));
  $('key').addEventListener('input', drawStrip);
  $('text').addEventListener('input', () => { if (cipher === 'vigenere') drawStrip(); });
  $('randomKey').addEventListener('click', async () => {
    try {
      const d = await api('/api/randomkey', {});
      $('key').value = d.key;
      drawStrip();
      pulse('tick');
    } catch (e) { show(e.message, 'error'); }
  });
  $('use').addEventListener('click', () => {
    if (out.classList.contains('empty') || out.classList.contains('error')) return;
    $('text').value = out.textContent;
    if (cipher === 'vigenere') drawStrip();
  });
  $('copy').addEventListener('click', async () => {
    if (out.classList.contains('empty') || out.classList.contains('error')) return;
    try { await navigator.clipboard.writeText(out.textContent); pulse('tick'); } catch (e) { /* clipboard may be blocked */ }
  });

  setCipher('caesar');
})();
