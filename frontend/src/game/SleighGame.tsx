import { useCallback, useEffect, useRef, useState } from "react";
import type { KeyboardEvent, PointerEvent } from "react";
import { GiftIcon } from "../components/Icons";
import { useI18n } from "../i18n/I18nContext";
import {
  createGame,
  drainEvents,
  dropPresent,
  multiplierFor,
  startGame,
  update,
} from "./engine";
import type { GameState, Input, Phase } from "./engine";
import { drawScene } from "./render";

const STEP = 1 / 60;
const MAX_STEPS = 5;

interface Hud {
  score: number;
  hearts: number;
  streak: number;
  multiplier: number;
}

interface RunResult {
  score: number;
  bestStreak: number;
  delivered: number;
}

function snapshot(state: GameState): Hud {
  return {
    score: state.score,
    hearts: state.hearts,
    streak: state.streak,
    multiplier: multiplierFor(state.streak),
  };
}

function sameHud(a: Hud, b: Hud): boolean {
  return a.score === b.score && a.hearts === b.hearts && a.streak === b.streak;
}

export function SleighGame() {
  const { t } = useI18n();
  const tRef = useRef(t);
  tRef.current = t;

  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const stageRef = useRef<HTMLDivElement | null>(null);
  const gameRef = useRef<GameState>(createGame());
  const inputRef = useRef<Input>({ up: false, down: false });
  const pausedRef = useRef(false);
  const reducedRef = useRef(false);
  const hudRef = useRef<Hud>(snapshot(gameRef.current));

  const [phase, setPhase] = useState<Phase>("ready");
  const [paused, setPaused] = useState(false);
  const [hud, setHud] = useState<Hud>(hudRef.current);
  const [result, setResult] = useState<RunResult | null>(null);
  const [announcement, setAnnouncement] = useState("");

  useEffect(() => {
    const query = window.matchMedia("(prefers-reduced-motion: reduce)");
    reducedRef.current = query.matches;
    const onChange = (event: MediaQueryListEvent) => {
      reducedRef.current = event.matches;
    };
    query.addEventListener("change", onChange);
    return () => query.removeEventListener("change", onChange);
  }, []);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const context = canvas.getContext("2d");
    if (!context) return;

    const resize = () => {
      const ratio = Math.min(window.devicePixelRatio || 1, 2);
      const width = Math.max(1, Math.round(canvas.clientWidth * ratio));
      const height = Math.max(1, Math.round(canvas.clientHeight * ratio));
      if (canvas.width !== width || canvas.height !== height) {
        canvas.width = width;
        canvas.height = height;
      }
    };
    resize();
    const observer = new ResizeObserver(resize);
    observer.observe(canvas);

    let frame = 0;
    let previous = performance.now();
    let accumulator = 0;

    const loop = (now: number) => {
      const elapsed = Math.min((now - previous) / 1000, 0.25);
      previous = now;

      if (!pausedRef.current) {
        accumulator += elapsed;
        let steps = 0;
        while (accumulator >= STEP && steps < MAX_STEPS) {
          update(gameRef.current, inputRef.current, STEP);
          accumulator -= STEP;
          steps += 1;
        }
        if (steps === MAX_STEPS) accumulator = 0;
      }

      const state = gameRef.current;
      const nextHud = snapshot(state);
      if (!sameHud(nextHud, hudRef.current)) {
        hudRef.current = nextHud;
        setHud(nextHud);
      }
      if (state.phase !== phaseRef.current) {
        phaseRef.current = state.phase;
        setPhase(state.phase);
      }

      for (const event of drainEvents(state)) {
        if (event.type === "over") {
          setResult({ score: event.score, bestStreak: state.bestStreak, delivered: state.delivered });
          setAnnouncement(tRef.current("game.announceOver", { score: event.score }));
        } else if (event.type === "hit") {
          setAnnouncement(tRef.current("game.announceHit", { count: event.hearts }));
        }
      }

      const scale = Math.min(canvas.width / 960, canvas.height / 540);
      context.setTransform(scale, 0, 0, scale, (canvas.width - 960 * scale) / 2, (canvas.height - 540 * scale) / 2);
      drawScene(context, state, reducedRef.current);

      frame = window.requestAnimationFrame(loop);
    };

    frame = window.requestAnimationFrame(loop);
    return () => {
      window.cancelAnimationFrame(frame);
      observer.disconnect();
    };
  }, []);

  const phaseRef = useRef<Phase>(phase);

  const pause = useCallback(() => {
    if (gameRef.current.phase !== "playing" || pausedRef.current) return;
    pausedRef.current = true;
    setPaused(true);
  }, []);

  useEffect(() => {
    const onVisibility = () => {
      if (document.hidden) pause();
    };
    window.addEventListener("blur", pause);
    document.addEventListener("visibilitychange", onVisibility);
    return () => {
      window.removeEventListener("blur", pause);
      document.removeEventListener("visibilitychange", onVisibility);
    };
  }, [pause]);

  const start = () => {
    startGame(gameRef.current);
    hudRef.current = snapshot(gameRef.current);
    setHud(hudRef.current);
    setResult(null);
    setAnnouncement("");
    setPaused(false);
    pausedRef.current = false;
    setPhase("playing");
    stageRef.current?.focus();
  };

  const togglePause = () => {
    if (gameRef.current.phase !== "playing") return;
    const next = !pausedRef.current;
    pausedRef.current = next;
    setPaused(next);
    if (!next) stageRef.current?.focus();
  };

  const handleKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    switch (event.key) {
      case "ArrowUp":
      case "w":
      case "W":
        inputRef.current.up = true;
        event.preventDefault();
        break;
      case "ArrowDown":
      case "s":
      case "S":
        inputRef.current.down = true;
        event.preventDefault();
        break;
      case " ":
      case "Spacebar":
        event.preventDefault();
        dropPresent(gameRef.current);
        break;
      case "p":
      case "P":
      case "Escape":
        event.preventDefault();
        togglePause();
        break;
      case "Enter":
        if (gameRef.current.phase !== "playing") {
          event.preventDefault();
          start();
        }
        break;
      default:
        break;
    }
  };

  const handleKeyUp = (event: KeyboardEvent<HTMLDivElement>) => {
    if (event.key === "ArrowUp" || event.key === "w" || event.key === "W") {
      inputRef.current.up = false;
    }
    if (event.key === "ArrowDown" || event.key === "s" || event.key === "S") {
      inputRef.current.down = false;
    }
  };

  const holdUp = (event: PointerEvent<HTMLButtonElement>) => {
    event.preventDefault();
    inputRef.current.up = true;
  };
  const holdDown = (event: PointerEvent<HTMLButtonElement>) => {
    event.preventDefault();
    inputRef.current.down = true;
  };
  const release = () => {
    inputRef.current.up = false;
    inputRef.current.down = false;
  };

  return (
    <section className="sleigh panel">
      <div
        ref={stageRef}
        className="sleigh-stage"
        role="application"
        tabIndex={0}
        aria-label={t("game.canvasLabel")}
        onKeyDown={handleKeyDown}
        onKeyUp={handleKeyUp}
        onBlur={release}
      >
        <canvas ref={canvasRef} className="sleigh-canvas" aria-hidden="true" />

        <div className="sleigh-hud" aria-hidden="true">
          <div className="sleigh-score">
            <span className="sleigh-label">{t("game.score")}</span>
            <strong>{hud.score.toLocaleString()}</strong>
          </div>
          {hud.multiplier > 1 && (
            <span className="sleigh-multiplier">
              {t("game.streak")} ×{hud.multiplier}
            </span>
          )}
          <div className="sleigh-hearts" aria-hidden="true">
            {[0, 1, 2].map((index) => (
              <span key={index} className={index < hud.hearts ? "heart is-full" : "heart"}>
                ♥
              </span>
            ))}
          </div>
        </div>

        {phase === "ready" && (
          <div className="sleigh-overlay">
            <p className="eyebrow">{t("game.eyebrow")}</p>
            <h2>{t("game.readyTitle")}</h2>
            <p>{t("game.readyBody")}</p>
            <button type="button" className="btn btn-primary" onClick={start}>
              {t("game.start")}
            </button>
          </div>
        )}

        {phase === "playing" && paused && (
          <div className="sleigh-overlay">
            <h2>{t("game.pausedTitle")}</h2>
            <p>{t("game.pausedBody")}</p>
            <button type="button" className="btn btn-primary" onClick={togglePause}>
              {t("game.resume")}
            </button>
          </div>
        )}

        {phase === "over" && result && (
          <div className="sleigh-overlay">
            <p className="eyebrow">{t("game.overEyebrow")}</p>
            <h2>{t("game.overTitle")}</h2>
            <p className="sleigh-final">{t("game.overScore", { score: result.score.toLocaleString() })}</p>
            <dl className="sleigh-stats">
              <div>
                <dt>{t("game.overDelivered")}</dt>
                <dd>{result.delivered}</dd>
              </div>
              <div>
                <dt>{t("game.overStreak")}</dt>
                <dd>{result.bestStreak}</dd>
              </div>
            </dl>
            <button type="button" className="btn btn-primary" onClick={start}>
              {t("game.playAgain")}
            </button>
          </div>
        )}
      </div>

      <div className="sleigh-controls">
        <div className="sleigh-pad">
          <button
            type="button"
            className="btn btn-ghost"
            onPointerDown={holdUp}
            onPointerUp={release}
            onPointerLeave={release}
            onPointerCancel={release}
            aria-label={t("game.up")}
          >
            ↑
          </button>
          <button
            type="button"
            className="btn btn-ghost"
            onPointerDown={holdDown}
            onPointerUp={release}
            onPointerLeave={release}
            onPointerCancel={release}
            aria-label={t("game.down")}
          >
            ↓
          </button>
          <button
            type="button"
            className="btn btn-primary sleigh-drop"
            onPointerDown={(event) => {
              event.preventDefault();
              dropPresent(gameRef.current);
            }}
          >
            <GiftIcon /> {t("game.drop")}
          </button>
        </div>
        <div className="sleigh-meta">
          <p className="sleigh-hint">{t("game.hint")}</p>
          <button
            type="button"
            className="btn btn-quiet btn-sm"
            onClick={togglePause}
            disabled={phase !== "playing"}
          >
            {paused ? t("game.resume") : t("game.pause")}
          </button>
        </div>
      </div>

      <p className="visually-hidden" role="status" aria-live="polite">
        {announcement}
      </p>
    </section>
  );
}
