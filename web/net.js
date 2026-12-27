const NET = (() => {
  const RELAYS = ['wss://relay.deev.is/', 'wss://relay.lax1dude.net/', 'wss://relay.shhnowisnottheti.me/'];
  const BLOCK = 36 ** 5,
    CHUNK = 16384,
    FULL = 1 << 20;
  const enc = new TextEncoder(),
    dec = new TextDecoder();
  const links = new Map(),
    hosts = new Map(),
    waiting = new Set();
  let next = 1,
    version = '',
    wake = () => {};
  const minorVersion = () => {
    const w = /^(\d\d)w(\d\d)/.exec(version),
      r = /^1\.(\d+)/.exec(version);
    return r
      ? +r[1]
      : w
        ? w[1] > 13 || (w[1] == 13 && w[2] > 35)
          ? 7
          : 3
        : /^(3D|1\.RV)/.test(version)
          ? 14
          : 0;
  };

  function wakeAll() {
    const l = [...waiting];
    waiting.clear();
    for (const id of l) wake(id);
  }

  class Bytes {
    constructor() {
      this.b = new Uint8Array(256);
      this.n = 0;
    }
    raw(a) {
      if (this.n + a.length > this.b.length) {
        const c = new Uint8Array(Math.max(this.b.length * 2, this.n + a.length));
        c.set(this.b.subarray(0, this.n));
        this.b = c;
      }
      this.b.set(a, this.n);
      this.n += a.length;
      return this;
    }
    u8(v) {
      return this.raw([v & 255]);
    }
    u16(v) {
      return this.raw([(v >> 8) & 255, v & 255]);
    }
    i32(v) {
      return this.raw([v >>> 24, (v >> 16) & 255, (v >> 8) & 255, v & 255]);
    }
    bool(v) {
      return this.u8(v ? 1 : 0);
    }
    varint(v) {
      v >>>= 0;
      while (v > 127) {
        this.u8((v & 127) | 128);
        v >>>= 7;
      }
      return this.u8(v);
    }
    str8(s) {
      const a = typeof s === 'string' ? enc.encode(s) : s;
      return this.u8(a.length).raw(a);
    }
    str16(s) {
      const a = typeof s === 'string' ? enc.encode(s) : s;
      return this.u16(a.length).raw(a);
    }
    str(s) {
      const a = enc.encode(s);
      return this.varint(a.length).raw(a);
    }
    wide(s) {
      this.u16(s.length);
      for (let i = 0; i < s.length; i++) this.u16(s.charCodeAt(i));
      return this;
    }
    done() {
      return this.b.slice(0, this.n);
    }
  }

  class Short extends Error {}
  class Reader {
    constructor(b) {
      this.b = b;
      this.p = 0;
    }
    raw(n) {
      if (this.p + n > this.b.length) throw new Short();
      return this.b.subarray(this.p, (this.p += n));
    }
    u8() {
      return this.raw(1)[0];
    }
    u16() {
      const a = this.raw(2);
      return (a[0] << 8) | a[1];
    }
    i16() {
      return (this.u16() << 16) >> 16;
    }
    varint() {
      let v = 0,
        s = 0,
        c;
      do {
        c = this.u8();
        v |= (c & 127) << s;
        s += 7;
      } while (c & 128 && s < 35);
      return v;
    }
    str8() {
      return dec.decode(this.raw(this.u8()));
    }
    str16() {
      return dec.decode(this.raw(this.u16()));
    }
    str() {
      return dec.decode(this.raw(this.varint()));
    }
    wide() {
      const n = this.u16();
      let s = '';
      for (let i = 0; i < n; i++) s += String.fromCharCode(this.u16());
      return s;
    }
    rest() {
      return this.raw(this.b.length - this.p);
    }
  }

  class Link {
    constructor() {
      this.id = next++;
      this.state = 0;
      this.q = [];
      this.have = 0;
      this.why = '';
      links.set(this.id, this);
    }
    open() {
      if (this.state === 0) this.state = 1;
      wakeAll();
    }
    push(b) {
      if (!b.length || this.state === 2) return;
      this.q.push(b);
      this.have += b.length;
      wakeAll();
    }
    fail(why) {
      if (this.state !== 2) {
        this.why = why || 'Connection closed';
        this.state = 2;
      }
      wakeAll();
    }
    room() {
      return true;
    }
    send() {}
    shut() {}
    take(a, n) {
      let done = 0;
      const mem = MEM.u8();
      while (done < n && this.q.length) {
        const h = this.q[0],
          k = Math.min(n - done, h.length);
        mem.set(h.subarray(0, k), a + done);
        done += k;
        if (k === h.length) this.q.shift();
        else this.q[0] = h.subarray(k);
      }
      this.have -= done;
      return done;
    }
  }

  function socket(urls, on) {
    let ws = null,
      over = false,
      i = 0;
    const s = {
      send: b => {
        if (ws && ws.readyState === 1) ws.send(b);
      },
      room: () => !ws || ws.bufferedAmount < FULL,
      close() {
        over = true;
        if (ws) ws.close();
      },
    };
    const again = () => {
      if (over) return;
      if (i >= urls.length) {
        over = true;
        on.fail("Couldn't connect to " + urls[0]);
        return;
      }
      let live = false,
        gone = false;
      const drop = () => {
        if (gone || over) return;
        gone = true;
        clearTimeout(t);
        if (live) {
          over = true;
          on.close();
        } else again();
      };
      const t = setTimeout(() => {
        if (!live) {
          const w = ws;
          drop();
          if (w) w.close();
        }
      }, 10000);
      let w;
      try {
        w = ws = new WebSocket(urls[i++]);
      } catch (e) {
        return drop();
      }
      w.binaryType = 'arraybuffer';
      w.onopen = () => {
        if (gone || over) {
          w.close();
          return;
        }
        live = true;
        clearTimeout(t);
        on.open(s);
      };
      w.onmessage = e => {
        if (!gone && !over) on.data(typeof e.data === 'string' ? e.data : new Uint8Array(e.data));
      };
      w.onclose = drop;
    };
    again();
    return s;
  }

  function serverUrls(host, port) {
    if (/^wss?:\/\//i.test(host)) return [host];
    if (/^(localhost$|\d+\.\d+\.\d+\.\d+$|\[)/i.test(host)) return [`ws://${host}:${port}/`];
    return port === 25565
      ? [`wss://${host}/`, `ws://${host}:${port}/`]
      : [`wss://${host}:${port}/`, `ws://${host}:${port}/`];
  }

  const plain = v =>
    typeof v === 'string'
      ? v
      : v == null
        ? ''
        : Array.isArray(v)
          ? v.map(plain).join('')
          : plain(v.text) + plain(v.translate) + plain(v.extra);
  function plainText(s) {
    if (/^[{["]/.test(s))
      try {
        return plain(JSON.parse(s)) || s;
      } catch (e) {}
    return s;
  }

  function icon(b) {
    const c = document.createElement('canvas');
    c.width = c.height = 64;
    c.getContext('2d').putImageData(new ImageData(new Uint8ClampedArray(b.slice(0, 16384)), 64, 64), 0, 0);
    return c.toDataURL('image/png');
  }

  function query(list, done) {
    let info = null,
      t0 = 0,
      ended = false;
    const end = pic => {
      if (ended) return;
      ended = true;
      clearTimeout(t);
      s.close();
      done(info && { ...info, pic });
    };
    const t = setTimeout(end, 15000);
    const s = socket(list, {
      open(w) {
        t0 = performance.now();
        w.send('Accept: MOTD');
      },
      data(d) {
        if (typeof d === 'string') {
          try {
            const j = JSON.parse(d),
              m = j.data;
            if (!m || typeof m !== 'object') return end();
            info = {
              ms: performance.now() - t0,
              motd: (m.motd || []).join('\n'),
              online: m.online | 0,
              max: m.max | 0,
              players: (m.players || []).map(String),
              name: String(j.vers || j.brand || 'Eagler'),
            };
            if (m.icon) setTimeout(end, 2000);
            else end();
          } catch (e) {
            end();
          }
        } else if (info && d.length >= 16384) end(icon(d));
      },
      close: () => end(),
      fail: () => end(),
    });
  }

  class EaglerLink extends Link {
    constructor(list) {
      super();
      this.list = list;
      this.in = new Bytes();
      this.stage = 'hello';
      this.redirects = 0;
      this.open();
    }
    room() {
      return !this.ws || this.ws.room();
    }
    shut() {
      this.over = true;
      if (this.ws) this.ws.close();
    }
    out(b) {
      const h = new Bytes();
      this.push(h.varint(b.length).raw(b).done());
    }
    kick(why) {
      if (this.stage === 'login')
        this.out(
          new Bytes()
            .varint(0)
            .str(JSON.stringify({ text: why }))
            .done(),
        );
      this.fail(why);
      this.shut();
    }
    send(b) {
      if (this.over) return;
      this.in.raw(b);
      const r = new Reader(this.in.b.subarray(0, this.in.n));
      let used = 0;
      try {
        while (r.p < r.b.length) {
          const p = r.raw(r.varint());
          used = r.p;
          this.packet(p.slice());
        }
      } catch (e) {
        if (!(e instanceof Short)) throw e;
      }
      this.in.b.copyWithin(0, used, this.in.n);
      this.in.n -= used;
    }
    packet(p) {
      if (this.stage === 'play') {
        this.ws.send(p);
        return;
      }
      const r = new Reader(p),
        id = r.varint();
      if (this.stage === 'hello') {
        if (id !== 0) return this.fail();
        this.proto = r.varint();
        r.str();
        r.u16();
        if (r.varint() === 1) this.stage = 'status';
        else this.stage = 'login';
      } else if (this.stage === 'status') {
        if (id === 0)
          query(this.list, i => {
            if (!i) return this.fail("Can't connect to server");
            this.ms = i.ms;
            const s = {
              version: { name: i.name, protocol: this.proto },
              players: {
                online: i.online,
                max: i.max,
                sample: i.players.map((name, n) => ({
                  name,
                  id: '00000000-0000-4000-8000-' + String(n).padStart(12, '0'),
                })),
              },
              description: { text: i.motd },
            };
            if (i.pic) s.favicon = i.pic;
            this.out(new Bytes().varint(0).str(JSON.stringify(s)).done());
          });
        else setTimeout(() => this.out(p), this.ms || 0);
      } else if (id === 0 && !this.name) {
        this.name = r.str();
        this.join(this.list);
      }
    }
    join(list) {
      this.level = 2;
      this.known = false;
      this.ws = socket(list, {
        open: w => {
          const b = new Bytes().u8(1).u8(2).u16(4).u16(2).u16(3).u16(4).u16(5).u16(1).u16(this.proto);
          w.send(b.str8('Everycraft').str8(version).bool(false).str8(this.name).done());
        },
        data: d => {
          try {
            this.reply(d);
          } catch (e) {
            this.kick('The server sent something unexpected: ' + e.message);
          }
        },
        close: () => {
          if (this.stage === 'play') this.fail();
          else this.kick('The server closed the connection');
        },
        fail: why => this.kick(why),
      });
    }
    reply(d) {
      if (typeof d === 'string') return;
      if (this.stage === 'play') {
        if (d[0] !== 0xee) this.out(d);
        return;
      }
      const r = new Reader(d),
        id = r.u8(),
        long = () => (this.known && this.level >= 3 ? r.str16() : r.str8());
      if (id === 2) {
        this.level = r.u16();
        r.u16();
        r.str8();
        r.str8();
        this.known = true;
        if (r.u8())
          return this.kick("This server wants a password before you join, and these ports can't do that yet");
        const b = new Bytes().u8(4).str8(this.name).str8('default').u8(0);
        if (this.level >= 4) b.bool(false).u8(0);
        if (this.level >= 5) b.varint(0).u8(0);
        this.ws.send(b.done());
      } else if (id === 3) {
        for (let n = r.u16(); n > 0; n--) r.u16();
        const l = [];
        for (let n = r.u16(); n > 0; n--) l.push(r.u16());
        this.kick(
          `${r.str8()} (this is ${version}, protocol ${this.proto}; the server takes ${l.map(x => (x === 65535 ? 'any' : x)).join(' to ')})`,
        );
      } else if (id === 5) {
        this.user = r.str8();
        this.uuid = r.raw(16).slice();
        this.ws.send(new Uint8Array([8]));
      } else if (id === 6) this.kick(plainText(long()));
      else if (id === 9) {
        const b = new Bytes().varint(2),
          h = [...this.uuid].map(x => x.toString(16).padStart(2, '0')).join('');
        if (this.proto >= 735) b.raw(this.uuid);
        else b.str(this.proto < 5 ? h : h.replace(/^(.{8})(.{4})(.{4})(.{4})/, '$1-$2-$3-$4-'));
        this.out(b.str(this.user).done());
        this.stage = 'play';
      } else if (id === 10) {
        const to = r.str16();
        this.ws.close();
        if (++this.redirects > 3 || !/^wss?:\/\//i.test(to))
          return this.kick('The server sent you in circles');
        this.join([to]);
      } else if (id === 255) {
        const code = r.u8(),
          s = plainText(long());
        this.kick(
          code === 9 ? "This server wants a password before you join, and these ports can't do that yet" : s,
        );
      }
    }
  }

  const BOX = new Uint8Array(256),
    T = [];
  (() => {
    let p = 1,
      q = 1;
    do {
      p = (p ^ (p << 1) ^ (p & 128 ? 283 : 0)) & 255;
      q ^= q << 1;
      q ^= q << 2;
      q ^= q << 4;
      q &= 255;
      if (q & 128) q ^= 9;
      const x =
        q ^ ((q << 1) | (q >> 7)) ^ ((q << 2) | (q >> 6)) ^ ((q << 3) | (q >> 5)) ^ ((q << 4) | (q >> 4));
      BOX[p] = x ^ 99;
    } while (p !== 1);
    BOX[0] = 99;
    for (let i = 0; i < 256; i++) T[i] = ((BOX[i] << 1) ^ (BOX[i] & 128 ? 283 : 0)) & 255;
  })();

  class AesCfb8 {
    constructor(key) {
      const k = (this.k = new Uint8Array(176));
      k.set(key.subarray(0, 16));
      for (let i = 16, c = 1; i < 176; i += 4) {
        let t = [...k.subarray(i - 4, i)];
        if (i % 16 === 0) {
          t = [BOX[t[1]] ^ c, BOX[t[2]], BOX[t[3]], BOX[t[0]]];
          c = (c << 1) ^ (c & 128 ? 283 : 0);
        }
        for (let j = 0; j < 4; j++) k[i + j] = k[i + j - 16] ^ t[j];
      }
      this.iv = key.slice(0, 16);
      this.s = new Uint8Array(16);
      this.t = new Uint8Array(16);
    }
    run(b, open) {
      const o = new Uint8Array(b.length),
        { k, iv } = this;
      let { s, t } = this;
      for (let n = 0; n < b.length; n++) {
        for (let i = 0; i < 16; i++) s[i] = iv[i] ^ k[i];
        for (let r = 1; r <= 10; r++) {
          for (let c = 0; c < 16; c += 4) {
            const a0 = s[c],
              a1 = s[(c + 5) & 15],
              a2 = s[(c + 10) & 15],
              a3 = s[(c + 15) & 15],
              g = r * 16 + c;
            if (r === 10) {
              t[c] = BOX[a0] ^ k[g];
              t[c + 1] = BOX[a1] ^ k[g + 1];
              t[c + 2] = BOX[a2] ^ k[g + 2];
              t[c + 3] = BOX[a3] ^ k[g + 3];
              continue;
            }
            t[c] = T[a0] ^ T[a1] ^ BOX[a1] ^ BOX[a2] ^ BOX[a3] ^ k[g];
            t[c + 1] = BOX[a0] ^ T[a1] ^ T[a2] ^ BOX[a2] ^ BOX[a3] ^ k[g + 1];
            t[c + 2] = BOX[a0] ^ BOX[a1] ^ T[a2] ^ T[a3] ^ BOX[a3] ^ k[g + 2];
            t[c + 3] = T[a0] ^ BOX[a0] ^ BOX[a1] ^ BOX[a2] ^ T[a3] ^ k[g + 3];
          }
          const x = s;
          s = t;
          t = x;
        }
        o[n] = b[n] ^ s[0];
        iv.copyWithin(0, 1);
        iv[15] = open ? b[n] : o[n];
      }
      return o;
    }
  }

  const SIZE = {
    0x00: 4,
    0x07: 9,
    0x0a: 1,
    0x0b: 33,
    0x0c: 9,
    0x0d: 41,
    0x0e: 11,
    0x10: 2,
    0x12: 5,
    0x13: 5,
    0x65: 1,
    0x6a: 4,
    0x6c: 2,
    0xca: 3,
    0xcd: 1,
    0xfe: 0,
  };
  function item(r) {
    if (r.i16() < 0) return;
    r.raw(3);
    const n = r.i16();
    if (n > 0) r.raw(n);
  }
  function skip(r) {
    const id = r.u8();
    if (id in SIZE) r.raw(SIZE[id]);
    else if (id === 0x03 || id === 0xcb || id === 0xff) r.wide();
    else if (id === 0x0f) {
      r.raw(10);
      item(r);
      r.raw(3);
    } else if (id === 0x66) {
      r.raw(7);
      item(r);
    } else if (id === 0x6b) {
      r.raw(2);
      item(r);
    } else if (id === 0x82) {
      r.raw(10);
      for (let i = 0; i < 4; i++) r.wide();
    } else if (id === 0xcc) {
      r.wide();
      r.raw(4);
    } else if (id === 0xfa) {
      r.wide();
      r.raw(Math.max(0, r.i16()));
    } else if (id === 0xfc) {
      r.raw(r.u16());
      r.raw(r.u16());
    } else throw new Error('packet ' + id);
  }
  const PROTO = {
    '1.4.2': 47,
    '1.4.4': 49,
    '1.4.5': 49,
    '1.4.6': 51,
    '1.4.7': 51,
    1.5: 60,
    '1.5.1': 60,
    '1.5.2': 61,
    '1.6.1': 73,
    '1.6.2': 74,
    '1.6.4': 78,
  };

  class LegacyLink extends Link {
    constructor(list) {
      super();
      this.list = list;
      this.in = new Bytes();
      this.mode = '';
      this.pending = [];
      this.open();
    }
    room() {
      return !this.ws || this.ws.room();
    }
    shut() {
      this.over = true;
      if (this.ws) this.ws.close();
    }
    kick(why) {
      this.game(new Bytes().u8(255).wide(why.slice(0, 250)).done());
      this.fail(why);
      this.shut();
    }
    game(b) {
      this.push(this.encrypt ? this.encrypt.run(b, false) : b);
    }
    ping() {
      this.mode = 'ping';
      query(this.list, i => {
        if (!i) return this.fail("Can't reach server");
        const m = i.motd.replace(/\n/g, ' ');
        const s = PROTO[version]
          ? ['\u00a71', PROTO[version], version, m, i.online, i.max].join('\0')
          : [m.replace(/\u00a7./g, ''), i.online, i.max].join('\u00a7');
        this.push(new Bytes().u8(255).wide(s).done());
        setTimeout(() => this.fail(), 200);
      });
    }
    connect(first) {
      const wait = [first];
      this.up = b => {
        if (wait) wait.push(b);
      };
      this.ws = socket(this.list, {
        open: w => {
          this.up = b => w.send(b);
          for (const b of wait) w.send(b);
        },
        data: d => {
          if (typeof d === 'string') return;
          if (this.mode === 'eagler') this.frame(d);
          else this.push(d);
        },
        close: () => this.fail(),
        fail: why => this.kick(why),
      });
    }
    send(b) {
      if (this.over || !b.length) return;
      if (this.mode === 'ping') return;
      if (!this.mode && b[0] === 0xfe) return this.ping();
      if (!this.mode) this.mode = version === '1.5.2' ? 'eagler' : 'raw';
      if (this.mode === 'raw') {
        if (this.up) this.up(b.slice());
        else this.connect(b.slice());
        return;
      }
      this.in.raw(this.decrypt ? this.decrypt.run(b, true) : b);
      this.drain();
    }
    drain() {
      for (;;) {
        const r = new Reader(this.in.b.subarray(0, this.in.n));
        if (!this.in.n) return;
        try {
          if (!this.up) {
            r.raw(2);
            r.wide();
            r.wide();
            r.raw(4);
          } else skip(r);
        } catch (e) {
          if (e instanceof Short) return;
          this.kick('Sent something the server will not understand: ' + e.message);
          return;
        }
        const p = r.b.slice(0, r.p);
        this.in.b.copyWithin(0, r.p, this.in.n);
        this.in.n -= r.p;
        if (!this.up) {
          p[1] = 69;
          this.connect(p);
          this.requestKey();
        } else if (p[0] === 0xfc) {
          this.receiveKey(p);
          return;
        } else if (p[0] === 0xcd && !this.ready) this.pending.push(p);
        else this.up(p);
      }
    }
    requestKey() {
      const n = crypto.getRandomValues(new Uint8Array(128));
      n[0] |= 128;
      n[127] |= 1;
      const der = (t, b) =>
        new Uint8Array([
          t,
          ...(b.length < 128
            ? [b.length]
            : b.length < 256
              ? [129, b.length]
              : [130, b.length >> 8, b.length & 255]),
          ...b,
        ]);
      const key = der(48, [
        ...der(48, [6, 9, 42, 134, 72, 134, 247, 13, 1, 1, 1, 5, 0]),
        ...der(3, [0, ...der(48, [...der(2, [0, ...n]), 2, 1, 1])]),
      ]);
      this.push(new Bytes().u8(0xfd).wide('-').str16(key).str16(new Uint8Array(4)).done());
    }
    receiveKey(p) {
      const r = new Reader(p);
      r.u8();
      const a = r.raw(r.u16()),
        k = a.slice(a.length - 16);
      this.push(new Uint8Array([0xfc, 0, 0, 0, 0]));
      this.decrypt = new AesCfb8(k);
      this.encrypt = new AesCfb8(k);
      const late = this.in.done();
      this.in.n = 0;
      if (late.length) {
        this.in.raw(this.decrypt.run(late, true));
        this.drain();
      }
    }
    frame(d) {
      if (d[0] === 0xfc && !this.ready) {
        this.ready = true;
        for (const p of this.pending) this.up(p);
        this.pending = [];
        return;
      }
      this.game(d);
    }
  }

  const pack = (id, f) => {
    const b = new Bytes().u8(id);
    f(b);
    return b.done();
  };
  const latin = s => Uint8Array.from(s, c => c.charCodeAt(0) & 255);
  const json = b => JSON.parse(String.fromCharCode(...b));
  function ice(d) {
    const r = new Reader(d),
      l = [];
    r.u8();
    for (let n = r.u16(); n > 0; n--) {
      const turn = r.u8() === 84,
        u = r.str16(),
        username = r.str8(),
        credential = r.str8();
      l.push(turn ? { urls: u, username, credential } : { urls: u });
    }
    return l;
  }
  function peer(servers) {
    let pc;
    try {
      pc = new RTCPeerConnection({ iceServers: servers });
    } catch (e) {
      pc = new RTCPeerConnection();
    }
    const found = [],
      all = new Promise(ok => {
        let quiet = setTimeout(ok, 3000);
        pc.onicecandidate = e => {
          if (!e.candidate) {
            clearTimeout(quiet);
            return ok();
          }
          found.push({ sdpMLineIndex: e.candidate.sdpMLineIndex, candidate: e.candidate.candidate });
        };
      });
    return {
      pc,
      candidates: async () => {
        await all;
        return latin(JSON.stringify(found));
      },
      async meet(b) {
        for (const c of json(b)) await pc.addIceCandidate(c).catch(() => {});
      },
    };
  }

  class PeerLink extends Link {
    wire(p) {
      this.pc = p.pc;
      p.pc.onconnectionstatechange = () => {
        if (p.pc.connectionState === 'failed' || p.pc.connectionState === 'closed')
          this.fail(this.state ? '' : 'Your browsers could not reach each other');
      };
    }
    channel(c) {
      this.c = c;
      c.binaryType = 'arraybuffer';
      c.bufferedAmountLowThreshold = FULL / 4;
      c.onopen = () => {
        if (this.state) return;
        this.open();
        if (this.joined) this.joined();
      };
      c.onmessage = e => this.push(new Uint8Array(e.data));
      c.onclose = () => this.fail();
      c.onbufferedamountlow = wakeAll;
    }
    room() {
      return !!this.c && this.c.bufferedAmount < FULL;
    }
    send(b) {
      if (this.c && this.c.readyState === 'open')
        for (let i = 0; i < b.length; i += CHUNK) this.c.send(b.slice(i, i + CHUNK));
    }
    shut() {
      if (this.c) this.c.close();
      if (this.pc) setTimeout(() => this.pc.close(), 3000);
      if (this.ws) this.ws.close();
    }
  }

  function dialPeer(code, relays) {
    const l = new PeerLink();
    let i = 0,
      why = '';
    const again = () => {
      if (l.state === 2) return;
      if (i >= relays.length) return l.fail(why || 'No world has that code');
      let p = null,
        step = 0,
        over = false;
      const give = s => {
        if (over) return;
        over = true;
        clearTimeout(t);
        why = s || why;
        ws.close();
        if (p) {
          p.pc.onconnectionstatechange = null;
          p.pc.close();
        }
        again();
      };
      const t = setTimeout(() => give('Timed out joining that world'), 45000);
      const ws = (l.ws = socket([relays[i++]], {
        open: w => w.send(pack(0, b => b.u8(2).u8(1).str8(code))),
        async data(d) {
          if (typeof d === 'string' || over) return;
          const r = new Reader(d),
            id = r.u8();
          try {
            if (id === 1 && !p) {
              p = peer(ice(d));
              l.wire(p);
              const c = p.pc.createDataChannel('lan');
              l.joined = () => {
                over = true;
                clearTimeout(t);
                ws.send(pack(5, b => b.str8('')));
                setTimeout(() => ws.close(), 1000);
              };
              l.channel(c);
              const o = await p.pc.createOffer();
              await p.pc.setLocalDescription(o);
              ws.send(pack(4, b => b.str8('').str16(latin(JSON.stringify({ type: o.type, sdp: o.sdp })))));
            } else if (id === 4 && p) {
              r.str8();
              await p.pc.setRemoteDescription(json(r.raw(r.u16())));
              const c = await p.candidates();
              ws.send(pack(3, b => b.str8('').str16(c)));
            } else if (id === 3 && p) {
              r.str8();
              await p.meet(r.raw(r.u16()));
            } else if (id === 255) {
              const n = r.u8(),
                s = r.str16();
              give(n === 5 || n === 4 ? '' : s);
            } else if (id === 254) {
              r.str8();
              const n = r.u8(),
                s = r.str16();
              if (n) give(s);
            } else if (id === 252) give('The relay is busy, try again in a minute');
          } catch (e) {
            give(String(e.message || e));
          }
        },
        close: () => {
          if (l.state === 0) give();
        },
        fail: () => give("Couldn't reach the relay"),
      }));
    };
    again();
    return l;
  }

  class Host extends Link {
    constructor() {
      super();
      this.kids = [];
      this.users = 1;
      this.port = 0;
    }
    connect(i) {
      if (i >= RELAYS.length) return this.fail('No relay answered');
      const mine = new Map();
      let coded = false,
        servers = [];
      this.ws = socket([RELAYS[i]], {
        open: w => w.send(pack(0, b => b.u8(1).u8(1).str8(`Minecraft ${version};1`))),
        data: async d => {
          if (typeof d === 'string') return;
          const r = new Reader(d),
            id = r.u8();
          if (id === 0) {
            r.u8();
            r.u8();
            const code = r.str8();
            if (!/^[0-9a-z]{5}$/.test(code)) {
              this.ws.close();
              return this.connect(i + 1);
            }
            coded = true;
            this.port = (i + 1) * BLOCK + parseInt(code, 36);
            hosts.set(this.port, this);
            console.log(`world is open, join code ${this.port} (or ${code})`);
            this.open();
          } else if (id === 1) servers = ice(d);
          else if (id === 2) {
            const who = r.str8(),
              p = peer(servers),
              k = new PeerLink();
            p.k = k;
            k.wire(p);
            mine.set(who, p);
            const t = setTimeout(() => {
              if (!k.c) {
                mine.delete(who);
                k.shut();
                links.delete(k.id);
              }
            }, 60000);
            p.pc.ondatachannel = e => {
              clearTimeout(t);
              k.joined = () => {
                this.kids.push(k);
                wakeAll();
              };
              k.channel(e.channel);
              if (e.channel.readyState === 'open') e.channel.onopen();
            };
          } else if (id === 4 || id === 3) {
            const who = r.str8(),
              b = r.raw(r.u16()).slice(),
              p = mine.get(who),
              say = (n, x) => this.ws.send(pack(n, o => o.str8(who).str16(x)));
            if (!p) return;
            try {
              if (id === 4) {
                await p.pc.setRemoteDescription(json(b));
                const a = await p.pc.createAnswer();
                await p.pc.setLocalDescription(a);
                say(4, latin(JSON.stringify({ type: a.type, sdp: a.sdp })));
              } else {
                await p.meet(b);
                say(3, await p.candidates());
              }
            } catch (e) {
              mine.delete(who);
              p.k.shut();
              this.ws.send(pack(254, o => o.str8(who).u8(4).str16('Could not connect')));
            }
          } else if (id === 254) {
            const who = r.str8(),
              p = mine.get(who);
            mine.delete(who);
            if (p && !p.k.c) p.k.shut();
          } else if ((id === 252 || id === 255) && !coded) {
            this.ws.close();
            this.connect(i + 1);
          }
        },
        close: () => {
          if (coded) console.log('lost the relay, new people cannot join until the world is opened again');
          else this.connect(i + 1);
        },
        fail: () => this.connect(i + 1),
      });
    }
    shut() {
      this.users--;
      setTimeout(() => {
        if (this.users > 0) return;
        hosts.delete(this.port);
        this.state = 2;
        if (this.ws) this.ws.close();
      }, 10000);
    }
  }

  return {
    setup(v, f) {
      version = v;
      wake = f;
    },
    watch(id) {
      waiting.add(id);
    },
    dial(host, port) {
      host = host.trim();
      const n = /^\d{8,9}$/.test(host) ? +host : port > 65535 ? port : 0;
      if (n >= BLOCK && n < BLOCK * (RELAYS.length + 1))
        return dialPeer((n % BLOCK).toString(36).padStart(5, '0'), [RELAYS[Math.floor(n / BLOCK) - 1]]).id;
      if (/^[0-9a-z]{5}$/i.test(host)) return dialPeer(host.toLowerCase(), RELAYS).id;
      return (
        minorVersion() >= 7 ? new EaglerLink(serverUrls(host, port)) : new LegacyLink(serverUrls(host, port))
      ).id;
    },
    listen(port) {
      if (port) {
        const h = hosts.get(port);
        if (!h) return 0;
        h.users++;
        return h.id;
      }
      const h = new Host();
      h.connect(0);
      return h.id;
    },
    state(id) {
      const l = links.get(id);
      return l ? l.state : 2;
    },
    why(id) {
      const l = links.get(id);
      return (l && l.why) || 'Connection closed';
    },
    port(id) {
      const l = links.get(id);
      return l ? l.port | 0 : 0;
    },
    waiting(id) {
      const l = links.get(id);
      return l ? l.kids.length : 0;
    },
    accept(id) {
      const l = links.get(id),
        k = l && l.kids.shift();
      return k ? k.id : 0;
    },
    avail(id) {
      const l = links.get(id);
      return l ? l.have : 0;
    },
    room(id) {
      const l = links.get(id);
      return !!l && l.state === 1 && l.room();
    },
    read(id, a, n) {
      const l = links.get(id);
      return l ? l.take(a, n) : 0;
    },
    write(id, a, n) {
      const l = links.get(id);
      if (l && l.state === 1) l.send(MEM.u8().slice(a, a + n));
    },
    close(id) {
      const l = links.get(id);
      if (!l) return;
      if (!(l instanceof Host)) {
        links.delete(id);
        l.state = 2;
      }
      l.shut();
      wakeAll();
    },
    random() {
      return crypto.getRandomValues(new Int32Array(1))[0];
    },
    AesCfb8,
    RELAYS,
  };
})();
