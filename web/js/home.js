(function () {
  const { esc, api, pulse, ms, sci } = CT;
  const SENTENCE = 'Meet me at the old library at midnight.';

  const rows = document.getElementById('disguiseRows');
  async function disguise() {
    try {
      const d = await api('/api/compare', { text: SENTENCE, shift: '7', keyword: 'VIOLET', subkey: '' });
      const names = { caesar: 'Caesar, shift 7', substitution: 'Substitution, random key', vigenere: 'Vigenère, keyword VIOLET' };
      rows.innerHTML = '<div><small>Plain message</small><code>' + esc(SENTENCE) + '</code></div>' +
        d.ciphers.map((c) => '<div><small>' + names[c.id] + '</small><code>' + esc(c.text) + '</code></div>').join('');
    } catch (e) {
      rows.innerHTML = '<div><small>The Java server did not answer</small><code>' + esc(e.message) + '</code></div>';
    }
  }
  disguise();
  document.getElementById('reroll').addEventListener('click', async () => {
    await disguise();
    pulse('lock');
  });

  const ledger = document.getElementById('ledger');
  async function runLedger() {
    try {
      const [c, s, v] = await Promise.all(['caesar', 'substitution', 'vigenere'].map((t) =>
        api('/api/attack', { cipher: t, key: '', text: CT.SAMPLE })));
      ledger.innerHTML =
        '<div><span>Caesar</span><b class="hit">' + ms(c.ms) + '</b><small>Tried all ' + c.keyspace + ' shifts. Secret shift ' + esc(c.secret) +
          ', found ' + esc(c.found) + '.</small></div>' +
        '<div><span>Substitution</span><b class="hit">' + ms(s.ms) + '</b><small>Counted letters instead of searching ' + sci(s.keyspace) +
          ' keys. ' + Math.round(s.accuracy) + '% of the text recovered before any human help.</small></div>' +
        '<div><span>Vigenère</span><b class="hit">' + ms(v.ms) + '</b><small>Read the key length (' + v.length + ') from letter statistics, then the key ' +
          esc(v.found) + '. Secret was ' + esc(v.secret) + '.</small></div>';
    } catch (e) {
      ledger.innerHTML = '<div><span>Attack results</span><b>n/a</b><small>' + esc(e.message) + '</small></div>';
    }
  }
  runLedger();

  // The reactor reacts the first time this part of the page is reached.
  const target = document.getElementById('breaking');
  if ('IntersectionObserver' in window) {
    const seen = new IntersectionObserver((entries) => {
      if (entries[0].isIntersecting) {
        pulse('break');
        seen.disconnect();
      }
    }, { threshold: 0.6 });
    seen.observe(target);
  }
})();
