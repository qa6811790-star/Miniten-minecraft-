import React from 'react';
import { MINA_PORTRAIT_URL } from '../../data/minaData';

interface LivingPortraitProps {
  contactHovered: boolean;
}

type HairColorMode = 0 | 1 | 2 | 3; // 0: natural, 1: pink, 2: blue, 3: blonde

interface HairPalette {
  shadow: [number, number, number];
  mid: [number, number, number];
  high: [number, number, number];
}

// 3-stop glossy 3D hair ramps preserving strand creases & specular sheen
const HAIR_PALETTES: Record<HairColorMode, HairPalette> = {
  0: {
    shadow: [0.05, 0.03, 0.02],
    mid: [0.22, 0.14, 0.10],
    high: [0.58, 0.46, 0.38],
  },
  1: {
    // Sakura pink
    shadow: [0.35, 0.04, 0.23],
    mid: [0.92, 0.24, 0.58],
    high: [1.0, 0.77, 0.89],
  },
  2: {
    // Electric cobalt blue (matches reference portrait)
    shadow: [0.015, 0.08, 0.43],
    mid: [0.047, 0.32, 0.95],
    high: [0.42, 0.71, 1.0],
  },
  3: {
    // Luminous golden blonde
    shadow: [0.38, 0.24, 0.055],
    mid: [0.88, 0.69, 0.27],
    high: [1.0, 0.95, 0.72],
  },
};

const GRID = 26;
const FIXED_DT = 1 / 240;
const MIN_GAP = 0.012;
const PULL_RADIUS = 0.34;
const MAX_PULL = 0.24;
const IDLE_DELAY_MS = 30000;

const VERT_SRC = `
attribute vec2 aPos;
attribute vec2 aUv;
varying vec2 vUv;
void main() {
  vUv = aUv;
  gl_Position = vec4(aPos, 0.0, 1.0);
}
`;

const FRAG_SRC = `
precision mediump float;
uniform sampler2D uTex;
uniform vec3 uHairShadow;
uniform vec3 uHairMid;
uniform vec3 uHairHigh;
uniform float uTintMix;
uniform float uWarmth;
uniform float uBlink;
varying vec2 vUv;

void main() {
  vec4 tex = texture2D(uTex, vUv);
  if (tex.a < 0.01) discard;
  vec3 col = tex.rgb;

  if (uTintMix > 0.001) {
    float lum = dot(col, vec3(0.299, 0.587, 0.114));

    // Exclude warm peach/pink skin tones cleanly
    float warmSkin = (col.r - col.b) * smoothstep(0.22, 0.42, lum);
    float notSkin = 1.0 - smoothstep(0.09, 0.20, warmSkin);

    // Exclude inner face oval (eyes, eyebrows, nose, lips, chin) while keeping crown & bangs
    vec2 faceDelta = (vUv - vec2(0.50, 0.545)) / vec2(0.165, 0.185);
    float faceOval = smoothstep(0.76, 1.06, length(faceDelta));

    // Extra protection for dark eyebrows & eyelashes inside upper eye band
    vec2 eyeBand = (vUv - vec2(0.50, 0.495)) / vec2(0.145, 0.095);
    float notEyes = smoothstep(0.82, 1.08, length(eyeBand));

    // Extra protection for pearl earrings (bright low-saturation spheres on lower sides)
    float leftPearl = smoothstep(0.036, 0.058, length((vUv - vec2(0.328, 0.62)) * vec2(1.0, 1.0)));
    float rightPearl = smoothstep(0.036, 0.058, length((vUv - vec2(0.672, 0.62)) * vec2(1.0, 1.0)));
    float notPearls = mix(1.0, leftPearl * rightPearl, smoothstep(0.45, 0.72, lum));

    // Lower jaw/neck shadow exclusion so bottom curls color cleanly without tinting chin
    float belowChin = smoothstep(0.69, 0.76, vUv.y);
    float upperCrown = 1.0 - smoothstep(0.26, 0.37, vUv.y);
    float bangArea = smoothstep(0.36, 0.26, vUv.y) * smoothstep(0.22, 0.34, 1.0 - warmSkin);

    float geoMask = max(max(faceOval * notEyes, belowChin), max(upperCrown, bangArea));
    // Reject very bright background halo fringes if any
    float hairDark = 1.0 - smoothstep(0.44, 0.78, lum);
    float hairMask = clamp(geoMask * notSkin * notPearls * mix(hairDark, 1.0, 0.28), 0.0, 1.0);

    // Map original brown hair luminance onto 3-stop glossy colored ramp
    float t = clamp(pow(clamp(lum * 3.1, 0.0, 1.0), 0.78), 0.0, 1.0);
    vec3 dyed = t < 0.55
      ? mix(uHairShadow, uHairMid, t / 0.55)
      : mix(uHairMid, uHairHigh, (t - 0.55) / 0.45);

    col = mix(col, dyed, hairMask * uTintMix);
  }

  // Subtle contact-hover warmth without double overlays
  col = mix(col, col * vec3(1.06, 0.97, 1.02), uWarmth * 0.45);
  col *= (1.0 - uBlink * 0.08);
  gl_FragColor = vec4(col, tex.a);
}
`;

