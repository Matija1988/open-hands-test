/**
 * Canvas rendering for the sleigh game. Everything is drawn with paths — no
 * images, no external assets — in the palette the rest of the site uses: night
 * teal, gold leaf, cream paper and sealing-wax red.
 */

import type { Child, GameState, Present, Rock, Sparkle } from "./engine";
import { GROUND_Y, SANTA_X, VIEW_HEIGHT, VIEW_WIDTH } from "./engine";

const GOLD = "#f2cf7e";
const GOLD_DEEP = "#c99a3f";
const CREAM = "#f6f3e7";
const RED = "#c8352f";
const EVERGREEN = "#1f6f52";
const INK = "#0b1a26";

interface Star {
  x: number;
  y: number;
  r: number;
  phase: number;
}

interface House {
  width: number;
  height: number;
  roof: number;
  body: string;
  windows: { x: number; y: number; lit: boolean }[];
}

/** Deterministic PRNG so the sky and skyline look the same on every visit. */
function seeded(seed: number): () => number {
  let value = seed >>> 0;
  return () => {
    value += 0x6d2b79f5;
    let t = value;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function buildStars(): Star[] {
  const random = seeded(24);
  return Array.from({ length: 120 }, () => ({
    x: random() * VIEW_WIDTH,
    y: random() * (GROUND_Y - 120),
    r: 0.5 + random() * 1.5,
    phase: random() * Math.PI * 2,
  }));
}

function buildSkyline(): House[] {
  const random = seeded(77);
  const bodies = ["#0d2434", "#102b3c", "#0b202e", "#12303f"];
  const houses: House[] = [];
  for (let i = 0; i < 14; i += 1) {
    const width = 96 + random() * 84;
    const height = 88 + random() * 84;
    const windows: House["windows"] = [];
    const columns = Math.max(1, Math.floor(width / 44));
    for (let c = 0; c < columns; c += 1) {
      for (let row = 0; row < 2; row += 1) {
        if (random() > 0.45) continue;
        windows.push({ x: 18 + c * 42, y: 24 + row * 34, lit: random() > 0.35 });
      }
    }
    houses.push({
      width,
      height,
      roof: 22 + random() * 16,
      body: bodies[Math.floor(random() * bodies.length)],
      windows,
    });
  }
  return houses;
}

const STARS = buildStars();
const SKYLINE = buildSkyline();
const SKYLINE_WIDTH = SKYLINE.reduce((sum, house) => sum + house.width, 0);

export function drawScene(
  ctx: CanvasRenderingContext2D,
  state: GameState,
  reducedMotion: boolean,
): void {
  ctx.save();
  ctx.clearRect(0, 0, VIEW_WIDTH, VIEW_HEIGHT);

  if (state.time < state.shakeUntil && !reducedMotion) {
    const strength = (5 * (state.shakeUntil - state.time)) / 0.4;
    ctx.translate(
      Math.sin((state.time + state.shakeSeed) * 90) * strength,
      Math.cos((state.time + state.shakeSeed) * 70) * strength * 0.6,
    );
  }

  drawSky(ctx, state.time, reducedMotion);
  drawMoon(ctx, state.time);
  drawHills(ctx, state.distance * 0.12, 392, 26, "#0a2130", 320);
  drawHills(ctx, state.distance * 0.26, 418, 18, "#0d2736", 190);
  drawSkyline(ctx, state.distance * 0.5);
  drawSnowbank(ctx, state.distance);
  for (const child of state.children) drawChild(ctx, child, state.time, reducedMotion);
  for (const present of state.presents) drawPresent(ctx, present);
  for (const rock of state.rocks) drawRock(ctx, rock);
  drawSanta(ctx, state, reducedMotion);
  for (const sparkle of state.sparkles) drawSparkle(ctx, sparkle);
  drawVignette(ctx, state);

  ctx.restore();
}

function drawSky(ctx: CanvasRenderingContext2D, time: number, reducedMotion: boolean): void {
  const sky = ctx.createLinearGradient(0, 0, 0, VIEW_HEIGHT);
  sky.addColorStop(0, "#04121a");
  sky.addColorStop(0.45, "#0a2231");
  sky.addColorStop(0.78, "#123347");
  sky.addColorStop(1, "#17414f");
  ctx.fillStyle = sky;
  ctx.fillRect(0, 0, VIEW_WIDTH, VIEW_HEIGHT);

  const aurora = ctx.createRadialGradient(180, 120, 40, 180, 120, 420);
  aurora.addColorStop(0, "rgba(46, 140, 106, 0.22)");
  aurora.addColorStop(1, "rgba(46, 140, 106, 0)");
  ctx.fillStyle = aurora;
  ctx.fillRect(0, 0, VIEW_WIDTH, VIEW_HEIGHT);

  ctx.fillStyle = CREAM;
  for (const star of STARS) {
    ctx.globalAlpha = reducedMotion
      ? 0.8
      : 0.45 + 0.55 * Math.abs(Math.sin(time * 1.6 + star.phase));
    ctx.beginPath();
    ctx.arc(star.x, star.y, star.r, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.globalAlpha = 1;
}

function drawMoon(ctx: CanvasRenderingContext2D, time: number): void {
  const x = 772;
  const y = 104;
  const halo = ctx.createRadialGradient(x, y, 18, x, y, 120);
  halo.addColorStop(0, "rgba(242, 207, 126, 0.35)");
  halo.addColorStop(1, "rgba(242, 207, 126, 0)");
  ctx.fillStyle = halo;
  ctx.beginPath();
  ctx.arc(x, y, 120, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = "#f7e3ad";
  ctx.beginPath();
  ctx.arc(x, y, 44, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = "rgba(214, 186, 124, 0.5)";
  for (const [cx, cy, r] of [
    [x - 14, y - 8, 7],
    [x + 10, y + 12, 5],
    [x + 16, y - 16, 4],
  ]) {
    ctx.beginPath();
    ctx.arc(cx, cy, r, 0, Math.PI * 2);
    ctx.fill();
  }

  // A drifting contrail keeps the moon from looking pasted on.
  ctx.strokeStyle = "rgba(242, 207, 126, 0.18)";
  ctx.lineWidth = 2;
  ctx.beginPath();
  for (let i = 0; i < 40; i += 1) {
    const px = x - 60 - i * 9;
    const py = y + Math.sin(time * 0.6 + i * 0.4) * 8;
    if (i === 0) ctx.moveTo(px, py);
    else ctx.lineTo(px, py);
  }
  ctx.stroke();
}

function drawHills(
  ctx: CanvasRenderingContext2D,
  offset: number,
  baseline: number,
  amplitude: number,
  colour: string,
  wavelength: number,
): void {
  ctx.fillStyle = colour;
  ctx.beginPath();
  ctx.moveTo(0, VIEW_HEIGHT);
  for (let x = 0; x <= VIEW_WIDTH; x += 6) {
    const y =
      baseline -
      Math.sin((x + offset) / wavelength) * amplitude -
      Math.sin((x + offset) / (wavelength * 0.37)) * amplitude * 0.35;
    ctx.lineTo(x, y);
  }
  ctx.lineTo(VIEW_WIDTH, VIEW_HEIGHT);
  ctx.closePath();
  ctx.fill();
}

function drawSkyline(ctx: CanvasRenderingContext2D, distance: number): void {
  const base = GROUND_Y - 26;
  let x = -(distance % SKYLINE_WIDTH);
  for (const house of SKYLINE) {
    drawHouse(ctx, x, base, house);
    x += house.width;
    if (x > VIEW_WIDTH) break;
  }
}

function drawHouse(ctx: CanvasRenderingContext2D, x: number, base: number, house: House): void {
  const top = base - house.height;
  ctx.fillStyle = house.body;
  ctx.fillRect(x, top, house.width, house.height);

  ctx.fillStyle = "#16374a";
  ctx.beginPath();
  ctx.moveTo(x - 8, top + 2);
  ctx.lineTo(x + house.width / 2, top - house.roof);
  ctx.lineTo(x + house.width + 8, top + 2);
  ctx.closePath();
  ctx.fill();

  ctx.strokeStyle = "rgba(234, 242, 255, 0.75)";
  ctx.lineWidth = 4;
  ctx.lineCap = "round";
  ctx.beginPath();
  ctx.moveTo(x - 6, top + 1);
  ctx.lineTo(x + house.width / 2, top - house.roof + 1);
  ctx.lineTo(x + house.width + 6, top + 1);
  ctx.stroke();

  for (const window of house.windows) {
    const wx = x + window.x;
    const wy = top + window.y;
    if (window.lit) {
      const glow = ctx.createRadialGradient(wx + 7, wy + 8, 2, wx + 7, wy + 8, 30);
      glow.addColorStop(0, "rgba(242, 207, 126, 0.45)");
      glow.addColorStop(1, "rgba(242, 207, 126, 0)");
      ctx.fillStyle = glow;
      ctx.fillRect(wx - 22, wy - 20, 58, 56);
      ctx.fillStyle = "#f2cf7e";
    } else {
      ctx.fillStyle = "rgba(183, 198, 220, 0.16)";
    }
    ctx.fillRect(wx, wy, 14, 17);
  }
}

function drawSnowbank(ctx: CanvasRenderingContext2D, distance: number): void {
  const drift = distance * 0.35;
  const snow = ctx.createLinearGradient(0, GROUND_Y - 30, 0, VIEW_HEIGHT);
  snow.addColorStop(0, "#eaf2ff");
  snow.addColorStop(0.35, "#d3e2f5");
  snow.addColorStop(1, "#a9bdd6");
  ctx.fillStyle = snow;
  ctx.beginPath();
  ctx.moveTo(0, VIEW_HEIGHT);
  for (let x = 0; x <= VIEW_WIDTH; x += 6) {
    const y =
      GROUND_Y - 12 - Math.sin((x + drift) / 90) * 7 - Math.sin((x + drift) / 31) * 3;
    ctx.lineTo(x, y);
  }
  ctx.lineTo(VIEW_WIDTH, VIEW_HEIGHT);
  ctx.closePath();
  ctx.fill();

  ctx.strokeStyle = "rgba(255, 255, 255, 0.65)";
  ctx.lineWidth = 2;
  ctx.beginPath();
  for (let x = 0; x <= VIEW_WIDTH; x += 6) {
    const y = GROUND_Y - 20 - Math.sin((x + drift) / 90) * 7;
    if (x === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  }
  ctx.stroke();
}

function drawChild(
  ctx: CanvasRenderingContext2D,
  child: Child,
  time: number,
  reducedMotion: boolean,
): void {
  const good = child.kind === "good";
  const bob = reducedMotion ? 0 : Math.sin(time * 2 + child.phase) * 1.5;
  const cheer = child.mood === "cheer" && !reducedMotion ? Math.abs(Math.sin(time * 9)) * 7 : 0;
  const angryShake = child.mood === "angry" && !reducedMotion ? Math.sin(time * 26) * 2 : 0;
  const x = child.x + angryShake;
  const y = child.y + bob - cheer;

  ctx.save();

  ctx.fillStyle = "rgba(11, 26, 38, 0.22)";
  ctx.beginPath();
  ctx.ellipse(x, child.y + 3, 15, 4, 0, 0, Math.PI * 2);
  ctx.fill();

  if (good) {
    const halo = ctx.createRadialGradient(x, y - 22, 4, x, y - 22, 46);
    halo.addColorStop(0, "rgba(242, 207, 126, 0.32)");
    halo.addColorStop(1, "rgba(242, 207, 126, 0)");
    ctx.fillStyle = halo;
    ctx.beginPath();
    ctx.arc(x, y - 22, 46, 0, Math.PI * 2);
    ctx.fill();
  }

  const coat = good ? EVERGREEN : "#4a3f66";
  const coatDark = good ? "#15503a" : "#372e4d";

  ctx.strokeStyle = coatDark;
  ctx.lineWidth = 4;
  ctx.lineCap = "round";
  ctx.beginPath();
  ctx.moveTo(x - 5, y - 16);
  ctx.lineTo(x - 6, y);
  ctx.moveTo(x + 5, y - 16);
  ctx.lineTo(x + 6, y);
  ctx.stroke();

  ctx.fillStyle = coat;
  ctx.beginPath();
  ctx.moveTo(x - 10, y - 34);
  ctx.lineTo(x + 10, y - 34);
  ctx.lineTo(x + 8, y - 14);
  ctx.lineTo(x - 8, y - 14);
  ctx.closePath();
  ctx.fill();

  ctx.strokeStyle = coat;
  ctx.lineWidth = 4;
  ctx.beginPath();
  if (good) {
    const wave = reducedMotion ? 0 : Math.sin(time * 6 + child.phase) * 3;
    ctx.moveTo(x - 9, y - 31);
    ctx.lineTo(x - 16, y - 44 - wave);
    ctx.moveTo(x + 9, y - 31);
    ctx.lineTo(x + 16, y - 44 + wave);
  } else {
    ctx.moveTo(x - 9, y - 30);
    ctx.lineTo(x - 13, y - 20);
    ctx.moveTo(x + 9, y - 30);
    ctx.lineTo(x + 13, y - 20);
  }
  ctx.stroke();

  ctx.fillStyle = "#f0c9a4";
  ctx.beginPath();
  ctx.arc(x, y - 41, 8, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = good ? RED : "#2f2a3d";
  ctx.beginPath();
  ctx.moveTo(x - 8, y - 45);
  ctx.lineTo(x, y - 55);
  ctx.lineTo(x + 8, y - 45);
  ctx.closePath();
  ctx.fill();
  ctx.fillStyle = CREAM;
  ctx.fillRect(x - 8, y - 47, 16, 3);
  ctx.beginPath();
  ctx.arc(x, y - 56, 2.5, 0, Math.PI * 2);
  ctx.fill();

  if (good) {
    const pulse = reducedMotion ? 0.8 : 0.6 + 0.4 * Math.abs(Math.sin(time * 3 + child.phase));
    drawStar(ctx, x, y - 72, 6, GOLD, pulse);
  } else {
    const windingUp = child.throwAt > 0 && child.throwAt - time < 0.7;
    if (windingUp && !reducedMotion) {
      ctx.fillStyle = "rgba(200, 53, 47, 0.35)";
      ctx.beginPath();
      ctx.arc(x + 12, y - 34, 12, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.fillStyle = "#6f6b73";
    ctx.strokeStyle = "rgba(11, 26, 38, 0.55)";
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.arc(x + 15, y - (windingUp ? 46 : 30), 6, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();
  }

  ctx.restore();
}

function drawStar(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  radius: number,
  colour: string,
  alpha: number,
): void {
  ctx.save();
  ctx.globalAlpha = alpha;
  ctx.fillStyle = colour;
  ctx.beginPath();
  for (let i = 0; i < 10; i += 1) {
    const angle = (Math.PI / 5) * i - Math.PI / 2;
    const r = i % 2 === 0 ? radius : radius * 0.42;
    const px = x + Math.cos(angle) * r;
    const py = y + Math.sin(angle) * r;
    if (i === 0) ctx.moveTo(px, py);
    else ctx.lineTo(px, py);
  }
  ctx.closePath();
  ctx.fill();
  ctx.restore();
}

function drawPresent(ctx: CanvasRenderingContext2D, present: Present): void {
  ctx.save();
  ctx.translate(present.x, present.y);
  ctx.rotate(Math.sin(present.spin) * 0.25);

  ctx.fillStyle = RED;
  ctx.fillRect(-9, -8, 18, 16);
  ctx.fillStyle = "rgba(255, 255, 255, 0.18)";
  ctx.fillRect(-9, -8, 18, 4);
  ctx.fillStyle = GOLD;
  ctx.fillRect(-2, -8, 4, 16);
  ctx.fillRect(-9, -2, 18, 4);
  ctx.fillStyle = CREAM;
  ctx.beginPath();
  ctx.arc(-3, -9, 3, 0, Math.PI * 2);
  ctx.arc(3, -9, 3, 0, Math.PI * 2);
  ctx.fill();

  ctx.restore();
}

function drawRock(ctx: CanvasRenderingContext2D, rock: Rock): void {
  ctx.save();
  ctx.translate(rock.x, rock.y);
  ctx.rotate(rock.spin);
  ctx.fillStyle = "#7b7681";
  ctx.beginPath();
  ctx.moveTo(-6, -3);
  ctx.lineTo(-2, -7);
  ctx.lineTo(5, -5);
  ctx.lineTo(7, 2);
  ctx.lineTo(2, 7);
  ctx.lineTo(-5, 5);
  ctx.closePath();
  ctx.fill();
  ctx.fillStyle = "rgba(255, 255, 255, 0.28)";
  ctx.beginPath();
  ctx.moveTo(-2, -6);
  ctx.lineTo(4, -4);
  ctx.lineTo(1, 0);
  ctx.closePath();
  ctx.fill();
  ctx.restore();
}

function drawSparkle(ctx: CanvasRenderingContext2D, sparkle: Sparkle): void {
  const alpha = Math.max(0, sparkle.life / sparkle.maxLife);
  const colour = sparkle.tone === "gold" ? GOLD : sparkle.tone === "red" ? "#ff9d8f" : CREAM;
  const size = 2 + alpha * 3;
  ctx.save();
  ctx.globalAlpha = alpha;
  ctx.fillStyle = colour;
  ctx.beginPath();
  ctx.moveTo(sparkle.x, sparkle.y - size);
  ctx.lineTo(sparkle.x + size * 0.5, sparkle.y);
  ctx.lineTo(sparkle.x, sparkle.y + size);
  ctx.lineTo(sparkle.x - size * 0.5, sparkle.y);
  ctx.closePath();
  ctx.fill();
  ctx.restore();
}

function drawSanta(
  ctx: CanvasRenderingContext2D,
  state: GameState,
  reducedMotion: boolean,
): void {
  const bob = reducedMotion ? 0 : Math.sin(state.time * 2.6) * 4;
  const blinking =
    state.phase === "playing" && state.time < state.invulnerableUntil
      ? 0.55 + 0.45 * Math.sin(state.time * 22)
      : 1;

  ctx.save();
  ctx.globalAlpha = blinking;
  ctx.translate(SANTA_X, state.santaY + bob);

  drawReindeer(ctx, 104, -12, state.time, reducedMotion, true);
  drawReindeer(ctx, 158, -22, state.time, reducedMotion, false);

  ctx.strokeStyle = "rgba(242, 207, 126, 0.75)";
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(46, -4);
  ctx.quadraticCurveTo(96, -26, 132, -18);
  ctx.moveTo(46, -2);
  ctx.quadraticCurveTo(104, -34, 186, -28);
  ctx.stroke();

  // Runner and body
  ctx.strokeStyle = GOLD_DEEP;
  ctx.lineWidth = 4;
  ctx.lineCap = "round";
  ctx.beginPath();
  ctx.moveTo(-22, 24);
  ctx.quadraticCurveTo(-30, 6, -8, 6);
  ctx.lineTo(58, 6);
  ctx.quadraticCurveTo(70, 6, 66, 22);
  ctx.stroke();

  ctx.fillStyle = RED;
  ctx.beginPath();
  ctx.moveTo(-24, -14);
  ctx.quadraticCurveTo(-34, 2, -14, 6);
  ctx.lineTo(56, 6);
  ctx.quadraticCurveTo(70, 4, 60, -12);
  ctx.closePath();
  ctx.fill();

  ctx.fillStyle = CREAM;
  ctx.beginPath();
  ctx.moveTo(-24, -14);
  ctx.quadraticCurveTo(-20, -20, -8, -20);
  ctx.lineTo(44, -20);
  ctx.quadraticCurveTo(58, -20, 60, -12);
  ctx.lineTo(-24, -12);
  ctx.closePath();
  ctx.fill();

  // Sack
  ctx.fillStyle = "#8a6a3f";
  ctx.beginPath();
  ctx.ellipse(-16, -26, 13, 15, -0.2, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = "#6d5230";
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(-26, -36);
  ctx.lineTo(-6, -34);
  ctx.stroke();

  // Santa
  ctx.fillStyle = RED;
  ctx.beginPath();
  ctx.ellipse(16, -30, 15, 17, 0.05, 0, Math.PI * 2);
  ctx.fill();

  ctx.strokeStyle = RED;
  ctx.lineWidth = 5;
  ctx.beginPath();
  ctx.moveTo(26, -34);
  ctx.lineTo(38, -46 + (reducedMotion ? 0 : Math.sin(state.time * 5) * 3));
  ctx.stroke();

  ctx.fillStyle = "#f0c9a4";
  ctx.beginPath();
  ctx.arc(18, -50, 9, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = CREAM;
  ctx.beginPath();
  ctx.arc(20, -45, 8, 0, Math.PI);
  ctx.fill();

  ctx.fillStyle = RED;
  ctx.beginPath();
  ctx.moveTo(8, -56);
  ctx.quadraticCurveTo(18, -74, 30, -56);
  ctx.closePath();
  ctx.fill();
  ctx.fillStyle = CREAM;
  ctx.fillRect(8, -58, 22, 4);
  ctx.beginPath();
  ctx.arc(31, -58, 3, 0, Math.PI * 2);
  ctx.fill();

  ctx.restore();
}

function drawReindeer(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  time: number,
  reducedMotion: boolean,
  lead: boolean,
): void {
  const gait = reducedMotion ? 0 : Math.sin(time * 9 + x * 0.1) * 5;

  ctx.save();
  ctx.translate(x, y);

  ctx.strokeStyle = "#5b3f28";
  ctx.lineWidth = 3;
  ctx.lineCap = "round";
  ctx.beginPath();
  ctx.moveTo(-12, 2);
  ctx.lineTo(-14 + gait, 20);
  ctx.moveTo(-4, 2);
  ctx.lineTo(-2 - gait, 20);
  ctx.moveTo(10, 2);
  ctx.lineTo(12 - gait, 20);
  ctx.moveTo(18, 2);
  ctx.lineTo(20 + gait, 20);
  ctx.stroke();

  ctx.fillStyle = "#7a5636";
  ctx.beginPath();
  ctx.ellipse(3, -2, 21, 10, 0.05, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = "#a97b4f";
  ctx.beginPath();
  ctx.arc(-19, -6, 4, 0, Math.PI * 2);
  ctx.fill();

  ctx.strokeStyle = "#7a5636";
  ctx.lineWidth = 8;
  ctx.beginPath();
  ctx.moveTo(16, -4);
  ctx.lineTo(24, -18);
  ctx.stroke();

  ctx.fillStyle = "#8a6440";
  ctx.beginPath();
  ctx.ellipse(28, -22, 9, 6, 0.3, 0, Math.PI * 2);
  ctx.fill();

  ctx.strokeStyle = "#e6d3b3";
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(25, -27);
  ctx.lineTo(22, -38);
  ctx.lineTo(17, -42);
  ctx.moveTo(22, -34);
  ctx.lineTo(27, -39);
  ctx.moveTo(30, -27);
  ctx.lineTo(34, -38);
  ctx.lineTo(39, -41);
  ctx.moveTo(34, -34);
  ctx.lineTo(31, -39);
  ctx.stroke();

  ctx.fillStyle = INK;
  ctx.beginPath();
  ctx.arc(31, -23, 1.6, 0, Math.PI * 2);
  ctx.fill();

  if (lead) {
    const glow = ctx.createRadialGradient(37, -20, 1, 37, -20, 12);
    glow.addColorStop(0, "rgba(255, 120, 100, 0.85)");
    glow.addColorStop(1, "rgba(255, 120, 100, 0)");
    ctx.fillStyle = glow;
    ctx.beginPath();
    ctx.arc(37, -20, 12, 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = "#ff6b5e";
    ctx.beginPath();
    ctx.arc(37, -20, 3.5, 0, Math.PI * 2);
    ctx.fill();
  }

  ctx.restore();
}

function drawVignette(ctx: CanvasRenderingContext2D, state: GameState): void {
  const hurt = state.time < state.invulnerableUntil;
  const vignette = ctx.createRadialGradient(
    VIEW_WIDTH / 2,
    VIEW_HEIGHT / 2,
    VIEW_HEIGHT * 0.35,
    VIEW_WIDTH / 2,
    VIEW_HEIGHT / 2,
    VIEW_HEIGHT * 0.85,
  );
  vignette.addColorStop(0, "rgba(4, 18, 26, 0)");
  vignette.addColorStop(1, hurt ? "rgba(160, 30, 30, 0.42)" : "rgba(4, 18, 26, 0.5)");
  ctx.fillStyle = vignette;
  ctx.fillRect(0, 0, VIEW_WIDTH, VIEW_HEIGHT);
}
