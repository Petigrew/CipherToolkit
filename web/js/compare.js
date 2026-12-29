(function () {
  const { api, pulse, esc, bars, peak } = CT;
  const $ = (id) => document.getElementById(id);
  const NAMES = { plain: 'Plaintext', caesar: 'Caesar', substitution: 'Substitution', vigenere: 'Vigenère' };

  $('text').value = CT.SAMPLE;

  function row(entry) {
    const p = peak(entry.counts);
    const key = entry.id === 'plain' ? '' : '<p class="meta">Key <code>' + esc(entry.key) + '</code></p>';
    return '<article class="cmp' + (entry.id === 'plain' ? ' plain' : '') + '">' +
      '<div><h3>' + NAMES[entry.id] + '</h3>' + key +
      '<p class="meta">Most common letter <b>' + p.letter + '</b> (' + p.pct + '%)</p>' +
      '<p class="meta">Index of coincidence <b>' + entry.ic + '</b></p></div>' +
      '<div><div class="cap">Text</div><div class="ctext">' + esc(entry.text) + '</div></div>' +
      '<div><div class="cap">Letter frequencies</div><div class="chart" data-id="' + entry.id + '"></div></div>' +
      '</article>';
  }

  async function run(forceNewKey) {
    const err = $('err');
    err.hidden = true;
    if (forceNewKey) $('subkey').value = '';
    const btn = $('go');
    btn.disabled = true;
    try {
      const d = await api('/api/compare', {
        text: $('text').value, shift: $('shift').value, keyword: $('keyword').value, subkey: $('subkey').value,
      });
      const all = [d.plain, ...d.ciphers];
      const sub = d.ciphers.find((c) => c.id === 'substitution');
      if (!$('subkey').value.trim()) $('subkey').placeholder = 'Random key used: ' + sub.key;

      const ic = Object.fromEntries(all.map((e) => [e.id, e.ic]));
      const res = $('results');
      res.hidden = false;
      res.innerHTML =
        '<p class="note"><b>Index of coincidence</b> measures how uneven the letter counts are. English scores about 0.066 and random letters about 0.038. ' +
        'Here plaintext scores ' + ic.plain + ', Caesar ' + ic.caesar + ', substitution ' + ic.substitution + ' and Vigenère ' + ic.vigenere + '. ' +
        'Caesar and substitution only rename the letters, so the pattern survives and the score does not move. Vigenère spreads each letter across several others and flattens it.</p>' +
        all.map(row).join('');
      res.querySelectorAll('.chart').forEach((el) => bars(el, all.find((e) => e.id === el.dataset.id).counts));
      pulse('lock');
    } catch (e) {
      err.textContent = e.message;
      err.hidden = false;
      pulse('error');
    } finally {
      btn.disabled = false;
    }
  }

  $('go').addEventListener('click', () => run(false));
  $('reroll').addEventListener('click', () => run(true));
  run(false);
})();
