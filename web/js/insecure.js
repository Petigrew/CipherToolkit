(function () {
  const { api, pulse, esc, ms, sci, duration } = CT;
  const $ = (id) => document.getElementById(id);

  /* ----- counting keys (log scale) ----- */
  const LOG_MAX = 40;
  const factorial26 = '403291461126605635584000000';
  const logbars = $('logbars');

  function vigKeys(n) { return BigInt(26) ** BigInt(n); }

  function bar(label, digits, cls, id) {
    const s = String(digits);
    const lg = (s.length - 1) + Math.log10(Number(s[0] + '.' + (s.slice(1, 6) || '0')));
    return '<div class="lb ' + (cls || '') + '"' + (id ? ' id="' + id + '"' : '') + '><span>' + label + '</span>' +
      '<span class="track"><i class="fill" style="--w:' + Math.min(100, lg / LOG_MAX * 100).toFixed(1) + '"></i></span>' +
      '<span class="num">' + sci(s) + '</span></div>';
  }

  function drawBars(len) {
    logbars.innerHTML =
      bar('Caesar', '26') +
      bar('Substitution', factorial26) +
      bar('Vigenère, ' + len + ' letters', vigKeys(len).toString(), '', 'vigrow') +
      bar('AES-128 (modern)', (BigInt(2) ** BigInt(128)).toString(), 'aes');
  }

  function drawTimeline(len) {
    const keys = Number(vigKeys(len));
    const secs = keys / 1e9 / 2;      // on average half the keys are tried before the right one turns up
    $('timeline').innerHTML = 'A computer trying a billion keys a second would need <b>' + duration(secs) + '</b> on average to find a ' + len +
      '-letter Vigenère keyword by brute force. That is the slow way, and the next section shows the attacker does not take it.';
  }

  const len = $('len');
  function update() {
    const n = Number(len.value);
    $('lenOut').textContent = n + (n === 1 ? ' letter' : ' letters');
    drawBars(n);
    drawTimeline(n);
  }
  len.addEventListener('input', update);
  update();

  /* ----- real attack timings from the Java server ----- */
  async function ledger() {
    const el = $('ledger');
    try {
      const [c, s, v] = await Promise.all(['caesar', 'substitution', 'vigenere'].map((t) =>
        api('/api/attack', { cipher: t, key: '', text: CT.SAMPLE })));
      el.innerHTML =
        '<div><span>Caesar: 26 keys</span><b class="hit">' + ms(c.ms) + '</b><small>Tried every shift and kept the one that looks most like English. Secret ' + esc(c.secret) + ', found ' + esc(c.found) + '.</small></div>' +
        '<div><span>Substitution: ' + sci(s.keyspace) + ' keys</span><b class="hit">' + ms(s.ms) + '</b><small>No key search at all. Ranked the letters by how often they appear. ' + Math.round(s.accuracy) + '% of the text came back at once.</small></div>' +
        '<div><span>Vigenère: 26<sup>' + v.secret.length + '</sup> = ' + sci(v.keyspace) + ' keys</span><b class="hit">' + ms(v.ms) + '</b><small>Found the key length (' + v.length + ') from letter statistics, then solved each key letter on its own. Secret ' + esc(v.secret) + ', found ' + esc(v.found) + '.</small></div>';
      return true;
    } catch (e) {
      el.innerHTML = '<div><span>Attack timings</span><b>n/a</b><small>' + esc(e.message) + '</small></div>';
      return false;
    }
  }
  ledger();
  $('again').addEventListener('click', async () => { if (await ledger()) pulse('break'); });
})();