function compileShader(gl: WebGLRenderingContext, type: number, source: string) {
  const shader = gl.createShader(type);
  if (!shader) return null;
  gl.shaderSource(shader, source);
  gl.compileShader(shader);
  if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) {
    gl.deleteShader(shader);
    return null;
  }
  return shader;
}

export function LivingPortrait({ contactHovered }: LivingPortraitProps) {
  const innerRef = React.useRef<HTMLDivElement | null>(null);
  const canvasRef = React.useRef<HTMLCanvasElement | null>(null);
  const imgRef = React.useRef<HTMLImageElement | null>(null);
  const flyRef = React.useRef<SVGSVGElement | null>(null);
  const handRef = React.useRef<SVGSVGElement | null>(null);

  const contactHoverRef = React.useRef(contactHovered);
  React.useEffect(() => {
    contactHoverRef.current = contactHovered;
  }, [contactHovered]);

  const [webglReady, setWebglReady] = React.useState(false);

  React.useEffect(() => {
    const inner = innerRef.current;
    const canvas = canvasRef.current;
    const fly = flyRef.current;
    const hand = handRef.current;
    if (!inner || !canvas) return;

    const prefersReducedMotion =
      typeof window !== 'undefined' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    const count = (GRID + 1) * (GRID + 1);
    const restX = new Float32Array(count);
    const restY = new Float32Array(count);
    const posX = new Float32Array(count);
    const posY = new Float32Array(count);
    const velX = new Float32Array(count);
    const velY = new Float32Array(count);
    const uvs = new Float32Array(count * 2);
    const verts = new Float32Array(count * 2);

    // Canvas spans 170% (-35%..135%) so the mesh occupies [-1/1.7 .. 1/1.7] in clip space
    const span = 1 / 1.7;
    for (let r = 0; r <= GRID; r++) {
      for (let c = 0; c <= GRID; c++) {
        const i = r * (GRID + 1) + c;
        const u = c / GRID;
        const v = r / GRID;
        const x = (u * 2 - 1) * span;
        const y = (1 - v * 2) * span;
        restX[i] = x;
        restY[i] = y;
        posX[i] = x;
        posY[i] = y;
        uvs[i * 2] = u;
        uvs[i * 2 + 1] = v;
      }
    }

    const indices: number[] = [];
    for (let r = 0; r < GRID; r++) {
      for (let c = 0; c < GRID; c++) {
        const a = r * (GRID + 1) + c;
        const b = a + 1;
        const d = a + (GRID + 1);
        const e = d + 1;
        indices.push(a, d, b, b, d, e);
      }
    }

    // Attempt WebGL context setup
    const gl = canvas.getContext('webgl', {
      alpha: true,
      antialias: true,
      premultipliedAlpha: true,
    });
    let program: WebGLProgram | null = null;
    let posBuffer: WebGLBuffer | null = null;
    let uHairShadowLoc: WebGLUniformLocation | null = null;
    let uHairMidLoc: WebGLUniformLocation | null = null;
    let uHairHighLoc: WebGLUniformLocation | null = null;
    let uTintMixLoc: WebGLUniformLocation | null = null;
    let uWarmthLoc: WebGLUniformLocation | null = null;
    let uBlinkLoc: WebGLUniformLocation | null = null;
    let glActive = false;

    const loadTexture = (img: HTMLImageElement) => {
      if (!gl || !program) return;
      try {
        const tex = gl.createTexture();
        if (!tex) return;
        gl.bindTexture(gl.TEXTURE_2D, tex);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, img);
        glActive = true;
        setWebglReady(true);
      } catch {
        // Fallback gracefully to the DOM <img> if CORS prevents WebGL texture upload
        glActive = false;
        setWebglReady(false);
      }
    };

    if (gl) {
      const vs = compileShader(gl, gl.VERTEX_SHADER, VERT_SRC);
      const fs = compileShader(gl, gl.FRAGMENT_SHADER, FRAG_SRC);
      if (vs && fs) {
        program = gl.createProgram();
        if (program) {
          gl.attachShader(program, vs);
          gl.attachShader(program, fs);
          gl.linkProgram(program);
          if (gl.getProgramParameter(program, gl.LINK_STATUS)) {
            gl.useProgram(program);
            posBuffer = gl.createBuffer();
            const uvBuffer = gl.createBuffer();
            const idxBuffer = gl.createBuffer();

            gl.bindBuffer(gl.ARRAY_BUFFER, uvBuffer);
            gl.bufferData(gl.ARRAY_BUFFER, uvs, gl.STATIC_DRAW);
            const aUv = gl.getAttribLocation(program, 'aUv');
            gl.enableVertexAttribArray(aUv);
            gl.vertexAttribPointer(aUv, 2, gl.FLOAT, false, 0, 0);

            gl.bindBuffer(gl.ARRAY_BUFFER, posBuffer);
            gl.bufferData(gl.ARRAY_BUFFER, verts, gl.DYNAMIC_DRAW);
            const aPos = gl.getAttribLocation(program, 'aPos');
            gl.enableVertexAttribArray(aPos);
            gl.vertexAttribPointer(aPos, 2, gl.FLOAT, false, 0, 0);

            gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, idxBuffer);
            gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, new Uint16Array(indices), gl.STATIC_DRAW);

            uHairShadowLoc = gl.getUniformLocation(program, 'uHairShadow');
            uHairMidLoc = gl.getUniformLocation(program, 'uHairMid');
            uHairHighLoc = gl.getUniformLocation(program, 'uHairHigh');
            uTintMixLoc = gl.getUniformLocation(program, 'uTintMix');
            uWarmthLoc = gl.getUniformLocation(program, 'uWarmth');
            uBlinkLoc = gl.getUniformLocation(program, 'uBlink');

            const texImg = new Image();
            texImg.crossOrigin = 'anonymous';
            texImg.referrerPolicy = 'no-referrer';
            texImg.onload = () => loadTexture(texImg);
            texImg.src = MINA_PORTRAIT_URL;
          }
        }
      }
    }

    // Physics & interaction state
    let pointerDown = false;
    let grabU = 0.5;
    let grabV = 0.5;
    let pullDX = 0;
    let pullDY = 0;
    let downX = 0;
    let downY = 0;
    let lastMoveX = 0;
    let lastMoveTime = performance.now();
    let windForce = 0;
    let leanX = 0;
    let leanY = 0;
    let targetLeanX = 0;
    let targetLeanY = 0;
    let scrollLean = 0;
    let hairMode: HairColorMode = 0;
    let curMix = 0;
    const curShadow: [number, number, number] = [...HAIR_PALETTES[0].shadow];
    const curMid: [number, number, number] = [...HAIR_PALETTES[0].mid];
    const curHigh: [number, number, number] = [...HAIR_PALETTES[0].high];
    let warmth = 0;
    let blinkPulse = 0;
    let nextBlinkAt = performance.now() + 2600;
    let lastInputAt = performance.now();
    let idleAct: 'none' | 'fly' | 'hand' = 'none';
    let idleActStart = 0;
    let pullTimestamps: number[] = [];
    let shakePulse = 0;

    const endIdle = () => {
      lastInputAt = performance.now();
      if (idleAct !== 'none') {
        idleAct = 'none';
        if (fly) fly.style.opacity = '0';
        if (hand) {
          hand.style.opacity = '0';
          hand.classList.remove('grabbing');
        }
      }
    };

    const toLocalUV = (clientX: number, clientY: number) => {
      const rect = inner.getBoundingClientRect();
      return {
        u: (clientX - rect.left) / Math.max(1, rect.width),
        v: (clientY - rect.top) / Math.max(1, rect.height),
        rect,
      };
    };

    const handleWindowMove = (e: PointerEvent) => {
      const now = performance.now();
      endIdle();

      const dxScreen = e.clientX - lastMoveX;
      const dt = Math.max(8, now - lastMoveTime);
      const speed = Math.abs(dxScreen) / dt;
      if (speed > 2.2) {
        windForce = Math.max(-0.18, Math.min(0.18, dxScreen * 0.0028));
      }
      lastMoveX = e.clientX;
      lastMoveTime = now;

      const cx = window.innerWidth / 2;
      const cy = window.innerHeight / 2;
      targetLeanX = ((e.clientX - cx) / Math.max(1, cx)) * 10;
      targetLeanY = ((e.clientY - cy) / Math.max(1, cy)) * 6;

      if (pointerDown) {
        const { rect } = toLocalUV(e.clientX, e.clientY);
        const rawDX = ((e.clientX - downX) / Math.max(1, rect.width)) * 2 * span;
        const rawDY = -((e.clientY - downY) / Math.max(1, rect.height)) * 2 * span;
        const mag = Math.hypot(rawDX, rawDY);
        if (mag > MAX_PULL) {
          pullDX = (rawDX / mag) * MAX_PULL;
          pullDY = (rawDY / mag) * MAX_PULL;
        } else {
          pullDX = rawDX;
          pullDY = rawDY;
        }
      }
    };

    const handleDown = (e: PointerEvent) => {
      endIdle();
      const { u, v } = toLocalUV(e.clientX, e.clientY);
      pointerDown = true;
      grabU = Math.max(0.05, Math.min(0.95, u));
      grabV = Math.max(0.05, Math.min(0.95, v));
      downX = e.clientX;
      downY = e.clientY;
      pullDX = 0;
      pullDY = 0;
      inner.style.transition = 'transform 0.12s ease-out';
    };

    const handleUp = () => {
      if (!pointerDown) return;
      const draggedDist = Math.hypot(pullDX, pullDY);
      pointerDown = false;
      inner.style.transition = 'transform 0.6s ease-in-out';

      if (draggedDist < 0.018) {
        // Quick tap: hair region (crown, sides, and bottom curls) cycles natural -> pink -> blue -> blonde
        const isHairTap =
          grabV < 0.34 ||
          grabV > 0.72 ||
          grabU < 0.34 ||
          grabU > 0.66;
        if (isHairTap) {
          hairMode = ((hairMode + 1) % 4) as HairColorMode;
          blinkPulse = 0.65;
        } else {
          // Gentle tap ripple
          const idx = Math.round(grabV * GRID) * (GRID + 1) + Math.round(grabU * GRID);
          if (idx >= 0 && idx < count) {
            velY[idx] -= 1.2;
          }
          blinkPulse = 1;
        }
      } else {
        const now = performance.now();
        pullTimestamps = [...pullTimestamps.filter((t) => now - t < 14000), now];
        if (pullTimestamps.length >= 5) {
          shakePulse = pullTimestamps.length >= 8 ? 1.2 : 0.75;
        }
      }
      pullDX = 0;
      pullDY = 0;
    };

    const handleScroll = () => {
      endIdle();
      scrollLean = Math.min(8, window.scrollY * 0.015);
    };

    inner.addEventListener('pointerdown', handleDown);
    window.addEventListener('pointermove', handleWindowMove, { passive: true });
    window.addEventListener('pointerup', handleUp);
    window.addEventListener('scroll', handleScroll, { passive: true });

    const resize = () => {
      const rect = canvas.getBoundingClientRect();
      const dpr = Math.min(2, window.devicePixelRatio || 1);
      const w = Math.max(1, Math.round(rect.width * dpr));
      const h = Math.max(1, Math.round(rect.height * dpr));
      if (canvas.width !== w || canvas.height !== h) {
        canvas.width = w;
        canvas.height = h;
      }
      if (gl) {
        gl.viewport(0, 0, w, h);
      }
    };
    resize();
    window.addEventListener('resize', resize, { passive: true });

    let rafId = 0;
    let lastFrame = performance.now();
    let accumulator = 0;

    const stepPhysics = (now: number) => {
      const stiffness = 135;
      const damping = 12.5;
      const neighborStiff = 48;

      windForce *= 0.96;
      const grabX = (grabU * 2 - 1) * span;
      const grabY = (1 - grabV * 2) * span;

      // Idle ghost hand tugging cheek after 30s inactivity
      let ghostPullX = 0;
      let ghostPullY = 0;
      let ghostU = 0.72;
      let ghostV = 0.56;
      if (!prefersReducedMotion && idleAct === 'hand') {
        const elapsed = (now - idleActStart) / 1000;
        const amt = Math.sin(Math.min(1, elapsed / 2.2) * Math.PI) * 0.095;
        ghostPullX = amt;
        ghostPullY = -amt * 0.25;
      }

      for (let r = 0; r <= GRID; r++) {
        for (let c = 0; c <= GRID; c++) {
          const i = r * (GRID + 1) + c;
          let fx = (restX[i] - posX[i]) * stiffness;
          let fy = (restY[i] - posY[i]) * stiffness;

          // Gentle neighbor cohesion
          if (c > 0) {
            const left = i - 1;
            fx += (posX[left] - posX[i] + (restX[i] - restX[left])) * neighborStiff * 0.25;
            fy += (posY[left] - posY[i] + (restY[i] - restY[left])) * neighborStiff * 0.25;
          }
          if (c < GRID) {
            const right = i + 1;
            fx += (posX[right] - posX[i] + (restX[i] - restX[right])) * neighborStiff * 0.25;
            fy += (posY[right] - posY[i] + (restY[i] - restY[right])) * neighborStiff * 0.25;
          }
          if (r > 0) {
            const up = i - (GRID + 1);
            fx += (posX[up] - posX[i] + (restX[i] - restX[up])) * neighborStiff * 0.25;
            fy += (posY[up] - posY[i] + (restY[i] - restY[up])) * neighborStiff * 0.25;
          }
          if (r < GRID) {
            const down = i + (GRID + 1);
            fx += (posX[down] - posX[i] + (restX[i] - restX[down])) * neighborStiff * 0.25;
            fy += (posY[down] - posY[i] + (restY[i] - restY[down])) * neighborStiff * 0.25;
          }

          // Wind effect mainly touches outer hair band
          const distCenter = Math.hypot(restX[i], restY[i] - 0.05);
          if (distCenter > 0.14) {
            fx += windForce * 14 * Math.min(1, (distCenter - 0.14) * 3.5);
          }

          // Active user dough pull
          if (pointerDown) {
            const d = Math.hypot(restX[i] - grabX, restY[i] - grabY);
            if (d < PULL_RADIUS) {
              const falloff = Math.pow(1 - d / PULL_RADIUS, 2);
              const targetX = restX[i] + pullDX * falloff;
              const targetY = restY[i] + pullDY * falloff;
              fx += (targetX - posX[i]) * 260;
              fy += (targetY - posY[i]) * 260;
            }
          } else if (ghostPullX !== 0 || ghostPullY !== 0) {
            const gx = (ghostU * 2 - 1) * span;
            const gy = (1 - ghostV * 2) * span;
            const d = Math.hypot(restX[i] - gx, restY[i] - gy);
            if (d < PULL_RADIUS * 0.9) {
              const falloff = Math.pow(1 - d / (PULL_RADIUS * 0.9), 2);
              fx += (restX[i] + ghostPullX * falloff - posX[i]) * 180;
              fy += (restY[i] + ghostPullY * falloff - posY[i]) * 180;
            }
          }

          velX[i] = (velX[i] + fx * FIXED_DT) * Math.exp(-damping * FIXED_DT);
          velY[i] = (velY[i] + fy * FIXED_DT) * Math.exp(-damping * FIXED_DT);
          posX[i] += velX[i] * FIXED_DT;
          posY[i] += velY[i] * FIXED_DT;
        }
      }

      // Untangle step: enforce strict row/col monotonic order with MIN_GAP so sheet NEVER folds
      for (let r = 0; r <= GRID; r++) {
        for (let c = 1; c <= GRID; c++) {
          const prev = r * (GRID + 1) + (c - 1);
          const curr = prev + 1;
          if (posX[curr] < posX[prev] + MIN_GAP) {
            const mid = (posX[curr] + posX[prev]) * 0.5;
            posX[prev] = mid - MIN_GAP * 0.5;
            posX[curr] = mid + MIN_GAP * 0.5;
          }
        }
      }
      for (let r = 1; r <= GRID; r++) {
        for (let c = 0; c <= GRID; c++) {
          const prev = (r - 1) * (GRID + 1) + c;
          const curr = prev + (GRID + 1);
          if (posY[curr] > posY[prev] - MIN_GAP) {
            const mid = (posY[curr] + posY[prev]) * 0.5;
            posY[prev] = mid + MIN_GAP * 0.5;
            posY[curr] = mid - MIN_GAP * 0.5;
          }
        }
      }
    };

    const tick = (now: number) => {
      const dt = Math.min(0.05, (now - lastFrame) / 1000);
      lastFrame = now;

      // Subtle breathing & lean
      leanX += (targetLeanX - leanX) * 0.08;
      leanY += (targetLeanY + scrollLean - leanY) * 0.08;
      shakePulse *= 0.92;
      const breathY = prefersReducedMotion ? 0 : Math.sin(now * 0.0018) * 3.5;
      const shakeX = shakePulse > 0.03 ? Math.sin(now * 0.07) * shakePulse * 6 : 0;

      inner.style.transform = `translate3d(${leanX + shakeX}px, ${leanY + breathY}px, 0) rotate(${leanX * 0.14}deg)`;

      // Periodic blink pulse
      if (now >= nextBlinkAt) {
        blinkPulse = 1;
        nextBlinkAt = now + 2200 + Math.random() * 3400;
      }
      blinkPulse *= 0.85;

      warmth += ((contactHoverRef.current ? 1 : 0) - warmth) * 0.1;

      // Idle acts start only after 30s without input
      if (!prefersReducedMotion && idleAct === 'none' && now - lastInputAt > IDLE_DELAY_MS) {
        idleAct = Math.random() > 0.5 ? 'fly' : 'hand';
        idleActStart = now;
      }

      if (fly && idleAct === 'fly') {
        const t = (now - idleActStart) / 1000;
        if (t > 4.2) {
          idleAct = 'none';
          lastInputAt = now;
          fly.style.opacity = '0';
        } else {
          const xPct = 50 + Math.cos(t * 2.2) * (t < 2.2 ? 22 * (1 - t / 2.2) : 0);
          const yPct = 49 + Math.sin(t * 3.4) * (t < 2.2 ? 12 * (1 - t / 2.2) : 0);
          fly.style.left = `${xPct}%`;
          fly.style.top = `${yPct}%`;
          fly.style.opacity = '1';
        }
      }

      if (hand && idleAct === 'hand') {
        const t = (now - idleActStart) / 1000;
        if (t > 2.6) {
          idleAct = 'none';
          lastInputAt = now;
          hand.style.opacity = '0';
          hand.classList.remove('grabbing');
        } else {
          const pullPx = Math.sin(Math.min(1, t / 2.2) * Math.PI) * 9;
          hand.style.left = `${72 + pullPx}%`;
          hand.style.top = '56%';
          hand.style.opacity = '1';
          if (t > 0.3 && t < 1.9) hand.classList.add('grabbing');
          else hand.classList.remove('grabbing');
        }
      }

      // Fixed 1/240s timestep simulation
      accumulator += dt;
      let steps = 0;
      while (accumulator >= FIXED_DT && steps < 12) {
        stepPhysics(now);
        accumulator -= FIXED_DT;
        steps++;
      }

      // Smoothly interpolate hair ramp so color taps glide gracefully
      const targetPal = HAIR_PALETTES[hairMode];
      const targetMix = hairMode === 0 ? 0.0 : 1.0;
      const lerpRate = hairMode === 0 ? 0.14 : 0.18;
      curMix += (targetMix - curMix) * lerpRate;
      if (hairMode !== 0) {
        for (let k = 0; k < 3; k++) {
          curShadow[k] += (targetPal.shadow[k] - curShadow[k]) * lerpRate;
          curMid[k] += (targetPal.mid[k] - curMid[k]) * lerpRate;
          curHigh[k] += (targetPal.high[k] - curHigh[k]) * lerpRate;
        }
      }

      if (gl && glActive && program && posBuffer) {
        for (let i = 0; i < count; i++) {
          verts[i * 2] = posX[i];
          verts[i * 2 + 1] = posY[i];
        }
        gl.clearColor(0, 0, 0, 0);
        gl.clear(gl.COLOR_BUFFER_BIT);
        gl.bindBuffer(gl.ARRAY_BUFFER, posBuffer);
        gl.bufferSubData(gl.ARRAY_BUFFER, 0, verts);
        gl.uniform3f(uHairShadowLoc, curShadow[0], curShadow[1], curShadow[2]);
        gl.uniform3f(uHairMidLoc, curMid[0], curMid[1], curMid[2]);
        gl.uniform3f(uHairHighLoc, curHigh[0], curHigh[1], curHigh[2]);
        gl.uniform1f(uTintMixLoc, curMix);
        gl.uniform1f(uWarmthLoc, warmth);
        gl.uniform1f(uBlinkLoc, blinkPulse);
        gl.drawElements(gl.TRIANGLES, indices.length, gl.UNSIGNED_SHORT, 0);
      }

      rafId = requestAnimationFrame(tick);
    };

    rafId = requestAnimationFrame(tick);

    return () => {
      cancelAnimationFrame(rafId);
      inner.removeEventListener('pointerdown', handleDown);
      window.removeEventListener('pointermove', handleWindowMove);
      window.removeEventListener('pointerup', handleUp);
      window.removeEventListener('scroll', handleScroll);
      window.removeEventListener('resize', resize);
    };
  }, []);

  return (
    <div className="hero-portrait-wrap" id="magnetWrap">
      <div
        className="hero-portrait-inner fade-in"
        id="magnetInner"
        ref={innerRef}
        style={{ '--fade-y': '30px' } as React.CSSProperties}
        data-delay="600"
      >
        <img
          ref={imgRef}
          id="faceFallback"
          src={MINA_PORTRAIT_URL}
          alt="Mina 3D interactive portrait"
          referrerPolicy="no-referrer"
          style={{ opacity: webglReady ? 0 : 1 }}
        />
        <canvas ref={canvasRef} id="faceGl" aria-hidden="true" />
        <div id="faceProps" aria-hidden="true">
          <svg ref={flyRef} id="faceFly" viewBox="0 0 32 32">
            <path
              className="wing"
              d="M15 15C12 9.500 4.500 8.500 2 13c2.500 4.500 10 4.500 13 2z"
            />
            <path
              className="wing r"
              d="M17 15c3-5.500 10.500-6.500 13-2-2.500 4.500-10 4.500-13 2z"
            />
            <ellipse cx="16" cy="19.500" rx="4" ry="6.500" />
            <circle cx="16" cy="11.500" r="3.300" />
          </svg>
          <svg ref={handRef} id="faceHand" viewBox="0 0 32 32">
            <path
              className="open"
              d="M10.500 16.500V8.200a1.800 1.800 0 0 1 3.600 0V14v-8a1.800 1.800 0 0 1 3.600 0V14 7a1.800 1.800 0 0 1 3.600 0v8-5a1.800 1.800 0 0 1 3.600 0v10.500c0 5-3.400 8.500-8.400 8.500-3.600 0-5.700-1.600-7.600-4.600l-3.500-5.600c-.6-1 .1-2.200 1.200-2.400 1-.2 1.900.2 2.600 1z"
            />
            <path
              className="grab"
              d="M10.500 17v-3.300a1.800 1.800 0 0 1 3.600 0V14v-1.800a1.800 1.800 0 0 1 3.600 0V14v-1.300a1.800 1.800 0 0 1 3.600 0V14v-.3a1.800 1.800 0 0 1 3.600 0v6.800c0 5-3.400 8.500-8.400 8.500-3.600 0-5.700-1.600-7.600-4.600l-2.300-3.700c-.6-1 .1-2.200 1.200-2.400 1-.2 1.900.2 2.700 1z"
            />
          </svg>
        </div>
      </div>
    </div>
  );
}
