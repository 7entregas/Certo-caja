(function(){
  const now = () => new Date().toISOString();
  const uid = () => (crypto.randomUUID ? crypto.randomUUID() : String(Math.random()));
  const NEG = 'neg-1';
  const DB = window.__DB = {
    negocios: [{ id: NEG, nombre: 'Bodega de prueba', tema: 'azul', modo_cierre: 'dia', cajeros: [], configurado: true, modo_hoy: null, modo_hoy_fecha: null, lector_visto: now() }],
    pagos: [], turnos: [], cierres: [], eventos: []
  };
  if (window.__ADMIN) DB.negocios = []; // cuenta de administrador: no tiene negocio
  const LOG = window.__LOG = { queries: [], channels: 0, removed: 0 };
  const channels = window.__CH = [];
  window.__OFFLINE = false;

  function Q(table) {
    this.t = table; this.f = []; this.op = 'select'; this.cols = '*'; this.one = null; this.lim = null; this.ord = null; this.row = null; this.ret = false;
  }
  Q.prototype.select = function (c) { if (this.op === 'insert') { this.ret = true; return this; } this.cols = c || '*'; return this; };
  Q.prototype.eq = function (k, v) { this.f.push(r => r[k] === v); return this; };
  Q.prototype.gte = function (k, v) { this.f.push(r => r[k] >= v); return this; };
  Q.prototype.lte = function (k, v) { this.f.push(r => r[k] <= v); return this; };
  Q.prototype.is = function (k, v) { this.f.push(r => (r[k] ?? null) === v); return this; };
  Q.prototype.filter = function () { return this; };
  Q.prototype.order = function (k, o) { this.ord = [k, o && o.ascending === false ? -1 : 1]; return this; };
  Q.prototype.limit = function (n) { this.lim = n; return this; };
  Q.prototype.abortSignal = function () { return this; };
  Q.prototype.maybeSingle = function () { this.one = 'maybe'; return this; };
  Q.prototype.single = function () { this.one = 'single'; return this; };
  Q.prototype.insert = function (row) { this.op = 'insert'; this.row = row; return this; };
  Q.prototype.update = function (row) { this.op = 'update'; this.row = row; return this; };
  Q.prototype.delete = function () { this.op = 'delete'; return this; };
  Q.prototype.run = function () {
    LOG.queries.push(this.t + ':' + this.op + ':' + this.cols);
    if (window.__OFFLINE) return { data: null, error: { message: 'offline' } };
    const T = DB[this.t] = DB[this.t] || [];
    if (this.op === 'insert') {
      const def = this.t === 'turnos' ? { abierto_en: now(), cerrado_en: null, salidas: [] } : this.t === 'cierres' ? { deshecho: false } : {};
      const rows = (Array.isArray(this.row) ? this.row : [this.row]).map(r => ({ id: uid(), creado_en: now(), ...def, ...r }));
      rows.forEach(r => insertRow(this.t, r));
      return { data: this.one ? rows[0] : rows, error: null };
    }
    let rows = T.filter(r => this.f.every(fn => fn(r)));
    if (this.op === 'delete') { DB[this.t] = T.filter(r => !rows.includes(r)); return { data: null, error: null }; }
    if (this.op === 'update') { rows.forEach(r => Object.assign(r, this.row)); return { data: rows, error: null }; }
    if (this.ord) { const [k, d] = this.ord; rows = rows.slice().sort((a, b) => (a[k] > b[k] ? 1 : a[k] < b[k] ? -1 : 0) * d); }
    if (this.lim) rows = rows.slice(0, this.lim);
    if (this.cols !== '*') rows = rows.map(r => { const o = {}; this.cols.split(',').forEach(c => o[c.trim()] = r[c.trim()]); return o; });
    rows = rows.map(r => ({ ...r }));
    if (this.one) return { data: rows[0] || null, error: this.one === 'single' && !rows[0] ? { message: 'none' } : null };
    return { data: rows, error: null };
  };
  Q.prototype.then = function (res, rej) { return Promise.resolve().then(() => this.run()).then(res, rej); };

  function insertRow(t, r) {
    DB[t].push(r);
    for (const ch of channels) if (ch.state === 'joined') for (const h of ch.hs) if (h.table === t && (h.event === 'INSERT' || h.event === '*')) setTimeout(() => h.cb({ eventType: 'INSERT', new: r }), 5);
  }
  window.__insertPago = (o) => insertRow('pagos', { id: uid(), negocio_id: NEG, recibido_en: now(), creado_en: now(), formato: 'A', manual: false, ...o });
  window.__insertEvento = (o) => insertRow('eventos', { id: uid(), negocio_id: NEG, revisado: false, creado_en: now(), ...o });
  window.__killChannels = () => { for (const ch of channels) if (ch.state === 'joined') { ch.state = 'closed'; ch.cb && ch.cb('CLOSED'); } };

  function Ch(name) { this.name = name; this.hs = []; this.state = 'init'; LOG.channels++; channels.push(this); }
  Ch.prototype.on = function (type, opt, cb) { this.hs.push({ table: opt.table, event: opt.event, cb }); return this; };
  Ch.prototype.subscribe = function (cb) { this.cb = cb; setTimeout(() => { if (this.state === 'removed') return; if (window.__OFFLINE) { this.state = 'closed'; cb('CHANNEL_ERROR'); return; } this.state = 'joined'; cb('SUBSCRIBED'); }, 20); return this; };

  window.supabase = {
    createClient() {
      return {
        from: t => new Q(t),
        channel: n => new Ch(n),
        rpc: async f => { LOG.queries.push('rpc:' + f); if (f === 'es_soporte') return { data: !!window.__ADMIN, error: null }; if (f === 'resumen_soporte' && window.__ADMIN) return { data: [], error: null }; return { data: null, error: { message: 'Sin acceso' } }; },
        removeChannel: ch => { LOG.removed++; ch.state = 'removed'; ch.cb && ch.cb('CLOSED'); },
        auth: {
          getSession: async () => ({ data: { session: { user: { id: 'u1' } } } }),
          signOut: async () => ({}), signInWithPassword: async () => ({}), signUp: async () => ({}),
          mfa: {
            getAuthenticatorAssuranceLevel: async () => ({ data: { currentLevel: window.__AAL || 'aal1' }, error: null }),
            listFactors: async () => ({ data: { all: window.__FACTORES || [] }, error: null }),
            unenroll: async () => ({ data: {}, error: null }),
            enroll: async () => ({ data: { id: 'f1', totp: { uri: 'otpauth://totp/Certo:prueba?secret=ABCDEFGHIJKLMNOP&issuer=Certo', secret: 'ABCDEFGHIJKLMNOP', qr_code: 'data:image/svg+xml;utf-8,<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"></svg>' } }, error: null }),
            challengeAndVerify: async ({ code }) => { if (code === '123456') { window.__AAL = 'aal2'; return { data: {}, error: null }; } return { data: null, error: { message: 'Invalid TOTP code entered' } }; }
          }
        }
      };
    }
  };
})();
