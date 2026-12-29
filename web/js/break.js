(function () {
  const { api, pulse, esc, ms, sci, L } = CT;
  const $ = (id) => document.getElementById(id);

  const HINTS = {
    caesar: 'Leave blank for a random shift from 1 to 25, or type your own whole number.',
    substitution: 'Leave blank for a random 26-letter key, or type your own.',
    vigenere: 'Leave blank for a random keyword, or type your own (letters only).',
  };
  let cipher = 'caesar';
  $('text').value = CT.SAMPLE;

  function setCipher(c) {
    cipher = c;
    document.querySelectorAll('#cipher button').forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.c === c)));
    $('hint').textContent = HINTS[c];
    $('key').placeholder = c === 'caesar' ? 'for example 11' : c === 'substitution' ? 'random' : 'for example LEMON';
  }

  const N = (x) => '<span class="n">' + esc(x) + '</span>';
  const step = (n, title, body) =>
    '<div class="step"><div class="step-head"><span class="n">' + n + '</span><h3>' + title + '</h3></div>' + body + '</div>';

  /* ----- one visual per attack ----- */

  function caesarViz(d) {
    const min = Math.min(...d.scores), max = Math.max(...d.scores);
    const span = Math.log(max / min) || 1;
    const bars = d.scores.map((s, i) => {
      const h = 100 * Math.pow(1 - Math.log(s / min) / span, 3);      // cubed so the winner stands out
      return '<i class="sb' + (i === d.best ? ' win' : '') + '" style="--h:0;--i:' + i + '" data-h="' + h.toFixed(1) + '" title="shift ' + i + ', score ' + s + '"></i>';
    }).join('');
    const labels = d.scores.map((_, i) => '<span>' + i + '</span>').join('');
    return '<div class="sbars">' + bars + '</div><div class="sblabels">' + labels + '</div>' +
      '<p class="hint">One bar per possible shift. A tall bar means the decrypted text looks like English. The highlighted bar is the winner.</p>';
  }

  function substitutionViz(d) {
    let ok = 0;
    const cells = [...L].map((c, i) => {
      const g = d.guessMap[i], t = d.trueMap[i];
      const cls = g === '?' ? 'na' : g === t ? 'ok' : 'bad';
      if (cls === 'ok') ok++;
      return '<div class="mc ' + cls + '"><small>' + c + '</small>' + g + '</div>';
    }).join('');
    return '<div class="map">' + cells + '</div>' +
      '<p class="hint">Each cell shows a letter found in the ciphertext (small) and the plain letter the attacker guessed for it. ' +
      'Blue is right, pink is wrong. ' + ok + ' of 26 mappings are correct. The attacker simply matched the most common cipher letters to E, T, A, O, I and so on.</p>';
  }

  function vigenereViz(d) {
    const n = d.ics.length;
    const lo = 0.03, hi = 0.075;                                   // zoom in on the interesting range
    const h = (v) => Math.max(2, Math.min(100, ((Number(v) - lo) / (hi - lo)) * 100));
    const bars = d.ics.map((v, i) => '<i class="ib' + (i + 1 === d.length ? ' win' : '') + '" style="--h:0;--i:' + i + '" data-h="' + h(v).toFixed(1) +
      '" title="length ' + (i + 1) + ', IC ' + v + '"></i>').join('');
    const labels = d.ics.map((_, i) => '<span>' + (i + 1) + '</span>').join('');
    return '<div class="icbars" style="--n:' + n + '">' + bars +
      '<div class="ref" style="--at:' + h(0.067).toFixed(1) + '"><em>English 0.067</em></div>' +
      '<div class="ref" style="--at:' + h(0.038).toFixed(1) + '"><em>random 0.038</em></div></div>' +
      '<div class="iclabels" style="--n:' + n + '">' + labels + '</div>' +
      '<p class="hint">Each bar is a guess at the key length. When the guess is right (or a multiple of it), the letters in each column all share one Caesar shift, ' +
      'so the counts become uneven again and the bar jumps up towards the English line. The attacker took the shortest tall bar (' + d.length + '), then solved each column as a Caesar cipher.</p>';
  }

  /* ----- the three steps ----- */

  function diffText(original, recovered) {
    let html = '';
    for (let i = 0; i < original.length; i++) {
      const a = original[i], b = recovered[i];
      html += a.toUpperCase() === b.toUpperCase() ? esc(b) : '<mark>' + esc(b) + '</mark>';
    }
    return html;
  }

  function render(d) {
    const s = d.cipher;
    let how, vizTitle, viz, verdict, extra, recovered, strong = true;

    if (s === 'caesar') {
      vizTitle = 'Try all 26 shifts and score each result against English letter frequencies';
      viz = caesarViz(d);
      verdict = d.correct
        ? 'Shift <span class="hit">' + N(d.found) + '</span> recovered in ' + N(ms(d.ms)) + '. The secret was ' + N(d.secret) + '.'
        : 'The attack picked shift ' + N(d.found) + ' but the secret was ' + N(d.secret) + '. Short messages can fool it.';
      extra = 'With only 26 possible keys, the attacker just tried every one.';
      recovered = esc(d.recovered);
      strong = d.correct;
    } else if (s === 'substitution') {
      vizTitle = 'Rank the cipher letters by frequency and match them to English: E, T, A, O, I, N...';
      viz = substitutionViz(d);
      verdict = '<span class="hit">' + N(Math.round(d.accuracy) + '%') + '</span> of the letters recovered in ' + N(ms(d.ms)) + ', without trying a single key.';
      extra = 'There are ' + sci(d.keyspace) + ' possible keys and the attack never searched them. A person would finish the rest from word shapes like "the" and "tion". Pink marks the letters still wrong.';
      recovered = diffText(d.original, d.recovered);
      strong = d.accuracy >= 30;
    } else {
      vizTitle = 'Find the key length from the letter statistics, then solve each column like a Caesar cipher';
      viz = vigenereViz(d);
      verdict = d.correct
        ? 'Key <span class="hit">' + esc(d.found) + '</span> recovered in ' + N(ms(d.ms)) + '. The secret was ' + esc(d.secret) + '.'
        : 'The attack found key ' + esc(d.found) + ' but the secret was ' + esc(d.secret) + '. It is close, and a longer message fixes it.';
      extra = 'With a ' + d.secret.length + '-letter keyword there are 26<sup>' + d.secret.length + '</sup> = ' + sci(d.keyspace) + ' keys. The attacker never searched them: statistics gave the length, then each key letter in turn.';
      recovered = esc(d.recovered);
      strong = d.correct;
    }

    const warn = d.warning ? '<div class="warn">' + esc(d.warning) + '</div>' : '';
    $('results').innerHTML =
      step(1, 'What the attacker sees: only the ciphertext', '<div class="out">' + esc(d.ciphertext) + '</div>') +
      step(2, vizTitle, viz) +
      step(3, 'What the attacker recovers', '<p class="verdict">' + verdict + '</p><p class="hint">' + extra + '</p>' +
        '<div class="out diff" style="margin-top:12px">' + recovered + '</div>' + warn);

    document.querySelectorAll('#results .step').forEach((el, i) => {
      setTimeout(() => {
        el.classList.add('show');
        el.querySelectorAll('[data-h]').forEach((b) => b.style.setProperty('--h', b.dataset.h));
        if (i === 2) pulse(strong ? 'break' : 'tick');
      }, 250 + i * 900);
    });
  }

  async function run() {
    const btn = $('go');
    btn.disabled = true;
    btn.textContent = 'Attacking...';
    try {
      const d = await api('/api/attack', { cipher, key: $('key').value, text: $('text').value });
      render(d);
    } catch (e) {
      $('results').innerHTML = '<div class="out error">' + esc(e.message) + '</div>';
      pulse('error');
    } finally {
      btn.disabled = false;
      btn.textContent = 'Break it';
    }
  }

  document.querySelectorAll('#cipher button').forEach((b) => b.addEventListener('click', () => setCipher(b.dataset.c)));
  $('go').addEventListener('click', run);
  setCipher('caesar');
  run();
})();
