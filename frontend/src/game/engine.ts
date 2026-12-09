/**
 * The sleigh game's simulation. No DOM, no canvas, no React: everything here is
 * a function of the previous state, the input and elapsed time, so it can be
 * driven by a headless script as easily as by requestAnimationFrame.
 */

export const VIEW_WIDTH = 960;
export const VIEW_HEIGHT = 540;
export const GROUND_Y = 452;
export const SANTA_X = 208;

const CEILING_Y = 84;
const FLOOR_Y = 372;
const DROP_COOLDOWN = 0.24;
const PRESENT_GRAVITY = 900;
const ROCK_SPEED = 250;
const ROCK_GRAVITY = 90;
const INVULNERABLE_FOR = 1.4;
const STARTING_HEARTS = 3;
const MAX_MULTIPLIER = 4;

export type Phase = "ready" | "playing" | "over";
export type ChildKind = "good" | "bad";
export type Mood = "idle" | "cheer" | "angry";

export interface Child {
  id: number;
  kind: ChildKind;
  /** World position: the camera scrolls, so x shrinks by the world speed. */
  x: number;
  y: number;
  hit: boolean;
  mood: Mood;
  moodUntil: number;
  /** When this bad child throws, in game seconds; 0 once thrown. */
  throwAt: number;
  /** Animation offset so children do not move in lockstep. */
  phase: number;
}

export interface Present {
  id: number;
  x: number;
  y: number;
  vy: number;
  spin: number;
  dead: boolean;
}

export interface Rock {
  id: number;
  x: number;
  y: number;
  vx: number;
  vy: number;
  spin: number;
  dead: boolean;
}

export interface Sparkle {
  id: number;
  x: number;
  y: number;
  vx: number;
  vy: number;
  life: number;
  maxLife: number;
  tone: "gold" | "snow" | "red";
}

export type GameEvent =
  | { type: "delivered"; points: number }
  | { type: "penalty" }
  | { type: "hit"; hearts: number }
  | { type: "over"; score: number };

export interface GameState {
  phase: Phase;
  /** Seconds of play; also drives the difficulty ramp. */
  time: number;
  distance: number;
  speed: number;
  santaY: number;
  santaVy: number;
  score: number;
  streak: number;
  bestStreak: number;
  hearts: number;
  delivered: number;
  wasted: number;
  invulnerableUntil: number;
  lastDropAt: number;
  shakeUntil: number;
  shakeSeed: number;
  children: Child[];
  presents: Present[];
  rocks: Rock[];
  sparkles: Sparkle[];
  spawnChildIn: number;
  nextId: number;
  events: GameEvent[];
}

export interface Input {
  up: boolean;
  down: boolean;
}

function clamp(value: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, value));
}

/** Every third delivery in a row is worth more, up to four times the base. */
export function multiplierFor(streak: number): number {
  return Math.min(MAX_MULTIPLIER, 1 + Math.floor(streak / 3));
}

export function createGame(): GameState {
  return {
    phase: "ready",
    time: 0,
    distance: 0,
    speed: 150,
    santaY: 190,
    santaVy: 0,
    score: 0,
    streak: 0,
    bestStreak: 0,
    hearts: STARTING_HEARTS,
    delivered: 0,
    wasted: 0,
    invulnerableUntil: 0,
    lastDropAt: -1,
    shakeUntil: 0,
    shakeSeed: 0,
    children: [],
    presents: [],
    rocks: [],
    sparkles: [],
    spawnChildIn: 0.8,
    nextId: 1,
    events: [],
  };
}

export function startGame(state: GameState): void {
  Object.assign(state, createGame(), { phase: "playing" as Phase });
}

export function dropPresent(state: GameState): boolean {
  if (state.phase !== "playing") return false;
  if (state.time - state.lastDropAt < DROP_COOLDOWN) return false;
  state.lastDropAt = state.time;
  state.presents.push({
    id: state.nextId++,
    x: SANTA_X + 12,
    y: state.santaY + 40,
    vy: 80,
    spin: 0,
    dead: false,
  });
  return true;
}

export function update(state: GameState, input: Input, dt: number): void {
  const step = Math.min(dt, 0.05);

  // The world keeps drifting behind the overlays so the scene never looks frozen.
  if (state.phase !== "playing") {
    state.time += step;
    state.distance += 36 * step;
    return;
  }

  state.time += step;
  state.speed = 150 + Math.min(state.time * 6, 190);
  state.distance += state.speed * step;

  updateSanta(state, input, step);
  updateChildren(state, step);
  updatePresents(state, step);
  updateRocks(state, step);
  updateSparkles(state, step);

  state.children = state.children.filter(
    (child) => child.x > -120 && !(child.hit && state.time >= child.moodUntil),
  );
}

function updateSanta(state: GameState, input: Input, step: number): void {
  const direction = (input.down ? 1 : 0) - (input.up ? 1 : 0);
  state.santaVy += (direction * 270 - state.santaVy) * Math.min(1, step * 12);
  state.santaY = clamp(state.santaY + state.santaVy * step, CEILING_Y, FLOOR_Y);
}

function updateChildren(state: GameState, step: number): void {
  state.spawnChildIn -= step;
  if (state.spawnChildIn <= 0) {
    spawnChild(state);
    state.spawnChildIn = Math.max(0.62, 1.65 - state.time * 0.012);
  }

  for (const child of state.children) {
    child.x -= state.speed * step;
    if (child.mood !== "idle" && state.time >= child.moodUntil) child.mood = "idle";
    if (child.kind !== "bad" || child.hit || child.throwAt <= 0) continue;
    if (state.time < child.throwAt) continue;
    // Only children on screen bother throwing, and they wait for their moment.
    if (Math.abs(child.x - SANTA_X) > 540) {
      child.throwAt = state.time + 0.5;
      continue;
    }
    throwRock(state, child);
  }
}

