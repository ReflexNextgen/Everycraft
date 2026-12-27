const RealWeakRef = WeakRef;
window.WeakRef = function (v) {
  return v == null ? { deref: () => null } : new RealWeakRef(v);
};

const RT = (() => {
  const canvas = document.getElementById('game');
  const dec = new TextDecoder();

  const assets = new Map();
  function bytes(s) {
    const r = new Uint8Array(Math.floor((s.length * 7) / 8));
    let hold = 0,
      bits = 0,
      o = 0;
    for (let i = 0; i < s.length; i++) {
      hold = ((hold << 7) | (s.charCodeAt(i) & 127)) & 32767;
      if ((bits += 7) >= 8) r[o++] = hold >> (bits -= 8);
    }
    return r;
  }
  const gunzip = async s =>
    new Response(new Blob([bytes(s)]).stream().pipeThrough(new DecompressionStream('gzip'))).arrayBuffer();
  async function unpack(b64) {
    const bin = await gunzip(b64);
    const d = new DataView(bin);
    let p = 4;
    for (let n = d.getInt32(0); n > 0; n--) {
      const kl = d.getInt32(p),
        vl = d.getInt32(p + 4);
      p += 8;
      const k = dec.decode(new Uint8Array(bin, p, kl));
      p += kl;
      assets.set(k, new Uint8Array(bin, p, vl));
      const f = '/jar/' + k;
      fs.mkdirs(split(f)[0], true);
      fs.make(f, false, assets.get(k), 1, true);
      p += vl;
    }
  }

  const nodes = new Map([['/', { dir: true, kids: new Set(), t: 0 }]]);
  const dirty = new Set();
  let db = null;
  const split = p => {
    const i = p.lastIndexOf('/');
    return [p.slice(0, i) || '/', p.slice(i + 1)];
  };
  const fs = {
    kind(p) {
      const n = nodes.get(p);
      return !n ? 0 : n.dir ? 1 : 2;
    },
    list(p) {
      const n = nodes.get(p);
      return n && n.dir ? [...n.kids] : null;
    },
    make(p, dir, data, t, quiet) {
      if (nodes.has(p)) return false;
      const [par, name] = split(p),
        q = nodes.get(par);
      if (!q || !q.dir) return false;
      q.kids.add(name);
      nodes.set(
        p,
        dir
          ? { dir, kids: new Set(), t: t || Date.now(), quiet }
          : { b: data || new Uint8Array(0), n: data ? data.length : 0, t: t || Date.now(), quiet },
      );
      if (!quiet) dirty.add(p);
      return true;
    },
    mkdirs(p, quiet) {
      if (p === '/' || nodes.has(p)) return;
      fs.mkdirs(split(p)[0], quiet);
      fs.make(p, true, null, 0, quiet);
    },
    remove(p) {
      const n = nodes.get(p);
      if (!n || (n.dir && n.kids.size)) return false;
      const [par, name] = split(p);
      nodes.get(par).kids.delete(name);
      nodes.delete(p);
      dirty.add(p);
      return true;
    },
    move(a, b) {
      const n = nodes.get(a);
      if (!n || nodes.has(b)) return false;
      const [par, name] = split(b),
        q = nodes.get(par);
      if (!q || !q.dir) return false;
      nodes.set(b, n);
      q.kids.add(name);
      dirty.add(b);
      if (n.dir) {
        const kids = [...n.kids];
        n.kids = new Set();
        for (const k of kids) {
          n.kids.add(k);
          const c = nodes.get(a + '/' + k);
          n.kids.delete(k);
          shift(a + '/' + k, b + '/' + k, c);
        }
      }
      nodes.delete(a);
      dirty.add(a);
      const [op, on] = split(a);
      nodes.get(op).kids.delete(on);
      return true;
    },
    size(p) {
      const n = nodes.get(p);
      return n && !n.dir ? n.n : 0;
    },
    time(p) {
      const n = nodes.get(p);
      return n ? n.t : 0;
    },
    setTime(p, t) {
      const n = nodes.get(p);
      if (n) n.t = t;
    },
    read(p, pos, a, len) {
      const n = nodes.get(p);
      if (!n || pos >= n.n) return -1;
      len = Math.min(len, n.n - pos);
      MEM.u8().set(n.b.subarray(pos, pos + len), a);
      return len;
    },
    write(p, pos, a, len) {
      const n = nodes.get(p);
      if (!n) return;
      grow(n, pos + len);
      n.b.set(MEM.u8().subarray(a, a + len), pos);
      n.n = Math.max(n.n, pos + len);
      n.t = Date.now();
      if (!n.quiet) dirty.add(p);
    },
    resize(p, size) {
      const n = nodes.get(p);
      if (!n) return;
      grow(n, size);
      if (size < n.n) n.b.fill(0, size, n.n);
      n.n = size;
      if (!n.quiet) dirty.add(p);
    },
  };
  function shift(a, b, n) {
    nodes.set(b, n);
    nodes.get(split(b)[0]).kids.add(split(b)[1]);
    dirty.add(b);
    if (n.dir) {
      const kids = [...n.kids];
      n.kids = new Set();
      for (const k of kids) shift(a + '/' + k, b + '/' + k, nodes.get(a + '/' + k));
    }
    nodes.delete(a);
    dirty.add(a);
  }
  function grow(n, size) {
    if (size <= n.b.length) return;
    const c = new Uint8Array(Math.max(size, n.b.length * 2, 256));
    c.set(n.b.subarray(0, n.n));
    n.b = c;
  }

  const wait = r =>
    new Promise((ok, no) => {
      r.onsuccess = () => ok(r.result);
      r.onerror = () => no(r.error);
    });
  async function openDb(name) {
    try {
      const r = indexedDB.open('versports-' + name, 1);
      r.onupgradeneeded = () => r.result.createObjectStore('files');
      db = await wait(r);
      const s = db.transaction('files').objectStore('files');
      const [keys, vals] = await Promise.all([wait(s.getAllKeys()), wait(s.getAll())]);
      keys
        .map((k, i) => [k, vals[i]])
        .sort((a, b) => a[0].length - b[0].length)
        .forEach(([k, v]) => {
          fs.mkdirs(split(k)[0], true);
          if (nodes.has(k)) nodes.get(k).quiet = false;
          else fs.make(k, v.dir, v.b, v.t, true);
        });
      for (const [k] of keys.map(k => [k])) {
        const n = nodes.get(k);
        if (n) n.quiet = false;
      }
    } catch (e) {
      console.warn('saves will not be kept', e);
      db = null;
    }
  }
  function download(p, n) {
    const l = document.createElement('a');
    l.download = split(p)[1];
    l.href = URL.createObjectURL(new Blob([n.b.slice(0, n.n)], { type: 'image/png' }));
    l.click();
    setTimeout(() => URL.revokeObjectURL(l.href), 10000);
  }
  function flush() {
    if (!db || !dirty.size) {
      dirty.clear();
      return Promise.resolve();
    }
    const t = db.transaction('files', 'readwrite'),
      s = t.objectStore('files');
    for (const p of dirty) {
      const n = nodes.get(p);
      if (n && !n.dir && n.n && !n.sent && /\/screenshots\/[^/]+\.png$/.test(p)) {
        n.sent = true;
        download(p, n);
      }
      if (!n) s.delete(p);
      else if (n.dir) s.put({ dir: true, t: n.t }, p);
      else s.put({ b: n.b.slice(0, n.n), t: n.t }, p);
    }
    dirty.clear();
    return new Promise(ok => {
      t.oncomplete = t.onerror = t.onabort = ok;
    });
  }

  const KEYS = {
    Escape: 1,
    Digit1: 2,
    Digit2: 3,
    Digit3: 4,
    Digit4: 5,
    Digit5: 6,
    Digit6: 7,
    Digit7: 8,
    Digit8: 9,
    Digit9: 10,
    Digit0: 11,
    Minus: 12,
    Equal: 13,
    Backspace: 14,
    Tab: 15,
    KeyQ: 16,
    KeyW: 17,
    KeyE: 18,
    KeyR: 19,
    KeyT: 20,
    KeyY: 21,
    KeyU: 22,
    KeyI: 23,
    KeyO: 24,
    KeyP: 25,
    BracketLeft: 26,
    BracketRight: 27,
    Enter: 28,
    ControlLeft: 29,
    KeyA: 30,
    KeyS: 31,
    KeyD: 32,
    KeyF: 33,
    KeyG: 34,
    KeyH: 35,
    KeyJ: 36,
    KeyK: 37,
    KeyL: 38,
    Semicolon: 39,
    Quote: 40,
    Backquote: 41,
    ShiftLeft: 42,
    Backslash: 43,
    KeyZ: 44,
    KeyX: 45,
    KeyC: 46,
    KeyV: 47,
    KeyB: 48,
    KeyN: 49,
    KeyM: 50,
    Comma: 51,
    Period: 52,
    Slash: 53,
    ShiftRight: 54,
    NumpadMultiply: 55,
    AltLeft: 56,
    Space: 57,
    CapsLock: 58,
    F1: 59,
    F2: 60,
    F3: 61,
    F4: 62,
    F5: 63,
    F6: 64,
    F7: 65,
    F8: 66,
    F9: 67,
    F10: 68,
    NumLock: 69,
    ScrollLock: 70,
    Numpad7: 71,
    Numpad8: 72,
    Numpad9: 73,
    NumpadSubtract: 74,
    Numpad4: 75,
    Numpad5: 76,
    Numpad6: 77,
    NumpadAdd: 78,
    Numpad1: 79,
    Numpad2: 80,
    Numpad3: 81,
    Numpad0: 82,
    NumpadDecimal: 83,
    F11: 87,
    F12: 88,
    NumpadEnter: 156,
    ControlRight: 157,
    NumpadDivide: 181,
    AltRight: 184,
    Pause: 197,
    Home: 199,
    ArrowUp: 200,
    PageUp: 201,
    ArrowLeft: 203,
    ArrowRight: 205,
    End: 207,
    ArrowDown: 208,
    PageDown: 209,
    Insert: 210,
    Delete: 211,
  };
  const CH = { Enter: 13, Backspace: 8, Tab: 9, Escape: 27 };
  const kq = [],
    mq = [],
    down = new Set(),
    btn = new Set();
  let sx = 0,
    sy = 0,
    wheel = 0,
    ke = null,
    me = null,
    grabbed = false,
    locked = false,
    dx = 0,
    dy = 0,
    mx = 0,
    my = 0,
    clip = '',
    repeat = false;
  const input = {
    keyNext() {
      ke = kq.shift();
      return !!ke;
    },
    key: () => (ke ? ke[0] : 0),
    keyDown: () => !!ke && ke[1],
    keyChar: () => (ke ? ke[2] : 0),
    isKey: k => down.has(k),
    repeat(v) {
      repeat = v;
    },
    mouseNext() {
      me = mq.shift();
      return !!me;
    },
    mouseBtn: () => (me ? me.b : -1),
    mouseDown: () => !!me && me.d,
    mouseWheel: () => (me ? me.w : 0),
    mouseEX: () => (me ? me.x : 0),
    mouseEY: () => (me ? me.y : 0),
    isBtn: b => btn.has(b),
    x: () => mx,
    y: () => my,
    dx() {
      const v = Math.trunc(dx);
      dx -= v;
      return v;
    },
    dwheel() {
      const v = wheel;
      wheel = 0;
      return v;
    },
    dy() {
      const v = Math.trunc(dy);
      dy -= v;
      return v;
    },
    screenX: () => Math.round(sx),
    screenY: () => Math.round(sy),
    warp(x, y) {
      sx = x;
      sy = y;
    },
    grab(v) {
      grabbed = v;
      dx = dy = 0;
      if (v) lock();
      else if (locked) document.exitPointerLock();
    },
    clipboard: () => clip,
    copy(s) {
      clip = s;
    },
  };
  function lock() {
    if (locked || !canvas.requestPointerLock) return;
    const r = canvas.requestPointerLock();
    if (r && r.catch) r.catch(() => {});
  }
  function tap(k, c) {
    kq.push([k, true, c], [k, false, 0]);
  }
  function listen() {
    addEventListener('keydown', e => {
      if ((e.ctrlKey || e.metaKey) && e.code === 'KeyV') return;
      const k = KEYS[e.code] || 0;
      if ((e.code !== 'F12' && e.code !== 'F5') || grabbed) e.preventDefault();
      if (e.repeat && !repeat) return;
      if (k) down.add(k);
      kq.push([k, true, e.key.length === 1 ? e.key.charCodeAt(0) : CH[e.key] || 0]);
    });
    addEventListener('keyup', e => {
      const k = KEYS[e.code] || 0;
      down.delete(k);
      kq.push([k, false, 0]);
    });
    addEventListener('paste', e => {
      clip = e.clipboardData.getData('text');
      tap(47, 22);
    });
    addEventListener('blur', () => {
      for (const k of down) kq.push([k, false, 0]);
      down.clear();
      btn.clear();
    });
    const at = e => {
      const r = canvas.getBoundingClientRect(),
        s = canvas.width / r.width;
      if (locked) {
        sx += e.movementX;
        sy += e.movementY;
        dx += e.movementX;
        dy -= e.movementY;
        return;
      }
      const nx = Math.floor((e.clientX - r.left) * s),
        ny = canvas.height - 1 - Math.floor((e.clientY - r.top) * s);
      dx += nx - mx;
      dy += ny - my;
      mx = nx;
      my = ny;
      sx = nx;
      sy = canvas.height - 1 - ny;
    };
    const push = (b, d, w) => mq.push({ b, d, w, x: mx, y: my });
    const B = [0, 2, 1, 3, 4];
    addEventListener('mousemove', e => {
      at(e);
      push(-1, false, 0);
    });
    canvas.addEventListener('mousedown', e => {
      e.preventDefault();
      if (audio.ctx.state === 'suspended') audio.ctx.resume();
      if (grabbed && !locked) {
        lock();
        return;
      }
      at(e);
      btn.add(B[e.button]);
      push(B[e.button], true, 0);
    });
    addEventListener('mouseup', e => {
      if (!btn.delete(B[e.button])) return;
      push(B[e.button], false, 0);
    });
    canvas.addEventListener(
      'wheel',
      e => {
        e.preventDefault();
        wheel += e.deltaY < 0 ? 120 : -120;
        push(-1, false, e.deltaY < 0 ? 120 : -120);
      },
      { passive: false },
    );
    addEventListener('contextmenu', e => e.preventDefault());
    document.addEventListener('pointerlockchange', () => {
      const was = locked;
      locked = document.pointerLockElement === canvas;
      if (was && !locked && grabbed) tap(1, 27);
    });
  }

  const audio = {
    ctx: null,
    out: null,
    buf: new Map(),
    src: new Map(),
    l: [0, 0, 0],
    start(id, get, loop, x, y, z, att, dist) {
      audio.stop(id);
      const s = {
        id,
        loop,
        pos: [x, y, z],
        att,
        dist,
        vol: 1,
        pitch: 1,
        gain: audio.ctx.createGain(),
        pan: audio.ctx.createPanner(),
        live: false,
        dead: false,
        get,
      };
      s.pan.panningModel = 'equalpower';
      s.pan.distanceModel = 'linear';
      s.pan.refDistance = 0;
      s.pan.maxDistance = Math.max(dist, 0.01);
      s.pan.rolloffFactor = att === 0 ? 0 : 1;
      s.pan.positionX.value = x;
      s.pan.positionY.value = y;
      s.pan.positionZ.value = z;
      if (att === 0) s.gain.connect(audio.out);
      else {
        s.gain.connect(s.pan);
        s.pan.connect(audio.out);
      }
      audio.src.set(id, s);
    },
    play(id) {
      const s = audio.src.get(id);
      if (!s) return;
      if (s.live) {
        if (s.node) s.node.playbackRate.value = s.pitch;
        return;
      }
      s.live = true;
      s.get()
        .then(b => {
          if (s.dead) return;
          const n = (s.node = audio.ctx.createBufferSource());
          n.buffer = b;
          n.loop = s.loop;
          n.playbackRate.value = s.pitch;
          n.connect(s.gain);
          n.onended = () => {
            s.live = false;
            audio.drop(s);
          };
          n.start();
        })
        .catch(() => {
          s.live = false;
        });
    },
    drop(s) {
      s.dead = true;
      s.gain.disconnect();
      s.pan.disconnect();
      if (audio.src.get(s.id) === s) audio.src.delete(s.id);
    },
    stop(id) {
      const s = audio.src.get(id);
      if (!s) return;
      if (s.node) {
        s.node.onended = null;
        s.node.stop();
      }
      s.live = false;
      audio.drop(s);
    },
    playing(id) {
      const s = audio.src.get(id);
      return !!s && s.live;
    },
    next: 0,
    master(v) {
      audio.out.gain.value = v;
    },
    known: p => audio.buf.has(p),
    give(p, a, n) {
      const b = audio.ctx.decodeAudioData(MEM.u8().slice(a, a + n).buffer);
      b.catch(() => {});
      audio.buf.set(p, b);
    },
    queued: () => Math.max(0, audio.next - audio.ctx.currentTime),
    pcm(a, len, rate, ch, big) {
      const d = new DataView(MEM.u8().buffer, a, len),
        n = len / 2 / ch,
        b = audio.ctx.createBuffer(ch, n, rate);
      for (let c = 0; c < ch; c++) {
        const o = b.getChannelData(c);
        for (let i = 0; i < n; i++) o[i] = d.getInt16((i * ch + c) * 2, !big) / 32768;
      }
      const s = audio.ctx.createBufferSource();
      s.buffer = b;
      s.connect(audio.out);
      audio.next = Math.max(audio.next, audio.ctx.currentTime + 0.02);
      s.start(audio.next);
      audio.next += n / rate;
    },
    pause(id) {
      const s = audio.src.get(id);
      if (s && s.node) s.node.playbackRate.value = 0;
    },
    move(id, x, y, z) {
      const s = audio.src.get(id);
      if (s) {
        s.pan.positionX.value = x;
        s.pan.positionY.value = y;
        s.pan.positionZ.value = z;
      }
    },
    looping(id, v) {
      const s = audio.src.get(id);
      if (s) {
        s.loop = v;
        if (s.node) s.node.loop = v;
      }
    },
    volume(id, v) {
      const s = audio.src.get(id);
      if (s) s.gain.gain.value = v;
    },
    pitch(id, v) {
      const s = audio.src.get(id);
      if (s) {
        s.pitch = v;
        if (s.node) s.node.playbackRate.value = v;
      }
    },
    listener(x, y, z) {
      const l = audio.ctx.listener;
      if (l.positionX) {
        l.positionX.value = x;
        l.positionY.value = y;
        l.positionZ.value = z;
      } else l.setPosition(x, y, z);
    },
    orient(a, b, c, d, e, f) {
      const l = audio.ctx.listener;
      if (l.forwardX) {
        l.forwardX.value = a;
        l.forwardY.value = b;
        l.forwardZ.value = c;
        l.upX.value = d;
        l.upY.value = e;
        l.upZ.value = f;
      } else l.setOrientation(a, b, c, d, e, f);
    },
    create(id, path, loop, x, y, z, att, dist) {
      audio.start(
        id,
        () => {
          let b = audio.buf.get(path);
          if (!b) {
            const n = nodes.get(path);
            if (!n) return Promise.reject();
            audio.buf.set(path, (b = audio.ctx.decodeAudioData(n.b.slice(0, n.n).buffer)));
          }
          return b;
        },
        loop,
        x,
        y,
        z,
        att,
        dist,
      );
    },
  };

  const al = {
    n: 1,
    bufs: new Map(),
    srcs: new Map(),
    genBuffer() {
      const id = al.n++;
      al.bufs.set(id, { b: null, size: 0 });
      return id;
    },
    deleteBuffer(id) {
      al.bufs.delete(id);
    },
    isBuffer: id => (al.bufs.has(id) ? 1 : 0),
    bufferData(id, fmt, a, len, rate) {
      const x = al.bufs.get(id);
      if (!x) return;
      const ch = fmt === 4354 || fmt === 4355 ? 2 : 1,
        wide = fmt === 4353 || fmt === 4355,
        n = Math.floor(len / ch / (wide ? 2 : 1));
      x.size = len;
      if (!n) {
        x.b = null;
        return;
      }
      const d = new DataView(MEM.u8().buffer, a, len),
        b = (x.b = audio.ctx.createBuffer(ch, n, Math.min(96000, Math.max(8000, rate))));
      for (let c = 0; c < ch; c++) {
        const o = b.getChannelData(c);
        for (let i = 0; i < n; i++)
          o[i] = wide ? d.getInt16((i * ch + c) * 2, true) / 32768 : d.getUint8(i * ch + c) / 128 - 1;
      }
    },
    genSource() {
      const id = al.n++,
        s = {
          gain: audio.ctx.createGain(),
          pan: audio.ctx.createPanner(),
          rel: false,
          model: 53251,
          loop: false,
          pitch: 1,
          state: 4113,
          queue: [],
          buf: 0,
          next: 0,
          off: 0,
          on: false,
        };
      s.pan.panningModel = 'equalpower';
      s.pan.distanceModel = 'linear';
      s.pan.refDistance = 0;
      s.pan.maxDistance = 1e9;
      s.pan.rolloffFactor = 1;
      al.srcs.set(id, s);
      al.wire(s);
      return id;
    },
    wire(s) {
      s.gain.disconnect();
      s.pan.disconnect();
      if (s.rel || !s.model) s.gain.connect(audio.out);
      else {
        s.gain.connect(s.pan);
        s.pan.connect(audio.out);
      }
    },
    deleteSource(id) {
      const s = al.srcs.get(id);
      if (!s) return;
      al.cut(s);
      s.gain.disconnect();
      s.pan.disconnect();
      al.srcs.delete(id);
    },
    cut(s) {
      for (const q of s.queue)
        if (q.node) {
          q.node.onended = null;
          try {
            q.node.stop();
          } catch (e) {}
          q.node = null;
        }
    },
    sourcef(id, p, v) {
      const s = al.srcs.get(id);
      if (!s) return;
      if (p === 4106) s.gain.gain.value = v;
      else if (p === 4099) {
        s.pitch = v;
        for (const q of s.queue) if (q.node) q.node.playbackRate.value = v;
      } else if (p === 4131) s.pan.maxDistance = Math.max(v, 0.01);
      else if (p === 4129) s.pan.rolloffFactor = Math.min(1, Math.max(0, v));
      else if (p === 4128) s.pan.refDistance = v;
    },
    source3f(id, p, x, y, z) {
      const s = al.srcs.get(id);
      if (s && p === 4100) {
        s.pan.positionX.value = x;
        s.pan.positionY.value = y;
        s.pan.positionZ.value = z;
      }
    },
    sourcei(id, p, v) {
      const s = al.srcs.get(id);
      if (!s) return;
      if (p === 514) {
        s.rel = !!v;
        al.wire(s);
      } else if (p === 53248) {
        s.model = v;
        al.wire(s);
      } else if (p === 4103) {
        s.loop = !!v;
        for (const q of s.queue) if (q.node && s.buf) q.node.loop = s.loop;
      } else if (p === 4105) {
        al.cut(s);
        s.buf = v;
        s.queue = v ? [{ id: v, node: null, end: 0 }] : [];
        s.off = 0;
      }
    },
    schedule(s) {
      const now = audio.ctx.currentTime;
      if (s.next < now) s.next = now;
      for (const q of s.queue) {
        if (q.node || q.done) continue;
        const b = al.bufs.get(q.id);
        if (!b || !b.b) {
          q.done = true;
          continue;
        }
        const n = (q.node = audio.ctx.createBufferSource());
        n.buffer = b.b;
        n.playbackRate.value = s.pitch;
        n.loop = !!s.buf && s.loop;
        n.connect(s.gain);
        q.at = s.next;
        n.start(s.next, s.off);
        s.next += (b.b.duration - s.off) / Math.max(s.pitch, 0.01);
        s.off = 0;
        n.onended = () => {
          q.node = null;
          q.done = true;
          if (s.state === 4114 && s.queue.every(x => x.done)) s.state = 4116;
        };
      }
      if (s.state === 4114 && s.queue.every(x => x.done)) s.state = 4116;
    },
    play(id) {
      const s = al.srcs.get(id);
      if (!s) return;
      if (s.state === 4114) {
        al.cut(s);
        s.off = 0;
      }
      if (s.state !== 4115) for (const q of s.queue) q.done = false;
      s.next = 0;
      s.state = 4114;
      al.schedule(s);
    },
    pause(id) {
      const s = al.srcs.get(id);
      if (!s || s.state !== 4114) return;
      const q = s.queue.find(x => !x.done),
        b = q && al.bufs.get(q.id);
      if (b && b.b) s.off = Math.max(0, (audio.ctx.currentTime - q.at) * s.pitch) % b.b.duration;
      al.cut(s);
      s.state = 4115;
    },
    stop(id) {
      const s = al.srcs.get(id);
      if (!s) return;
      al.cut(s);
      for (const q of s.queue) q.done = true;
      s.off = 0;
      s.state = 4116;
    },
    queue(id, b) {
      const s = al.srcs.get(id);
      if (!s) return;
      s.queue.push({ id: b, node: null });
      if (s.state === 4114) al.schedule(s);
    },
    unqueue(id) {
      const s = al.srcs.get(id);
      if (!s || !s.queue.length || !s.queue[0].done) return 0;
      return s.queue.shift().id;
    },
    geti(id, p) {
      const s = al.srcs.get(id);
      return !s
        ? 0
        : p === 4112
          ? s.state
          : p === 4117
            ? s.queue.length
            : p === 4118
              ? s.queue.filter(q => q.done).length
              : p === 4105
                ? s.buf
                : 0;
    },
    bufi(id, p) {
      const x = al.bufs.get(id),
        b = x && x.b;
      return !b
        ? 0
        : p === 8193
          ? b.sampleRate
          : p === 8194
            ? 16
            : p === 8195
              ? b.numberOfChannels
              : p === 8196
                ? x.size
                : 0;
    },
  };

  const ogg = {
    n: 1,
    all: new Map(),
    open: new WebAssembly.Suspending(async (a, len) => {
      try {
        const b = await audio.ctx.decodeAudioData(MEM.u8().slice(a, a + len).buffer);
        ogg.all.set(ogg.n, b);
        return ogg.n++;
      } catch (e) {
        return 0;
      }
    }),
    rate: id => ogg.all.get(id).sampleRate,
    chans: id => Math.min(2, ogg.all.get(id).numberOfChannels),
    size: id => ogg.all.get(id).length,
    read(id, ch, from, n, a) {
      MEM.f32().set(
        ogg.all
          .get(id)
          .getChannelData(ch)
          .subarray(from, from + n),
        a >> 2,
      );
    },
    close(id) {
      ogg.all.delete(id);
    },
  };

  const ticks = new Map();
  let clock = null,
    tick = 0;
  function later(f, ms) {
    if (!document.hidden) return setTimeout(f, ms);
    if (!clock) {
      clock = new Worker(
        URL.createObjectURL(
          new Blob(['onmessage = e => setTimeout(() => postMessage(e.data[0]), e.data[1])']),
        ),
      );
      clock.onmessage = e => {
        const f = ticks.get(e.data);
        ticks.delete(e.data);
        if (f) f();
      };
    }
    ticks.set(--tick, f);
    clock.postMessage([tick, ms]);
    return tick;
  }
  const drop = t => (t < 0 ? ticks.delete(t) : clearTimeout(t));

  const OPTIONS = '/home/.minecraft/options.txt';
  const DEFAULTS = [
    'viewDistance:1',
    'renderDistance:8',
    'fancyGraphics:false',
    'graphicsMode:0',
    'renderClouds:fast',
    'particles:1',
    'entityShadows:false',
    '',
  ].join('\n');
  const fixed = +new URLSearchParams(location.search).get('scale') || 0;
  let scale = fixed ? Math.min(1, Math.max(0.25, fixed)) : 1,
    began = 0,
    frames = 0,
    late = 0;
  function pace(ready) {
    if (fixed || !locked || document.hidden) {
      frames = 0;
      return;
    }
    if (!frames++) {
      began = performance.now();
      late = 0;
    }
    if (!ready) late++;
    if (frames < 91) return;
    const fps = 90000 / (performance.now() - began);
    frames = 0;
    if (fps > 54 || late < 45 || scale <= 0.5) return;
    scale = Math.max(0.5, scale * Math.max(0.75, Math.sqrt(fps / 60)));
    size();
  }
  function size() {
    const r = (window.devicePixelRatio || 1) * scale;
    canvas.width = Math.max(1, Math.round(innerWidth * r));
    canvas.height = Math.max(1, Math.round(innerHeight * r));
  }

  const log = document.getElementById('log');
  function fail(t) {
    console.error(t);
    log.style.display = 'block';
    log.textContent += t + '\n';
    if (locked) document.exitPointerLock();
  }

  let version = '',
    beat = 0;
  const state = { frames: 0 };
  return {
    fs,
    input,
    audio,
    al,
    canvas,
    assets,
    fail,
    flush,
    state,
    width: () => canvas.width,
    height: () => canvas.height,
    assetSize(p) {
      const a = assets.get(p);
      return a ? a.length : -1;
    },
    assetRead(p, pos, a, len) {
      MEM.u8().set(assets.get(p).subarray(pos, pos + len), a);
    },
    async run(bytes) {
      if (!WebAssembly.Suspending) throw new Error('This needs Chrome or Edge 137 or newer');
      let start;
      const parked = new Map(),
        turns = [],
        chan = new MessageChannel();
      chan.port1.onmessage = () => {
        const f = turns.shift();
        if (f) f();
      };
      NET.setup(version, id => {
        const f = parked.get(id);
        if (f) f();
      });
      const g = await TeaVM.wasmGC.load(bytes, {
        installImports(o) {
          MEM.use(o.env.memory);
          if (location.hash === '#trace') {
            const old = o.teavm.takeStackTrace;
            Error.stackTraceLimit = 40;
            o.teavm.takeStackTrace = n => {
              console.log(
                'TRACE ' +
                  new Error().stack
                    .split('\n')
                    .slice(2)
                    .map(l => l.replace(/^\s*at /, '').replace(/ \(.*/, ''))
                    .join(' < '),
              );
              return old(n);
            };
          }
          o.gl = GLX;
          o.input = input;
          o.audio = audio;
          o.al = al;
          o.ogg = ogg;
          o.sys = {
            width: () => canvas.width,
            height: () => canvas.height,
            visible: () => (document.hidden ? 0 : 1),
            frame: new WebAssembly.Suspending(
              () =>
                new Promise(ok => {
                  state.frames++;
                  GLX.present();
                  const ready = GLX.caughtUp();
                  pace(ready);
                  const go = () => {
                    beat = performance.now();
                    ok();
                  };
                  if (document.hidden) later(go, 50);
                  else if (ready && performance.now() - beat > 16) {
                    turns.push(go);
                    chan.port2.postMessage(0);
                  } else requestAnimationFrame(go);
                }),
            ),
            sleep: new WebAssembly.Suspending(
              ms =>
                new Promise(ok => {
                  if (ms > 0) later(ok, ms);
                  else {
                    turns.push(ok);
                    chan.port2.postMessage(0);
                  }
                }),
            ),
            park: new WebAssembly.Suspending(
              (id, ms) =>
                new Promise(ok => {
                  const t =
                    ms > 0
                      ? later(() => {
                          parked.delete(id);
                          ok();
                        }, ms)
                      : 0;
                  if (location.hash === '#trace') (state.parked ||= {})[id] = new Error().stack;
                  parked.set(id, () => {
                    drop(t);
                    parked.delete(id);
                    ok();
                  });
                }),
            ),
            unpark: id => {
              const f = parked.get(id);
              if (f) f();
            },
            thread: id => {
              setTimeout(() => start(id).catch(e => fail(e.stack || e)), 0);
            },
          };
        },
      });
      const e = g.instance.exports;
      start = WebAssembly.promising(e.porter_thread);
      await WebAssembly.promising(e.porter_main)();
    },
    version: () => version,
    name() {
      let n = new URLSearchParams(location.search).get('name') || '';
      try {
        n = n || localStorage.getItem('versports-name') || '';
      } catch (e) {}
      n = n.replace(/\W/g, '').slice(0, 16);
      if (n.length < 3) n = 'Player' + Math.floor(Math.random() * 100000);
      try {
        localStorage.setItem('versports-name', n);
      } catch (e) {}
      return n;
    },
    async start(version) {
      const grab = id => {
        const e = document.getElementById(id),
          t = e.textContent;
        e.remove();
        return t;
      };
      try {
        await this.boot({ version }, grab('pack'));
        await this.run(new Uint8Array(await gunzip(grab('wasm'))));
      } catch (e) {
        fail(e.stack || e);
      }
    },
    async boot(cfg, pack) {
      version = cfg.version;
      size();
      addEventListener('resize', size);
      audio.ctx = new (window.AudioContext || window.webkitAudioContext)();
      audio.out = audio.ctx.createGain();
      audio.out.connect(audio.ctx.destination);
      GLX.init(canvas);
      await unpack(pack);
      fs.mkdirs('/home/.minecraft/resources', true);
      fs.mkdirs('/tmp', true);
      for (const [k, v] of assets) {
        if (!k.startsWith('assets-dir/')) continue;
        const p = '/home/.minecraft/assets/' + k.slice(11);
        fs.mkdirs(split(p)[0], true);
        fs.make(p, false, v, 1, true);
      }
      for (const [k, v] of assets) {
        if (!k.startsWith('resources/')) continue;
        const p = '/home/.minecraft/' + k;
        fs.mkdirs(split(p)[0], true);
        fs.make(p, false, v, 1, true);
      }
      await openDb(cfg.version);
      if (!nodes.has(OPTIONS)) fs.make(OPTIONS, false, new TextEncoder().encode(DEFAULTS));
      setInterval(flush, 3000);
      document.addEventListener('visibilitychange', () => {
        if (document.hidden) flush();
      });
      addEventListener('pagehide', flush);
      listen();
    },
  };
})();
