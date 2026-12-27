const MEM = (() => {
  let m = null,
    u8 = new Uint8Array(0),
    f32 = null;
  const fresh = () => {
    if (!u8.byteLength) {
      u8 = new Uint8Array(m.buffer);
      f32 = new Float32Array(m.buffer);
    }
  };
  return {
    use(x) {
      m = x;
    },
    u8() {
      fresh();
      return u8;
    },
    f32() {
      fresh();
      return f32;
    },
  };
})();

const GLX = (() => {
  let gl,
    compiling = null,
    nextId = 1;
  const lists = new Map(),
    textures = new Map();
  const on = new Set();
  const stats = { draws: 0, frames: 0 };

  const ident = () => new Float32Array([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]);
  const stack = () => ({ s: [ident()], i: 0, v: 1 });
  const mv = stack(),
    proj = stack(),
    texm = [stack(), stack(), stack(), stack(), stack(), stack(), stack(), stack()];
  let cur = mv,
    matMode = 5888,
    unit = 0,
    cunit = 0;
  const tmp = new Float32Array(16);

  const bound = new Array(8).fill(0),
    texOn = new Array(8).fill(false);
  const vp = [0, 0, 1, 1];
  const gen = { on: 0, eye: 0, p: new Float32Array(16), v: 1 };
  const envNew = () => ({
    mode: 8448,
    cr: 8448,
    ca: 8448,
    sr: [5890, 34168, 34166],
    sa: [5890, 34168, 34166],
    or: [768, 768, 770],
    oa: [770, 770, 770],
    sc: 1,
    ac: 1,
    c: [0, 0, 0, 0],
  });
  const env = [0, 1, 2, 3, 4, 5, 6, 7].map(envNew);
  let envKey = '',
    envV = 1;
  const color = [1, 1, 1, 1],
    normal = [0, 0, 1],
    lm = [0, 0],
    u2 = [0, 0];
  const fog = { mode: 2048, density: 1, start: 0, end: 1, c: [0, 0, 0, 0], v: 1 };
  const alpha = { func: 519, ref: 0, v: 1 };
  const light = {
    amb: [0.2, 0.2, 0.2],
    l: [0, 1].map(() => ({ p: [0, 0, 1], a: [0, 0, 0], d: [1, 1, 1] })),
    v: 1,
  };
  const ptr = () => ({ n: 0, t: 0, st: 0, a: 0, b: 0 });
  const arr = {
    pos: ptr(),
    nor: ptr(),
    col: ptr(),
    uv: [ptr(), ptr(), ptr(), ptr(), ptr(), ptr(), ptr(), ptr()],
  };
  const use = { pos: false, nor: false, col: false, uv: new Array(8).fill(false) };

  const VS = f => `#version 300 es
${f & 2048 ? '#extension GL_ANGLE_multi_draw : require\nuniform vec3 uOff[128];' : ''}
layout(location=0) in vec3 aPos;
layout(location=1) in vec4 aUv;
layout(location=2) in vec4 aCol;
layout(location=3) in vec3 aNor;
layout(location=4) in vec2 aLm;
layout(location=5) in vec2 aU2;
uniform mat4 uMv, uP, uT, uT1, uT2, uGen;
uniform vec4 uGenOn, uGenEye;
uniform vec3 uAmb, uLp0, uLp1, uLa0, uLa1, uLd0, uLd1;
out vec4 vCol, vUv; out vec2 vLm, vU2; out float vFog;
void main() {
  vec4 p = vec4(aPos, 1.0), e = ${f & 2048 ? 'vec4(mat3(uMv) * aPos + uOff[gl_DrawID], 1.0)' : 'uMv * p'};
  gl_Position = uP * e;
  vCol = aCol;
  vFog = abs(e.z);
  vec4 uv = aUv;
  ${f & 512 ? 'uv = mix(uv, mix(p * uGen, e * uGen, uGenEye), uGenOn);' : ''}
  ${f & 1 ? 'vUv = uT * uv;' : ''}
  ${f & 2 ? 'vLm = (uT1 * vec4(aLm, 0.0, 1.0)).xy;' : ''}
  ${f & 1024 ? 'vU2 = (uT2 * vec4(aU2, 0.0, 1.0)).xy;' : ''}
  ${
    f & 4
      ? `vec3 n = normalize(mat3(uMv) * aNor);
  vec3 l = uAmb;
  ${f & 8 ? 'l += uLa0 + uLd0 * max(dot(n, uLp0), 0.0);' : ''}
  ${f & 16 ? 'l += uLa1 + uLd1 * max(dot(n, uLp1), 0.0);' : ''}
  vCol.rgb = min(${f & 32 ? 'aCol.rgb' : 'vec3(0.8)'} * l, 1.0);`
      : ''
  }
}`;

  function combine(u) {
    const e = env[u],
      t = `t${u}`;
    if (e.mode === 8448) return `c *= ${t};`;
    if (e.mode === 7681) return `c = ${t};`;
    if (e.mode === 260) return `c = vec4(min(c.rgb + ${t}.rgb, 1.0), c.a * ${t}.a);`;
    if (e.mode === 8449) return `c.rgb = mix(c.rgb, ${t}.rgb, ${t}.a);`;
    if (e.mode !== 34160) return `c *= ${t};`;
    const src = x =>
      x === 5890
        ? t
        : x === 34166
          ? `uEnv[${u}]`
          : x === 34167
            ? 'vCol'
            : x === 34168
              ? 'c'
              : x >= 33984 && x < 33992
                ? `t${x - 33984}`
                : t;
    const op = (x, o, a) =>
      a
        ? o === 771
          ? `(1.0 - ${src(x)}.a)`
          : `${src(x)}.a`
        : o === 769
          ? `(1.0 - ${src(x)}.rgb)`
          : o === 770
            ? `vec3(${src(x)}.a)`
            : o === 771
              ? `vec3(1.0 - ${src(x)}.a)`
              : `${src(x)}.rgb`;
    const mk = (m, s, o, a) => {
      const x = op(s[0], o[0], a),
        y = op(s[1], o[1], a),
        z = op(s[2], o[2], a);
      return m === 7681
        ? x
        : m === 260
          ? `(${x} + ${y})`
          : m === 34164
            ? `(${x} + ${y} - 0.5)`
            : m === 34165
              ? `mix(${y}, ${x}, ${z})`
              : m === 34023
                ? `(${x} - ${y})`
                : `(${x} * ${y})`;
    };
    return `c = clamp(vec4(${mk(e.cr, e.sr, e.or, false)} * ${e.sc.toFixed(1)}, ${mk(e.ca, e.sa, e.oa, true)} * ${e.ac.toFixed(1)}), 0.0, 1.0);`;
  }

  const FS = f => {
    const n = [0, 1, 2].filter(u => f & (u === 2 ? 1024 : u + 1));
    return `#version 300 es
precision highp float;
in vec4 vCol, vUv; in vec2 vLm, vU2; in float vFog;
uniform sampler2D uTex, uTex1, uTex2;
uniform vec4 uEnv[3];
uniform float uRef;
uniform vec4 uFogC; uniform vec3 uFog;
out vec4 o;
void main() {
  vec4 c = vCol, t0 = vec4(1.0), t1 = vec4(1.0), t2 = vec4(1.0);
  ${f & 1 ? `t0 = ${f & 512 ? 'textureProj(uTex, vUv)' : 'texture(uTex, vUv.xy)'};` : ''}
  ${f & 2 ? 't1 = texture(uTex1, vLm);' : ''}
  ${f & 1024 ? 't2 = texture(uTex2, vU2);' : ''}
  ${n.map(combine).join('\n  ')}
  ${
    f & 64
      ? alpha.func === 516
        ? 'if (c.a <= uRef) discard;'
        : alpha.func === 518
          ? 'if (c.a < uRef) discard;'
          : alpha.func === 513
            ? 'if (c.a >= uRef) discard;'
            : alpha.func === 515
              ? 'if (c.a > uRef) discard;'
              : alpha.func === 514
                ? 'if (abs(c.a - uRef) > 0.002) discard;'
                : alpha.func === 512
                  ? 'discard;'
                  : 'if (abs(c.a - uRef) < 0.002) discard;'
      : ''
  }
  ${((f >> 7) & 3) === 1 ? 'float g = (uFog.z - vFog) / (uFog.z - uFog.y);' : ''}
  ${((f >> 7) & 3) === 2 ? 'float g = exp(-uFog.x * vFog);' : ''}
  ${((f >> 7) & 3) === 3 ? 'float g = exp(-uFog.x * uFog.x * vFog * vFog);' : ''}
  ${(f >> 7) & 3 ? 'c.rgb = mix(uFogC.rgb, c.rgb, clamp(g, 0.0, 1.0));' : ''}
  o = c;
}`;
  };

  const programs = new Map();
  let prog = null;
  function program(f) {
    const key = f + (f & 64 ? alpha.func * 4096 : 0) + envKey;
    let p = programs.get(key);
    if (p) return p;
    const h = gl.createProgram();
    for (const [t, s] of [
      [gl.VERTEX_SHADER, VS(f)],
      [gl.FRAGMENT_SHADER, FS(f)],
    ]) {
      const o = gl.createShader(t);
      gl.shaderSource(o, s);
      gl.compileShader(o);
      if (!gl.getShaderParameter(o, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(o));
      gl.attachShader(h, o);
    }
    gl.linkProgram(h);
    p = { h, u: {}, mv: 0, p: 0, t: 0, t1: 0, t2: 0, fog: 0, light: 0, alpha: 0, gen: 0, env: 0 };
    for (const n of [
      'uMv',
      'uP',
      'uT',
      'uT1',
      'uT2',
      'uAmb',
      'uLp0',
      'uLp1',
      'uLa0',
      'uLa1',
      'uLd0',
      'uLd1',
      'uRef',
      'uFogC',
      'uFog',
      'uTex',
      'uTex1',
      'uTex2',
      'uGen',
      'uGenOn',
      'uGenEye',
      'uEnv',
      'uOff',
    ])
      p.u[n] = gl.getUniformLocation(h, n);
    gl.useProgram(h);
    prog = p;
    gl.uniform1i(p.u.uTex, 0);
    gl.uniform1i(p.u.uTex1, 1);
    gl.uniform1i(p.u.uTex2, 2);
    programs.set(key, p);
    return p;
  }

  function prepare(many) {
    if (user) {
      if (prog !== user) {
        gl.useProgram(user.h);
        prog = user;
      }
      return;
    }
    let f = many ? 2048 : 0;
    if (texOn[0]) f |= 1;
    if (texOn[1]) f |= 2;
    if (texOn[2]) f |= 1024;
    if (gen.on) f |= 512;
    if (on.has(2896)) {
      f |= 4;
      if (on.has(16384)) f |= 8;
      if (on.has(16385)) f |= 16;
      if (on.has(2903)) f |= 32;
    }
    if (on.has(3008) && alpha.func !== 519) f |= 64;
    if (on.has(2912)) f |= (fog.mode === 9729 ? 1 : fog.mode === 2048 ? 2 : 3) << 7;
    const p = program(f),
      u = p.u;
    if (prog !== p) {
      gl.useProgram(p.h);
      prog = p;
    }
    if (p.mv !== mv.v) {
      gl.uniformMatrix4fv(u.uMv, false, mv.s[mv.i]);
      p.mv = mv.v;
    }
    if (p.p !== proj.v) {
      gl.uniformMatrix4fv(u.uP, false, proj.s[proj.i]);
      p.p = proj.v;
    }
    if (f & 1 && p.t !== texm[0].v) {
      gl.uniformMatrix4fv(u.uT, false, texm[0].s[texm[0].i]);
      p.t = texm[0].v;
    }
    if (f & 2 && p.t1 !== texm[1].v) {
      gl.uniformMatrix4fv(u.uT1, false, texm[1].s[texm[1].i]);
      p.t1 = texm[1].v;
    }
    if (f & 1024 && p.t2 !== texm[2].v) {
      gl.uniformMatrix4fv(u.uT2, false, texm[2].s[texm[2].i]);
      p.t2 = texm[2].v;
    }
    if (f & 64 && p.alpha !== alpha.v) {
      gl.uniform1f(u.uRef, alpha.ref);
      p.alpha = alpha.v;
    }
    if (f & 512 && p.gen !== gen.v) {
      gl.uniformMatrix4fv(u.uGen, false, gen.p);
      gl.uniform4f(u.uGenOn, gen.on & 1, (gen.on >> 1) & 1, (gen.on >> 2) & 1, (gen.on >> 3) & 1);
      gl.uniform4f(u.uGenEye, gen.eye & 1, (gen.eye >> 1) & 1, (gen.eye >> 2) & 1, (gen.eye >> 3) & 1);
      p.gen = gen.v;
    }
    if (envKey && p.env !== envV) {
      gl.uniform4fv(u.uEnv, [...env[0].c, ...env[1].c, ...env[2].c]);
      p.env = envV;
    }
    if ((f >> 7) & 3 && p.fog !== fog.v) {
      gl.uniform4fv(u.uFogC, fog.c);
      gl.uniform3f(u.uFog, fog.density, fog.start, fog.end);
      p.fog = fog.v;
    }
    if (f & 4 && p.light !== light.v) {
      gl.uniform3fv(u.uAmb, light.amb);
      for (let i = 0; i < 2; i++) {
        gl.uniform3fv(u['uLp' + i], light.l[i].p);
        gl.uniform3fv(u['uLa' + i], light.l[i].a);
        gl.uniform3fv(u['uLd' + i], light.l[i].d);
      }
      p.light = light.v;
    }
  }

  const SIZE = { 5126: 4, 5121: 1, 5120: 1, 5122: 2, 5123: 2 };
  const LOC = { pos: 0, uv: 1, col: 2, nor: 3, lm: 4, u2: 5 };
  const NORM = { col: true, nor: true };
  const formats = new Map();
  const G = { off: 0, len: 0, data: null, f: null };

  function format(key, s, at) {
    let f = formats.get(key);
    if (!f)
      formats.set(
        key,
        (f = {
          key,
          s,
          at,
          vao: null,
          col: at.some(x => x[0] === 'col'),
          nor: at.some(x => x[0] === 'nor'),
          lm: at.some(x => x[0] === 'lm'),
          u2: at.some(x => x[0] === 'u2'),
        }),
      );
    return f;
  }

  function tight(s, lo, p, uv, col, nor, l, z) {
    let key = s * 64 + ((p.a - lo) >> 2);
    key = key * 64 + (uv ? ((uv.a - lo) >> 2) + 1 : 0);
    key = key * 64 + (col ? ((col.a - lo) >> 2) + 1 : 0);
    key = key * 64 + (nor ? ((nor.a - lo) >> 2) + 1 : 0);
    key = key * 64 + (l ? ((l.a - lo) >> 2) + 1 : 0);
    key = key * 64 + (z ? ((z.a - lo) >> 2) + 1 : 0);
    key = key * 4 + (col && col.t === 5126 ? 1 : 0) + (uv && uv.t !== 5126 ? 2 : 0);
    return (
      formats.get(key) ||
      format(
        key,
        s,
        [
          ['pos', p],
          ['uv', uv],
          ['col', col],
          ['nor', nor],
          ['lm', l],
          ['u2', z],
        ]
          .filter(x => x[1])
          .map(([k, x]) => [k, x.n, x.t, x.a - lo]),
      )
    );
  }

  function drawBuffer(mode, first, count) {
    const p = arr.pos,
      b = buffers.get(p.b);
    if (!b || !b.n) return;
    const same = x => (x.b === p.b ? x : null);
    const f = tight(
      p.st,
      0,
      p,
      use.uv[0] ? same(arr.uv[0]) : null,
      use.col ? same(arr.col) : null,
      use.nor ? same(arr.nor) : null,
      use.uv[1] ? same(arr.uv[1]) : null,
      use.uv[2] ? same(arr.uv[2]) : null,
    );
    if (b.slot && GRAIN % (f.s * 4)) unshare(b);
    if (b.slot) {
      drawSlot(b.slot, f, mode, first, count);
      return;
    }
    flush();
    if (mode === 7) quads((first + count) >> 2);
    prepare();
    let v = b.vaos.get(f.key);
    if (!v) b.vaos.set(f.key, (v = makeVao(b.h, f)));
    bindVao(v);
    consts(f);
    issue(mode, first, count);
  }

  const PAGE = 1 << 22,
    GRAIN = 896,
    pages = [];
  const small = n => (n < 24576 ? 0.5 : 0);
  function alloc(kind, grain, data, at, len) {
    const n = Math.ceil(len / grain) * grain;
    let page, hole;
    if (n <= PAGE / 2)
      for (const p of pages)
        if (p.kind === kind && (hole = p.holes.find(h => h[1] >= n))) {
          page = p;
          break;
        }
    if (!page) {
      const size = n <= PAGE / 2 ? Math.floor(PAGE / grain) * grain : n;
      page = { kind, size, h: gl.createBuffer(), vaos: new Map(), holes: [(hole = [0, size])] };
      pages.push(page);
      gl.bindBuffer(gl.ARRAY_BUFFER, page.h);
      gl.bufferData(gl.ARRAY_BUFFER, size, gl.STATIC_DRAW);
    }
    const slot = { page, off: hole[0], n };
    hole[0] += n;
    hole[1] -= n;
    if (!hole[1]) page.holes.splice(page.holes.indexOf(hole), 1);
    gl.bindBuffer(gl.ARRAY_BUFFER, page.h);
    gl.bufferSubData(gl.ARRAY_BUFFER, slot.off, data, at, len);
    return slot;
  }
  function release({ page, off, n }) {
    const h = page.holes;
    let i = h.findIndex(x => x[0] > off);
    if (i < 0) i = h.length;
    h.splice(i, 0, [off, n]);
    if (i + 1 < h.length && off + n === h[i + 1][0]) {
      h[i][1] += h[i + 1][1];
      h.splice(i + 1, 1);
    }
    if (i && h[i - 1][0] + h[i - 1][1] === off) {
      h[i - 1][1] += h[i][1];
      h.splice(i, 1);
    }
    if (h[0][1] !== page.size || (page.size <= PAGE && pages.length < 8)) return;
    for (const v of page.vaos.values()) {
      if (vaoNow === v) bindVao(null);
      gl.deleteVertexArray(v);
    }
    gl.deleteBuffer(page.h);
    pages.splice(pages.indexOf(page), 1);
  }
  function unshare(b) {
    flush();
    b.h = gl.createBuffer();
    gl.bindBuffer(gl.COPY_WRITE_BUFFER, b.h);
    gl.bufferData(gl.COPY_WRITE_BUFFER, b.n, gl.STATIC_DRAW);
    gl.bindBuffer(gl.COPY_READ_BUFFER, b.slot.page.h);
    gl.copyBufferSubData(gl.COPY_READ_BUFFER, gl.COPY_WRITE_BUFFER, b.slot.off, 0, b.n);
    release(b.slot);
    b.slot = null;
  }

  const MANY = 128,
    base = new Float32Array(12),
    spare = [];
  let multi = null,
    runs = [],
    pv = 0,
    t0v = 0,
    t1v = 0,
    t2v = 0,
    depthOn = true;
  function emit(g) {
    bindVao(g.vao);
    gl.uniform3fv(prog.u.uOff, g.at, 0, g.n * 3);
    stats.draws++;
    if (g.mode === 7) multi.multiDrawElementsWEBGL(gl.TRIANGLES, g.counts, 0, gl.UNSIGNED_INT, g.firsts, 0, g.n);
    else multi.multiDrawArraysWEBGL(g.mode === 8 ? 5 : g.mode === 9 ? 6 : g.mode, g.firsts, 0, g.counts, 0, g.n);
    g.n = 0;
  }
  function flush() {
    if (!runs.length) return;
    const l = runs;
    runs = [];
    for (const g of l) {
      if (g.n) emit(g);
      spare.push(g);
    }
  }
  function drawSlot(slot, f, mode, first, count) {
    const page = slot.page;
    first += slot.off / f.s;
    if (mode === 7) {
      if (count < 4) return;
      if ((first + count) >> 2 > quadMax) {
        flush();
        quads((first + count) >> 2);
      }
    }
    let vao = page.vaos.get(f.key);
    if (!vao) {
      flush();
      page.vaos.set(f.key, (vao = makeVao(page.h, f)));
    }
    if (!multi || user || gen.on) {
      flush();
      prepare();
      bindVao(vao);
      consts(f);
      issue(mode, first, count);
      return;
    }
    const m = mv.s[mv.i];
    let same =
      runs.length && pv === proj.v && t0v === texm[0].v && t1v === texm[1].v && t2v === texm[2].v;
    for (let i = 0; same && i < 12; i++) same = base[i] === m[i];
    if (!same) {
      flush();
      base.set(m.subarray(0, 12));
      pv = proj.v;
      t0v = texm[0].v;
      t1v = texm[1].v;
      t2v = texm[2].v;
      prepare(true);
    }
    consts(f);
    let g = runs.find(x => x.vao === vao && x.mode === mode);
    if (!g) {
      if (runs.length && (!depthOn || on.has(3042) || !on.has(2929))) {
        const o = runs.pop();
        if (o.n) emit(o);
        spare.push(o);
      }
      g = spare.pop() || {
        at: new Float32Array(MANY * 3),
        firsts: new Int32Array(MANY),
        counts: new Int32Array(MANY),
        n: 0,
      };
      g.vao = vao;
      g.mode = mode;
      runs.push(g);
    }
    const n = g.n++;
    g.at[n * 3] = m[12];
    g.at[n * 3 + 1] = m[13];
    g.at[n * 3 + 2] = m[14];
    g.firsts[n] = mode === 7 ? (first >> 2) * 24 : first;
    g.counts[n] = mode === 7 ? (count >> 2) * 6 : count;
    if (g.n === MANY) emit(g);
  }

  function gather(first, count) {
    const p = arr.pos,
      uv = use.uv[0] ? arr.uv[0] : null,
      col = use.col ? arr.col : null,
      nor = use.nor ? arr.nor : null,
      l = use.uv[1] ? arr.uv[1] : null,
      z = use.uv[2] ? arr.uv[2] : null;
    const s = p.st;
    let lo = p.a;
    if (uv && uv.a < lo) lo = uv.a;
    if (col && col.a < lo) lo = col.a;
    if (nor && nor.a < lo) lo = nor.a;
    if (l && l.a < lo) lo = l.a;
    if (z && z.a < lo) lo = z.a;
    const near = x => !x || (x.st === s && x.a - lo < s && ((x.a - lo) & 3) === 0);
    if (s < 252 && near(p) && near(uv) && near(col) && near(nor) && near(l) && near(z)) {
      G.f = tight(s, lo, p, uv, col, nor, l, z);
      G.data = null;
      G.off = lo + first * s;
      G.len = count * s;
      return;
    }
    const a = [
      ['pos', p],
      ['uv', uv],
      ['col', col],
      ['nor', nor],
      ['lm', l],
      ['u2', z],
    ].filter(x => x[1]);
    let n = 0;
    const at = a.map(([k, x]) => {
      const r = [k, x.n, x.t, n];
      n += (x.n * SIZE[x.t] + 3) & ~3;
      return r;
    });
    const data = new Uint8Array(count * n),
      h = MEM.u8();
    a.forEach(([, x], i) => {
      const w = x.n * SIZE[x.t];
      for (let v = 0; v < count; v++)
        for (let b = 0; b < w; b++) data[v * n + at[i][3] + b] = h[x.a + (first + v) * x.st + b];
    });
    G.f = format('p' + at.join('|'), n, at);
    G.data = data;
    G.off = 0;
    G.len = data.length;
  }

  let quadIdx,
    quadMax = 0;
  function quads(n) {
    if (n > quadMax) {
      quadMax = Math.max(n, quadMax * 2, 65536);
      const a = new Uint32Array(quadMax * 6);
      for (let i = 0, v = 0; i < a.length; i += 6, v += 4) {
        a[i] = v;
        a[i + 1] = v + 1;
        a[i + 2] = v + 2;
        a[i + 3] = v;
        a[i + 4] = v + 2;
        a[i + 5] = v + 3;
      }
      bindVao(null);
      gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, quadIdx);
      gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, a, gl.STATIC_DRAW);
    }
  }

  function makeVao(vbo, { s, at }) {
    const v = gl.createVertexArray();
    bindVao(v);
    gl.bindBuffer(gl.ARRAY_BUFFER, vbo);
    for (const [k, n, t, o] of at) {
      gl.enableVertexAttribArray(LOC[k]);
      gl.vertexAttribPointer(LOC[k], n, t, !!NORM[k], s, o);
    }
    gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, quadIdx);
    return v;
  }

  function issue(mode, first, count) {
    stats.draws++;
    if (mode === 7) {
      if (count >= 4) gl.drawElements(gl.TRIANGLES, (count >> 2) * 6, gl.UNSIGNED_INT, (first >> 2) * 24);
    } else gl.drawArrays(mode === 8 ? 5 : mode === 9 ? 6 : mode, first, count);
  }

  const last = [-1, -1, -1, -1, -9, 0, 0, -9, 0, -9, 0];
  function consts(f) {
    if (
      !f.col &&
      (last[0] !== color[0] || last[1] !== color[1] || last[2] !== color[2] || last[3] !== color[3])
    )
      gl.vertexAttrib4f(
        2,
        (last[0] = color[0]),
        (last[1] = color[1]),
        (last[2] = color[2]),
        (last[3] = color[3]),
      );
    if (!f.nor && (last[4] !== normal[0] || last[5] !== normal[1] || last[6] !== normal[2]))
      gl.vertexAttrib3f(3, (last[4] = normal[0]), (last[5] = normal[1]), (last[6] = normal[2]));
    if (!f.lm && (last[7] !== lm[0] || last[8] !== lm[1]))
      gl.vertexAttrib2f(4, (last[7] = lm[0]), (last[8] = lm[1]));
    if (!f.u2 && (last[9] !== u2[0] || last[10] !== u2[1]))
      gl.vertexAttrib2f(5, (last[9] = u2[0]), (last[10] = u2[1]));
  }

  let vaoNow = null;
  function bindVao(v) {
    if (vaoNow !== v) {
      gl.bindVertexArray(v);
      vaoNow = v;
    }
  }

  const STREAM = 1 << 22;
  let stream,
    streamPos = 0;
  function drawNow(mode, count) {
    const f = G.f,
      s = f.s;
    flush();
    if (G.len > STREAM - s * 4) {
      const m = compile(mode, count, G.data || MEM.u8().slice(G.off, G.off + G.len), f);
      drawMesh(m);
      freeMesh(m);
      return;
    }
    if (mode === 7) quads((STREAM / s / 4) | 0);
    prepare();
    const step = s * 4;
    let off = Math.ceil(streamPos / step) * step;
    gl.bindBuffer(gl.ARRAY_BUFFER, stream);
    if (off + G.len > STREAM) {
      gl.bufferData(gl.ARRAY_BUFFER, STREAM, gl.STREAM_DRAW);
      off = 0;
    }
    gl.bufferSubData(gl.ARRAY_BUFFER, off, G.data || MEM.u8(), G.off, G.len);
    streamPos = off + G.len;
    if (!f.vao) f.vao = makeVao(stream, f);
    bindVao(f.vao);
    consts(f);
    issue(mode, off / s, count);
  }

  function compile(mode, count, data, f) {
    return { mode, count, f, slot: alloc(f.s + small(data.length), f.s * 4, data, 0, data.length) };
  }
  function drawMesh(m) {
    drawSlot(m.slot, m.f, m.mode, 0, m.count);
  }
  function freeMesh(m) {
    flush();
    release(m.slot);
  }

  function mul(m) {
    const a = cur.s[cur.i];
    for (let c = 0; c < 16; c += 4) {
      const x = m[c],
        y = m[c + 1],
        z = m[c + 2],
        w = m[c + 3];
      for (let r = 0; r < 4; r++) tmp[c + r] = a[r] * x + a[4 + r] * y + a[8 + r] * z + a[12 + r] * w;
    }
    a.set(tmp);
    cur.v = ++ver;
  }
  let ver = 1;

  function choose() {
    cur = matMode === 5888 ? mv : matMode === 5889 ? proj : texm[unit];
  }

  const mat = f => (a, b, c, d, e, g) => {
    if (compiling) {
      compiling.push(() => f(a, b, c, d, e, g));
      return;
    }
    f(a, b, c, d, e, g);
  };
  const rec = f =>
    mat((a, b, c, d, e, g) => {
      flush();
      f(a, b, c, d, e, g);
    });

  const floats = (a, n) => MEM.f32().slice(a >> 2, (a >> 2) + n);

  function envChanged() {
    envV = ++ver;
    envKey = '';
    for (let u = 0; u < 3; u++) {
      const e = env[u];
      if (e.mode !== 8448)
        envKey +=
          '|' +
          u +
          ':' +
          (e.mode !== 34160 ? e.mode : [e.cr, e.ca, e.sr, e.sa, e.or, e.oa, e.sc, e.ac].join());
    }
  }

  function inverse(m) {
    const r = new Float32Array(16),
      a = Array.from({ length: 4 }, (_, i) => [
        m[i],
        m[4 + i],
        m[8 + i],
        m[12 + i],
        +(i === 0),
        +(i === 1),
        +(i === 2),
        +(i === 3),
      ]);
    for (let c = 0; c < 4; c++) {
      let b = c;
      for (let i = c; i < 4; i++) if (Math.abs(a[i][c]) > Math.abs(a[b][c])) b = i;
      [a[c], a[b]] = [a[b], a[c]];
      const d = a[c][c] || 1e-9;
      for (let k = 0; k < 8; k++) a[c][k] /= d;
      for (let i = 0; i < 4; i++)
        if (i !== c) {
          const f = a[i][c];
          for (let k = 0; k < 8; k++) a[i][k] -= f * a[c][k];
        }
    }
    for (let i = 0; i < 4; i++) for (let k = 0; k < 4; k++) r[k * 4 + i] = a[i][4 + k];
    return r;
  }

  const imm = { mode: 0, on: false, n: 0, u: 0, v: 0, buf: new ArrayBuffer(1 << 16) };
  const IMM = [
    ['pos', 3, 5126, 0],
    ['uv', 2, 5126, 12],
    ['col', 4, 5121, 20],
    ['nor', 3, 5120, 24],
  ];
  let immF = new Float32Array(imm.buf),
    immB = new Uint8Array(imm.buf);

  const pick = { on: false, names: [], hits: [], lo: 1, hi: 0, at: 0, max: 0 };
  function flushHit() {
    if (pick.hi >= pick.lo) pick.hits.push([pick.names.slice(), pick.lo, pick.hi]);
    pick.lo = 1;
    pick.hi = 0;
  }
  function pickDraw(mode, count) {
    const h = G.data || MEM.u8(),
      f = G.f,
      d = new DataView(h.buffer, h.byteOffset),
      po = f.at.find(x => x[0] === 'pos')[3],
      m = mv.s[mv.i],
      q = proj.s[proj.i];
    const pt = i => {
      const o = G.off + i * f.s + po,
        x = d.getFloat32(o, true),
        y = d.getFloat32(o + 4, true),
        z = d.getFloat32(o + 8, true);
      const e = [0, 1, 2, 3].map(r => m[r] * x + m[4 + r] * y + m[8 + r] * z + m[12 + r]);
      return [0, 1, 2, 3].map(r => q[r] * e[0] + q[4 + r] * e[1] + q[8 + r] * e[2] + q[12 + r] * e[3]);
    };
    const n = mode === 7 ? 4 : 3;
    for (let i = 0; i + n <= count; i += n) {
      let poly = Array.from({ length: n }, (_, k) => pt(i + k));
      for (let a = 0; a < 6 && poly.length; a++) {
        const side = v => (a & 1 ? v[3] - v[a >> 1] : v[3] + v[a >> 1]),
          out = [];
        poly.forEach((v, k) => {
          const w = poly[(k + 1) % poly.length],
            x = side(v),
            y = side(w);
          if (x >= 0) out.push(v);
          if (x >= 0 !== y >= 0) {
            const t = x / (x - y);
            out.push(v.map((c, j) => c + (w[j] - c) * t));
          }
        });
        poly = out;
      }
      for (const v of poly) {
        const z = (v[2] / v[3]) * 0.5 + 0.5;
        pick.lo = Math.min(pick.lo, z);
        pick.hi = Math.max(pick.hi, z);
      }
    }
  }

  function logic(v) {
    if (v) {
      gl.enable(gl.BLEND);
      gl.blendFunc(775, 0);
    } else {
      on.has(gl.BLEND) ? gl.enable(gl.BLEND) : gl.disable(gl.BLEND);
      gl.blendFuncSeparate(...blend);
    }
  }

  function cap(c, v) {
    const was =
      c === 3553 ? texOn[unit] : c >= 3168 && c <= 3171 ? !!(gen.on & (1 << (c - 3168))) : on.has(c);
    if (was === v) return;
    flush();
    if (c === 3553) texOn[unit] = v;
    else if (c >= 3168 && c <= 3171) {
      if (unit) return;
      gen.on = v ? gen.on | (1 << (c - 3168)) : gen.on & ~(1 << (c - 3168));
      gen.v = ++ver;
    } else if (v) on.add(c);
    else on.delete(c);
    if (c === gl.BLEND || c === 2884 || c === 2929 || c === 32823 || c === gl.SCISSOR_TEST)
      v ? gl.enable(c) : gl.disable(c);
    if (c === 3058) logic(v);
  }

  const params = new WeakMap();
  const wrap = v => (v === 10496 ? 33071 : v);
  const store = { row: 0, rows: 0, px: 0 };
  function pixels(a, w, h, fmt, int) {
    if (!a) return null;
    const c =
      fmt === 6408 || fmt === 32993
        ? 4
        : fmt === 6407 || fmt === 32992
          ? 3
          : fmt === 6410 || fmt === 33319
            ? 2
            : 1;
    const row = store.row || w,
      s = MEM.u8(),
      r = new Uint8Array(w * h * 4),
      swap = fmt === 32993 || fmt === 32992;
    let o = 0;
    for (let y = 0; y < h; y++) {
      let i = a + ((y + store.rows) * row + store.px) * c;
      for (let x = 0; x < w; x++, i += c, o += 4) {
        if (c === 4 || c === 3) {
          r[o] = s[i + (swap ? 2 : 0)];
          r[o + 1] = s[i + 1];
          r[o + 2] = s[i + (swap ? 0 : 2)];
          r[o + 3] = c === 4 ? s[i + 3] : 255;
        } else {
          r[o] = r[o + 1] = r[o + 2] = fmt === 6406 ? 255 : s[i];
          r[o + 3] = c === 2 ? s[i + 1] : fmt === 6406 || int === 32841 || int === 32843 ? s[i] : 255;
        }
      }
    }
    return r;
  }

  const rawUpload = f => {
    if (!store.row && !store.rows && !store.px) return f();
    gl.pixelStorei(3314, store.row);
    gl.pixelStorei(3315, store.rows);
    gl.pixelStorei(3316, store.px);
    f();
    gl.pixelStorei(3314, 0);
    gl.pixelStorei(3315, 0);
    gl.pixelStorei(3316, 0);
  };

  const buffers = new Map(),
    shaders = new Map(),
    progs = new Map(),
    fbs = new Map(),
    rbs = new Map(),
    attribs = [];
  let fence = null,
    bufNow = 0,
    user = null,
    fbNow = 0,
    rbNow = 0,
    blend = [1, 0, 1, 0];

  const UNIFORM_DEFAULT = /\buniform\s+(float|vec[234])\s+(\w+)\s*=\s*([^;]+);/g;
  function uniformDefaults(src) {
    return [...src.matchAll(UNIFORM_DEFAULT)].map(([, type, name, value]) => {
      const size = type === 'float' ? 1 : +type[3];
      const v = value
        .replace(/vec[234]/g, '')
        .match(/-?\d*\.?\d+/g)
        .map(Number);
      return { name, value: v.length < size ? Array(size).fill(v[0]) : v.slice(0, size) };
    });
  }
  function looseNumbers(src) {
    return src
      .split('\n')
      .map(l => (/^\s*#|\bint\b|\[/.test(l) ? l : l.replace(/(?<![\w.]|\de[-+])(\d+)(?![\w.])/gi, '$1.0')))
      .join('\n');
  }

  function translate(src, type) {
    const vs = type === 35633;
    let t = src
      .replace(/^\s*#(version|extension).*$/gm, '')
      .replace(UNIFORM_DEFAULT, 'uniform $1 $2;')
      .replace(/\battribute\b/g, 'in')
      .replace(/\bvarying\b/g, vs ? 'out' : 'in')
      .replace(/\btexture2D\b/g, 'texture')
      .replace(/\bsample\b/g, 'sample_')
      .replace(/\bgl_FragColor\b/g, 'portOut');
    t = t.replace(/([^\w.])(\d+)(?=\s*[*\/+-]\s*[a-z]\w*\.)/gi, '$1$2.0');
    return (
      '#version 300 es\nprecision highp float;\nprecision highp int;\n' +
      (vs ? '' : 'out vec4 portOut;\n') +
      t
    );
  }

  const sizes = new Map();
  function submit(mode, count) {
    if (pick.on) {
      pickDraw(mode, count);
      return;
    }
    if (!compiling) {
      drawNow(mode, count);
      return;
    }
    const data = G.data || MEM.u8().slice(G.off, G.off + G.len),
      last = compiling[compiling.length - 1];
    if (
      last &&
      last.parts &&
      last.f === G.f &&
      last.mode === mode &&
      (mode === 7 || mode === 4 || mode === 1)
    ) {
      last.parts.push(data);
      last.count += count;
    } else compiling.push({ parts: [data], f: G.f, mode, count });
  }

  let mask = [true, true, true, true],
    back = [0, 0, 0, 0];
  let screenFb = null,
    screenColor = null,
    screenDepth = null,
    screenW = 0,
    screenH = 0;
  const framebuffer = id => fbs.get(id) || screenFb;
  function resizeScreen() {
    const c = gl.canvas;
    if (screenW === c.width && screenH === c.height) return;
    screenW = c.width;
    screenH = c.height;
    gl.bindRenderbuffer(gl.RENDERBUFFER, screenColor);
    gl.renderbufferStorage(gl.RENDERBUFFER, gl.RGBA8, screenW, screenH);
    gl.bindRenderbuffer(gl.RENDERBUFFER, screenDepth);
    gl.renderbufferStorage(gl.RENDERBUFFER, gl.DEPTH_COMPONENT24, screenW, screenH);
    gl.bindRenderbuffer(gl.RENDERBUFFER, rbs.get(rbNow) || null);
  }
  const api = {
    stats,
    lists,
    textures,
    sizes,
    gl: () => gl,
    init(canvas) {
      gl = canvas.getContext('webgl2', {
        alpha: false,
        antialias: false,
        depth: false,
        stencil: false,
        preserveDrawingBuffer: false,
        powerPreference: 'high-performance',
      });
      if (!gl) throw new Error('This browser has no WebGL2');
      multi = gl.getExtension('WEBGL_multi_draw');
      quadIdx = gl.createBuffer();
      stream = gl.createBuffer();
      gl.bindBuffer(gl.ARRAY_BUFFER, stream);
      gl.bufferData(gl.ARRAY_BUFFER, STREAM, gl.STREAM_DRAW);
      gl.pixelStorei(gl.UNPACK_ALIGNMENT, 1);
      gl.pixelStorei(gl.PACK_ALIGNMENT, 1);
      gl.disable(gl.DITHER);
      screenFb = gl.createFramebuffer();
      screenColor = gl.createRenderbuffer();
      screenDepth = gl.createRenderbuffer();
      resizeScreen();
      gl.bindFramebuffer(gl.FRAMEBUFFER, screenFb);
      gl.framebufferRenderbuffer(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.RENDERBUFFER, screenColor);
      gl.framebufferRenderbuffer(gl.FRAMEBUFFER, gl.DEPTH_ATTACHMENT, gl.RENDERBUFFER, screenDepth);
    },
    present() {
      gl.bindFramebuffer(gl.READ_FRAMEBUFFER, screenFb);
      gl.bindFramebuffer(gl.DRAW_FRAMEBUFFER, null);
      if (on.has(gl.SCISSOR_TEST)) gl.disable(gl.SCISSOR_TEST);
      gl.clear(gl.COLOR_BUFFER_BIT);
      gl.blitFramebuffer(
        0,
        0,
        screenW,
        screenH,
        0,
        0,
        gl.canvas.width,
        gl.canvas.height,
        gl.COLOR_BUFFER_BIT,
        gl.NEAREST,
      );
      if (on.has(gl.SCISSOR_TEST)) gl.enable(gl.SCISSOR_TEST);
      resizeScreen();
      gl.bindFramebuffer(gl.FRAMEBUFFER, framebuffer(fbNow));
    },
    enable: mat(c => cap(c, true)),
    disable: mat(c => cap(c, false)),
    alphaFunc: rec((f, r) => {
      alpha.func = f;
      alpha.ref = r;
      alpha.v = ++ver;
    }),
    blendFunc: rec((s, d) => {
      blend = [s, d, s, d];
      gl.blendFunc(s, d);
    }),
    depthFunc: rec(f => gl.depthFunc(f)),
    depthMask: rec(f => {
      depthOn = !!f;
      gl.depthMask(f);
    }),
    cullFace: rec(f => gl.cullFace(f)),
    colorMask: rec((r, g, b, a) => {
      mask = [r, g, b, a];
      gl.colorMask(r, g, b, a);
    }),
    clear: rec(m => gl.clear(m & 16640)),
    clearColor: rec((r, g, b, a) => {
      back = [r, g, b, a];
      gl.clearColor(r, g, b, a);
    }),
    clearDepth: rec(d => gl.clearDepth(d)),
    lineWidth: rec(w => gl.lineWidth(w)),
    polygonOffset: rec((f, u) => gl.polygonOffset(f, u)),
    viewport: rec((x, y, w, h) => {
      vp[0] = x;
      vp[1] = y;
      vp[2] = w;
      vp[3] = h;
      gl.viewport(x, y, w, h);
    }),
    color: mat((r, g, b, a) => {
      if (color[0] === r && color[1] === g && color[2] === b && color[3] === a) return;
      flush();
      color[0] = r;
      color[1] = g;
      color[2] = b;
      color[3] = a;
    }),
    normal: mat((x, y, z) => {
      if (normal[0] === x && normal[1] === y && normal[2] === z) return;
      flush();
      normal[0] = x;
      normal[1] = y;
      normal[2] = z;
    }),
    multiTex: mat((t, x, y) => {
      const o = t === 33985 ? lm : u2;
      if (o[0] === x && o[1] === y) return;
      flush();
      if (t === 33985) {
        lm[0] = x;
        lm[1] = y;
      } else if (t === 33986) {
        u2[0] = x;
        u2[1] = y;
      }
    }),
    texEnv: rec((p, v) => {
      const e = env[unit];
      if (p === 8704) e.mode = v;
      else if (p === 34161) e.cr = v;
      else if (p === 34162) e.ca = v;
      else if (p >= 34176 && p < 34179) e.sr[p - 34176] = v;
      else if (p >= 34184 && p < 34187) e.sa[p - 34184] = v;
      else if (p >= 34192 && p < 34195) e.or[p - 34192] = v;
      else if (p >= 34200 && p < 34203) e.oa[p - 34200] = v;
      else if (p === 34163) e.sc = v;
      else if (p === 3356) e.ac = v;
      envChanged();
    }),
    texEnvv(p, a) {
      if (p !== 8705) return;
      const c = [...floats(a, 4)],
        u = () => {
          flush();
          env[unit].c = c;
          envV = ++ver;
        };
      compiling ? compiling.push(u) : u();
    },
    texGen: rec((c, m) => {
      if (unit) return;
      const b = 1 << (c - 8192);
      gen.eye = m === 9216 ? gen.eye | b : gen.eye & ~b;
      gen.v = ++ver;
    }),
    texGenv(c, p, a) {
      const v = floats(a, 4),
        i = c - 8192;
      const f = () => {
        flush();
        if (unit) return;
        let r = v;
        if (p === 9474) {
          const n = inverse(mv.s[mv.i]);
          r = [0, 1, 2, 3].map(
            k => v[0] * n[k * 4] + v[1] * n[k * 4 + 1] + v[2] * n[k * 4 + 2] + v[3] * n[k * 4 + 3],
          );
        }
        gen.p.set(r, i * 4);
        gen.v = ++ver;
      };
      compiling ? compiling.push(f) : f();
    },
    begin(m) {
      imm.mode = m;
      imm.n = 0;
    },
    texCoord(u, v) {
      imm.u = u;
      imm.v = v;
    },
    vertex(x, y, z) {
      if ((imm.n + 1) * 28 > imm.buf.byteLength) {
        const b = new ArrayBuffer(imm.buf.byteLength * 2);
        new Uint8Array(b).set(immB);
        imm.buf = b;
        immB = new Uint8Array(b);
        immF = new Float32Array(b);
      }
      const o = imm.n++ * 7,
        b = o * 4;
      immF[o] = x;
      immF[o + 1] = y;
      immF[o + 2] = z;
      immF[o + 3] = imm.u;
      immF[o + 4] = imm.v;
      for (let i = 0; i < 4; i++) immB[b + 20 + i] = Math.max(0, Math.min(255, color[i] * 255));
      for (let i = 0; i < 3; i++) immB[b + 24 + i] = normal[i] * 127;
    },
    end() {
      if (!imm.n) return;
      G.f = format('imm', 28, IMM);
      G.data = immB.slice(0, imm.n * 28);
      G.off = 0;
      G.len = G.data.length;
      submit(imm.mode, imm.n);
    },
    renderMode(m, a, max) {
      const n = pick.hits.length;
      if (pick.on) {
        flushHit();
        let o = pick.at >> 2;
        const w = new Uint32Array(MEM.u8().buffer),
          end = o + pick.max;
        for (const [names, lo, hi] of pick.hits) {
          if (o + 3 + names.length > end) break;
          w[o++] = names.length;
          w[o++] = lo * 4294967295;
          w[o++] = hi * 4294967295;
          for (const x of names) w[o++] = x;
        }
      }
      const r = pick.hits.length;
      pick.on = m === 7170;
      pick.hits = [];
      pick.names = [];
      return r;
    },
    selectBuffer(a, n) {
      pick.at = a;
      pick.max = n;
    },
    initNames() {
      flushHit();
      pick.names = [];
    },
    pushName(n) {
      flushHit();
      pick.names.push(n);
    },
    popName() {
      flushHit();
      pick.names.pop();
    },
    loadName(n) {
      flushHit();
      pick.names[pick.names.length - 1] = n;
    },
    multMatrix(a) {
      const m = floats(a, 16),
        f = () => mul(m);
      compiling ? compiling.push(f) : f();
    },
    blendSeparate: rec((a, b, c, d) => {
      blend = [a, b, c, d];
      gl.blendFuncSeparate(a, b, c, d);
    }),
    blendColor: rec((r, g, b, a) => gl.blendColor(r, g, b, a)),
    scissor: rec((x, y, w, h) => gl.scissor(x, y, w, h)),
    blendEquation: rec(m => gl.blendEquation(m)),
    getInt(p) {
      return p === 3379
        ? gl.getParameter(3379)
        : p === 32873
          ? bound[unit]
          : p === 2978
            ? 0
            : p === 34016
              ? unit + 33984
              : 0;
    },
    getInts(p, a) {
      if (p === 2978) new Int32Array(MEM.u8().buffer).set(vp, a >> 2);
    },
    texLevel(l, p) {
      return p === 4096 || p === 4097 ? 1 : 0;
    },
    getTex(a, fmt, l) {
      const t = textures.get(bound[unit]),
        d = sizes.get(bound[unit]);
      if (!t || !d) return;
      const fb = gl.createFramebuffer();
      gl.bindFramebuffer(gl.FRAMEBUFFER, fb);
      gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, t, l);
      const w = Math.max(1, d[0] >> l),
        h = Math.max(1, d[1] >> l),
        px = new Uint8Array(w * h * 4);
      gl.readPixels(0, 0, w, h, gl.RGBA, gl.UNSIGNED_BYTE, px);
      gl.bindFramebuffer(gl.FRAMEBUFFER, framebuffer(fbNow));
      gl.deleteFramebuffer(fb);
      if (fmt !== 6408)
        for (let i = 0; i < px.length; i += 4) {
          const r = px[i];
          px[i] = px[i + 2];
          px[i + 2] = r;
        }
      MEM.u8().set(px, a);
    },
    activeTexture: mat(t => {
      unit = t - 33984;
      gl.activeTexture(t);
      choose();
    }),
    clientActive(t) {
      cunit = t - 33984;
    },

    matrixMode: mat(m => {
      matMode = m;
      choose();
    }),
    loadIdentity: mat(() => {
      cur.s[cur.i].set([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]);
      cur.v = ++ver;
    }),
    push: mat(() => {
      const n = ++cur.i;
      (cur.s[n] ||= new Float32Array(16)).set(cur.s[n - 1]);
    }),
    pop: mat(() => {
      if (cur.i > 0) {
        cur.i--;
        cur.v = ++ver;
      }
    }),
    translate: mat((x, y, z) => {
      const a = cur.s[cur.i];
      for (let r = 0; r < 4; r++) a[12 + r] += a[r] * x + a[4 + r] * y + a[8 + r] * z;
      cur.v = ++ver;
    }),
    scale: mat((x, y, z) => {
      const a = cur.s[cur.i];
      for (let r = 0; r < 4; r++) {
        a[r] *= x;
        a[4 + r] *= y;
        a[8 + r] *= z;
      }
      cur.v = ++ver;
    }),
    rotate: mat((deg, x, y, z) => {
      const l = Math.hypot(x, y, z);
      if (!l) return;
      x /= l;
      y /= l;
      z /= l;
      const t = (deg * Math.PI) / 180,
        c = Math.cos(t),
        s = Math.sin(t),
        k = 1 - c;
      mul([
        x * x * k + c,
        y * x * k + z * s,
        x * z * k - y * s,
        0,
        x * y * k - z * s,
        y * y * k + c,
        y * z * k + x * s,
        0,
        x * z * k + y * s,
        y * z * k - x * s,
        z * z * k + c,
        0,
        0,
        0,
        0,
        1,
      ]);
    }),
    ortho: mat((l, r, b, t, n, f) =>
      mul([
        2 / (r - l),
        0,
        0,
        0,
        0,
        2 / (t - b),
        0,
        0,
        0,
        0,
        -2 / (f - n),
        0,
        -(r + l) / (r - l),
        -(t + b) / (t - b),
        -(f + n) / (f - n),
        1,
      ]),
    ),
    perspective: mat((fovy, asp, n, f) => {
      const t = 1 / Math.tan((fovy * Math.PI) / 360);
      mul([t / asp, 0, 0, 0, 0, t, 0, 0, 0, 0, (f + n) / (n - f), -1, 0, 0, (2 * f * n) / (n - f), 0]);
    }),

    fogf: rec((p, v) => {
      if (p === 2917) fog.mode = v;
      else if (p === 2914) fog.density = v;
      else if (p === 2915) fog.start = v;
      else if (p === 2916) fog.end = v;
      fog.v = ++ver;
    }),
    fogv(p, a) {
      if (p !== 2918) return;
      const c = floats(a, 4),
        f = () => {
          flush();
          fog.c = c;
          fog.v = ++ver;
        };
      compiling ? compiling.push(f) : f();
    },
    lightv(l, p, a) {
      const L = light.l[l - 16384],
        v = floats(a, 4);
      if (!L) return;
      if (p === 4611) {
        const m = mv.s[mv.i],
          r = [0, 1, 2].map(i => m[i] * v[0] + m[4 + i] * v[1] + m[8 + i] * v[2]),
          n = Math.hypot(...r) || 1;
        L.p = r.map(x => x / n);
      } else if (p === 4608) L.a = v.slice(0, 3);
      else if (p === 4609) L.d = v.slice(0, 3);
      light.v = ++ver;
    },
    lightModel(p, a) {
      if (p === 2899) {
        light.amb = floats(a, 3);
        light.v = ++ver;
      }
    },

    client(c, v) {
      if (c === 32884) use.pos = v;
      else if (c === 32885) use.nor = v;
      else if (c === 32886) use.col = v;
      else if (c === 32888) use.uv[cunit] = v;
    },
    pointer(k, n, t, st, a) {
      const p = k === 1 ? arr.uv[cunit] : k === 0 ? arr.pos : k === 2 ? arr.col : arr.nor;
      p.n = n;
      p.t = t;
      p.st = st || n * SIZE[t];
      p.a = a;
      p.b = bufNow;
    },
    drawArrays(mode, first, count) {
      if (!count) return;
      if (arr.pos.b) {
        compiling ? compiling.push(() => drawBuffer(mode, first, count)) : drawBuffer(mode, first, count);
        return;
      }
      gather(first, count);
      submit(mode, count);
    },

    genLists(n) {
      const r = nextId;
      nextId += n;
      return r;
    },
    newList(id) {
      compiling = [];
      compiling.id = id;
    },
    endList() {
      const c = compiling;
      compiling = null;
      api.freeList(c.id);
      lists.set(
        c.id,
        c.map(x => {
          if (!x.parts) return x;
          let data = x.parts[0];
          if (x.parts.length > 1) {
            data = new Uint8Array(x.parts.reduce((n, p) => n + p.length, 0));
            let o = 0;
            for (const p of x.parts) {
              data.set(p, o);
              o += p.length;
            }
          }
          return compile(x.mode, x.count, data, x.f);
        }),
      );
    },
    callList(id) {
      if (compiling) {
        compiling.push(() => api.callList(id));
        return;
      }
      const l = lists.get(id);
      if (l)
        for (let i = 0; i < l.length; i++) {
          const x = l[i];
          x.slot ? drawMesh(x) : x();
        }
    },
    freeList(id) {
      const l = lists.get(id);
      if (!l) return;
      for (const x of l) if (x.slot) freeMesh(x);
      lists.delete(id);
    },
    deleteLists(id, n) {
      for (let i = 0; i < n; i++) api.freeList(id + i);
    },

    genTexture() {
      return nextId++;
    },
    bindTexture: mat((t, id) => {
      let x = textures.get(id);
      if (bound[unit] === id && x) return;
      flush();
      bound[unit] = id;
      if (!x && id) {
        textures.set(id, (x = gl.createTexture()));
        gl.bindTexture(gl.TEXTURE_2D, x);
        gl.texParameteri(gl.TEXTURE_2D, 10241, 9728);
        gl.texParameteri(gl.TEXTURE_2D, 10240, 9728);
        return;
      }
      gl.bindTexture(gl.TEXTURE_2D, x || null);
    }),
    deleteTexture(id) {
      const t = textures.get(id);
      if (t) {
        for (let i = 0; i < 8; i++) if (bound[i] === id) bound[i] = 0;
        gl.deleteTexture(t);
        textures.delete(id);
      }
    },
    texParam: mat((t, p, v) => {
      if (p === 33169 || p === 34049 || p === 34046) return;
      const o = textures.get(bound[unit]);
      v = wrap(v);
      if (o && t === 3553) {
        let k = params.get(o);
        if (!k) params.set(o, (k = {}));
        if (k[p] === v) return;
        k[p] = v;
      }
      flush();
      gl.texParameteri(t, p, v);
    }),
    getTexParam(t, p) {
      const k = params.get(textures.get(bound[unit]));
      if (t === 3553 && k && p in k) return k[p];
      const v =
        t === 3553 && (p === 10240 || p === 10241 || p === 10242 || p === 10243)
          ? gl.getTexParameter(t, p)
          : 0;
      return +v || 0;
    },
    caughtUp() {
      const s = gl.SYNC_STATUS,
        ok = !fence || gl.getSyncParameter(fence, s) === gl.SIGNALED;
      if (ok) {
        if (fence) gl.deleteSync(fence);
        fence = gl.fenceSync(gl.SYNC_GPU_COMMANDS_COMPLETE, 0);
        gl.flush();
      }
      return ok;
    },
    pixelStore(p, v) {
      if (p === 3314) store.row = v;
      else if (p === 3315) store.rows = v;
      else if (p === 3316) store.px = v;
    },
    texImage(l, int, w, h, fmt, type, a) {
      if (compiling) {
        const px = pixels(a, w, h, fmt, int);
        compiling.push(() => {
          flush();
          if (!l) sizes.set(bound[unit], [w, h, int]);
          gl.texImage2D(gl.TEXTURE_2D, l, gl.RGBA8, w, h, 0, gl.RGBA, gl.UNSIGNED_BYTE, px);
        });
        return;
      }
      if (!l) sizes.set(bound[unit], [w, h, int]);
      if (fmt === 6402) {
        gl.texImage2D(gl.TEXTURE_2D, l, gl.DEPTH_COMPONENT24, w, h, 0, 6402, 5125, null);
        return;
      }
      if (fmt === 34041) {
        gl.texImage2D(gl.TEXTURE_2D, l, 35056, w, h, 0, 34041, 34042, null);
        return;
      }
      if (a && fmt === gl.RGBA)
        rawUpload(() =>
          gl.texImage2D(gl.TEXTURE_2D, l, gl.RGBA8, w, h, 0, gl.RGBA, gl.UNSIGNED_BYTE, MEM.u8(), a),
        );
      else
        gl.texImage2D(
          gl.TEXTURE_2D,
          l,
          gl.RGBA8,
          w,
          h,
          0,
          gl.RGBA,
          gl.UNSIGNED_BYTE,
          pixels(a, w, h, fmt, int),
        );
    },
    texSub(l, x, y, w, h, fmt, a) {
      if (compiling) {
        const px = pixels(a, w, h, fmt, (sizes.get(bound[unit]) || [])[2]);
        compiling.push(() => {
          flush();
          gl.texSubImage2D(gl.TEXTURE_2D, l, x, y, w, h, gl.RGBA, gl.UNSIGNED_BYTE, px);
        });
        return;
      }
      if (fmt === gl.RGBA)
        rawUpload(() =>
          gl.texSubImage2D(gl.TEXTURE_2D, l, x, y, w, h, gl.RGBA, gl.UNSIGNED_BYTE, MEM.u8(), a),
        );
      else
        gl.texSubImage2D(
          3553,
          l,
          x,
          y,
          w,
          h,
          6408,
          5121,
          pixels(a, w, h, fmt, (sizes.get(bound[unit]) || [])[2]),
        );
    },

    genBuffer() {
      const id = nextId++;
      buffers.set(id, { h: null, n: 0, slot: null, vaos: new Map() });
      return id;
    },
    bindBuffer(t, id) {
      if (t === 34962) bufNow = id;
    },
    bufferData(t, n, a, u) {
      const b = buffers.get(bufNow);
      if (!b || t !== 34962) return;
      b.n = n;
      if (b.slot) release(b.slot);
      b.slot = null;
      if (a && n && u === gl.STATIC_DRAW && !b.h) {
        b.slot = alloc('buffer' + small(n), GRAIN, MEM.u8(), a, n);
        return;
      }
      if (!b.h) b.h = gl.createBuffer();
      gl.bindBuffer(gl.ARRAY_BUFFER, b.h);
      if (a && n) gl.bufferData(gl.ARRAY_BUFFER, MEM.u8(), u, a, n);
      else gl.bufferData(gl.ARRAY_BUFFER, n, u);
    },
    deleteBuffer(id) {
      const b = buffers.get(id);
      if (!b) return;
      for (const v of b.vaos.values()) {
        if (vaoNow === v) bindVao(null);
        gl.deleteVertexArray(v);
      }
      if (b.slot) release(b.slot);
      if (b.h) gl.deleteBuffer(b.h);
      buffers.delete(id);
      if (bufNow === id) bufNow = 0;
    },

    genFb() {
      const id = nextId++;
      fbs.set(id, gl.createFramebuffer());
      return id;
    },
    bindFb(t, id) {
      if (t !== 36008) fbNow = id;
      gl.bindFramebuffer(t, framebuffer(id));
    },
    fbTex(t, at, tt, id, l) {
      gl.framebufferTexture2D(t, at, tt, textures.get(id) || null, l);
    },
    fbRb(t, at, rt, id) {
      gl.framebufferRenderbuffer(t, at, rt, rbs.get(id) || null);
    },
    checkFb: t => gl.checkFramebufferStatus(t),
    deleteFb(id) {
      gl.deleteFramebuffer(fbs.get(id) || null);
      fbs.delete(id);
      if (fbNow === id) {
        fbNow = 0;
        gl.bindFramebuffer(gl.FRAMEBUFFER, screenFb);
      }
    },
    genRb() {
      const id = nextId++;
      rbs.set(id, gl.createRenderbuffer());
      return id;
    },
    bindRb(t, id) {
      rbNow = id;
      gl.bindRenderbuffer(t, rbs.get(id) || null);
    },
    rbStorage(t, f, w, h) {
      gl.renderbufferStorage(t, f === 6402 ? gl.DEPTH_COMPONENT24 : f === 34041 ? 35056 : f, w, h);
    },
    deleteRb(id) {
      gl.deleteRenderbuffer(rbs.get(id) || null);
      rbs.delete(id);
    },
    blitFb(a, b, c, d, e, f, g, h, m, k) {
      gl.blitFramebuffer(a, b, c, d, e, f, g, h, m, k);
    },

    createShader(t) {
      const id = nextId++;
      shaders.set(id, { t, h: gl.createShader(t) });
      return id;
    },
    shaderSource(id, src) {
      const x = shaders.get(id);
      x.src = src;
      x.defaults = uniformDefaults(src);
      gl.shaderSource(x.h, translate(src, x.t));
    },
    compileShader(id) {
      const x = shaders.get(id);
      gl.compileShader(x.h);
      if (gl.getShaderParameter(x.h, gl.COMPILE_STATUS)) return;
      gl.shaderSource(x.h, translate(looseNumbers(x.src), x.t));
      gl.compileShader(x.h);
    },
    shaderi: (id, p) => (p === gl.COMPILE_STATUS ? +gl.getShaderParameter(shaders.get(id).h, p) : 0),
    shaderLog: id => gl.getShaderInfoLog(shaders.get(id).h) || '',
    deleteShader(id) {
      const x = shaders.get(id);
      if (x) {
        gl.deleteShader(x.h);
        shaders.delete(id);
      }
    },
    createProgram() {
      const id = nextId++;
      progs.set(id, { h: gl.createProgram(), locs: [] });
      return id;
    },
    attachShader(p, x) {
      const program = progs.get(p),
        shader = shaders.get(x);
      program.defaults = (program.defaults || []).concat(shader.defaults || []);
      gl.attachShader(program.h, shader.h);
    },
    linkProgram(id) {
      const h = progs.get(id).h;
      gl.bindAttribLocation(h, 0, 'Position');
      gl.bindAttribLocation(h, 1, 'UV0');
      gl.bindAttribLocation(h, 2, 'Color');
      gl.linkProgram(h);
      const defaults = progs.get(id).defaults;
      if (!defaults || !defaults.length || !gl.getProgramParameter(h, gl.LINK_STATUS)) return;
      gl.useProgram(h);
      for (const d of defaults) gl[`uniform${d.value.length}fv`](gl.getUniformLocation(h, d.name), d.value);
      gl.useProgram(prog ? prog.h : null);
    },
    programi: (id, p) => (p === 35714 ? +gl.getProgramParameter(progs.get(id).h, p) : 0),
    programLog: id => gl.getProgramInfoLog(progs.get(id).h) || '',
    deleteProgram(id) {
      const p = progs.get(id);
      if (!p) return;
      if (user === p) user = null;
      if (prog === p) {
        gl.useProgram(null);
        prog = null;
      }
      gl.deleteProgram(p.h);
      progs.delete(id);
    },
    useProgram(id) {
      user = progs.get(id) || null;
      if (user && prog !== user) {
        gl.useProgram(user.h);
        prog = user;
      }
    },
    uniformLoc(id, n) {
      const p = progs.get(id),
        l = gl.getUniformLocation(p.h, n);
      return l ? p.locs.push(l) - 1 : -1;
    },
    attribLoc: (id, n) => gl.getAttribLocation(progs.get(id).h, n),
    uniform1i(l, v) {
      if (user && l >= 0) gl.uniform1i(user.locs[l], v);
    },
    uniformfv(k, l, a, n) {
      if (!user || l < 0) return;
      const v = floats(a, n),
        u = user.locs[l];
      k === 1
        ? gl.uniform1fv(u, v)
        : k === 2
          ? gl.uniform2fv(u, v)
          : k === 3
            ? gl.uniform3fv(u, v)
            : k === 4
              ? gl.uniform4fv(u, v)
              : k === 12
                ? gl.uniformMatrix2fv(u, false, v)
                : k === 13
                  ? gl.uniformMatrix3fv(u, false, v)
                  : gl.uniformMatrix4fv(u, false, v);
    },
    uniformiv(k, l, a, n) {
      if (!user || l < 0) return;
      const v = new Int32Array(MEM.u8().buffer, a, n),
        u = user.locs[l];
      k === 1
        ? gl.uniform1iv(u, v)
        : k === 2
          ? gl.uniform2iv(u, v)
          : k === 3
            ? gl.uniform3iv(u, v)
            : gl.uniform4iv(u, v);
    },
    pushAttrib: rec(m => {
      attribs.push(m & 8256 ? [new Set(on), texOn.slice()] : null);
    }),
    popAttrib: rec(() => {
      const x = attribs.pop();
      if (!x) return;
      for (const c of [...on]) if (!x[0].has(c)) cap(c, false);
      for (const c of x[0]) if (!on.has(c)) cap(c, true);
      for (let i = 0; i < 8; i++) texOn[i] = x[1][i];
    }),
    copyTexSub(l, xo, yo, x, y, w, h) {
      gl.copyTexSubImage2D(gl.TEXTURE_2D, l, xo, yo, x, y, w, h);
    },

    getFloat(p, a) {
      const s = p === 2982 ? mv : p === 2983 ? proj : p === 2984 ? texm[unit] : null;
      if (s) MEM.f32().set(s.s[s.i], a >> 2);
    },
    readPixels(x, y, w, h, fmt, addr) {
      const a = new Uint8Array(w * h * 4);
      gl.readPixels(x, y, w, h, gl.RGBA, gl.UNSIGNED_BYTE, a);
      const n = fmt === 6407 || fmt === 32992 ? 3 : 4,
        swap = fmt === 32992 || fmt === 32993;
      const r = MEM.u8().subarray(addr, addr + w * h * n);
      for (let i = 0, j = 0; i < a.length; i += 4, j += n) {
        r[j] = a[i + (swap ? 2 : 0)];
        r[j + 1] = a[i + 1];
        r[j + 2] = a[i + (swap ? 0 : 2)];
        if (n === 4) r[j + 3] = a[i + 3];
      }
    },
  };
  const calm = new Set(
    (
      'stats lists textures sizes gl init begin texCoord vertex end selectBuffer initNames pushName popName loadName multMatrix ' +
      'getInt getInts texLevel clientActive client pointer drawArrays genLists newList callList deleteLists freeList genTexture getTexParam pixelStore genBuffer bindBuffer getFloat attribLoc ' +
      'uniformLoc enable disable texParam color normal multiTex texEnvv texGenv fogv matrixMode loadIdentity push pop translate scale rotate ortho perspective bindTexture activeTexture'
    ).split(' '),
  );
  for (const [k, f] of Object.entries(api))
    if (typeof f === 'function' && !calm.has(k))
      api[k] = (...a) => {
        if (!compiling || k === 'endList') flush();
        return f(...a);
      };
  return api;
})();