function spawnChild(state: GameState): void {
  const badChance = Math.min(0.46, 0.16 + state.time * 0.004);
  const kind: ChildKind = Math.random() < badChance ? "bad" : "good";
  state.children.push({
    id: state.nextId++,
    kind,
    x: VIEW_WIDTH + 70,
    y: GROUND_Y,
    hit: false,
    mood: "idle",
    moodUntil: 0,
    throwAt: kind === "bad" ? state.time + 0.9 + Math.random() * 1.6 : 0,
    phase: Math.random() * Math.PI * 2,
  });
}

function throwRock(state: GameState, child: Child): void {
  const dx = SANTA_X - child.x;
  const dy = state.santaY + 10 - (child.y - 46);
  const length = Math.hypot(dx, dy) || 1;
  state.rocks.push({
    id: state.nextId++,
    x: child.x,
    y: child.y - 46,
    vx: (dx / length) * ROCK_SPEED,
    vy: (dy / length) * ROCK_SPEED - 40,
    spin: Math.random() * Math.PI,
    dead: false,
  });
  child.throwAt = 0;
  child.mood = "angry";
  child.moodUntil = state.time + 0.6;
}

function updatePresents(state: GameState, step: number): void {
  for (const present of state.presents) {
    if (present.dead) continue;
    // A dropped present keeps the sleigh's forward speed, so it drifts back with
    // the world while it falls.
    present.x -= state.speed * step;
    present.vy += PRESENT_GRAVITY * step;
    present.y += present.vy * step;
    present.spin += step * 5;

    const target = state.children.find(
      (child) =>
        !child.hit &&
        Math.abs(present.x - child.x) <= 26 &&
        present.y >= child.y - 46 &&
        present.y <= child.y + 6,
    );
    if (target) {
      deliver(state, target, present);
      continue;
    }

    if (present.y >= GROUND_Y - 4) {
      present.dead = true;
      if (state.streak > 0) {
        state.streak = 0;
        burst(state, present.x, GROUND_Y - 6, "snow", 5);
      }
    }
  }
  state.presents = state.presents.filter((present) => !present.dead);
}

function deliver(state: GameState, child: Child, present: Present): void {
  present.dead = true;
  child.hit = true;

  if (child.kind === "good") {
    const points = 100 * multiplierFor(state.streak);
    state.score += points;
    state.streak += 1;
    state.bestStreak = Math.max(state.bestStreak, state.streak);
    state.delivered += 1;
    child.mood = "cheer";
    child.moodUntil = state.time + 1;
    burst(state, child.x, child.y - 34, "gold", 10);
    state.events.push({ type: "delivered", points });
    return;
  }

  state.score = Math.max(0, state.score - 50);
  state.streak = 0;
  state.wasted += 1;
  child.mood = "angry";
  child.moodUntil = state.time + 1;
  burst(state, child.x, child.y - 34, "snow", 8);
  state.events.push({ type: "penalty" });
}

function updateRocks(state: GameState, step: number): void {
  for (const rock of state.rocks) {
    rock.x += rock.vx * step;
    rock.y += rock.vy * step;
    rock.vy += ROCK_GRAVITY * step;
    rock.spin += step * 5;

    const hitsSanta =
      state.time >= state.invulnerableUntil &&
      Math.abs(rock.x - SANTA_X) < 40 &&
      Math.abs(rock.y - (state.santaY + 6)) < 32;
    if (hitsSanta) {
      rock.dead = true;
      hitSanta(state);
      continue;
    }

    if (rock.y > GROUND_Y + 20 || rock.x < -80) rock.dead = true;
  }
  state.rocks = state.rocks.filter((rock) => !rock.dead);
}

function hitSanta(state: GameState): void {
  state.hearts -= 1;
  state.invulnerableUntil = state.time + INVULNERABLE_FOR;
  state.shakeUntil = state.time + 0.4;
  state.shakeSeed = Math.random() * 100;
  burst(state, SANTA_X, state.santaY + 6, "red", 12);

  if (state.hearts <= 0) {
    state.hearts = 0;
    state.phase = "over";
    state.events.push({ type: "over", score: state.score });
    return;
  }
  state.events.push({ type: "hit", hearts: state.hearts });
}

function burst(state: GameState, x: number, y: number, tone: Sparkle["tone"], count: number): void {
  for (let i = 0; i < count; i += 1) {
    const angle = Math.random() * Math.PI * 2;
    const speed = 40 + Math.random() * 150;
    const life = 0.35 + Math.random() * 0.45;
    state.sparkles.push({
      id: state.nextId++,
      x,
      y,
      vx: Math.cos(angle) * speed,
      vy: Math.sin(angle) * speed - 40,
      life,
      maxLife: life,
      tone,
    });
  }
}

function updateSparkles(state: GameState, step: number): void {
  for (const sparkle of state.sparkles) {
    sparkle.x += sparkle.vx * step;
    sparkle.y += sparkle.vy * step;
    sparkle.vy += 220 * step;
    sparkle.life -= step;
  }
  state.sparkles = state.sparkles.filter((sparkle) => sparkle.life > 0);
}

/** Drains the event queue so the UI can react without the engine knowing about it. */
export function drainEvents(state: GameState): GameEvent[] {
  const events = state.events;
  state.events = [];
  return events;
}
