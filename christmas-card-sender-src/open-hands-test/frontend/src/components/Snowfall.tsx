import { useEffect, useRef } from "react";

interface Flake {
  x: number;
  y: number;
  radius: number;
  speed: number;
  drift: number;
  phase: number;
  alpha: number;
  sparkle: boolean;
}

const MAX_FLAKES = 150;

function randomBetween(min: number, max: number): number {
  return min + Math.random() * (max - min);
}

function createFlake(width: number, height: number): Flake {
  const radius = randomBetween(0.7, 2.8);
  return {
    x: Math.random() * width,
    y: Math.random() * height,
    radius,
    // Smaller flakes sit "further away" and fall slower.
    speed: randomBetween(0.25, 1.1) * (radius / 2) + 0.15,
    drift: randomBetween(0.15, 0.9),
    phase: Math.random() * Math.PI * 2,
    alpha: randomBetween(0.35, 0.95),
    sparkle: radius > 2.1 && Math.random() > 0.55,
  };
}

function drawFlake(ctx: CanvasRenderingContext2D, flake: Flake, time: number) {
  ctx.save();
  ctx.globalAlpha = flake.alpha;
  ctx.translate(flake.x, flake.y);

  if (flake.sparkle) {
    const pulse = 0.7 + Math.sin(time * 0.002 + flake.phase) * 0.3;
    const arm = flake.radius * 2.6 * pulse;
    ctx.strokeStyle = "rgba(226, 240, 255, 0.95)";
    ctx.lineWidth = 0.9;
    ctx.beginPath();
    ctx.moveTo(-arm, 0);
    ctx.lineTo(arm, 0);
    ctx.moveTo(0, -arm);
    ctx.lineTo(0, arm);
    ctx.stroke();
  } else {
    const glow = ctx.createRadialGradient(0, 0, 0, 0, 0, flake.radius * 2.4);
    glow.addColorStop(0, "rgba(255, 255, 255, 0.95)");
    glow.addColorStop(0.45, "rgba(214, 232, 255, 0.55)");
    glow.addColorStop(1, "rgba(214, 232, 255, 0)");
    ctx.fillStyle = glow;
    ctx.beginPath();
    ctx.arc(0, 0, flake.radius * 2.4, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = "rgba(255, 255, 255, 0.92)";
    ctx.beginPath();
    ctx.arc(0, 0, flake.radius, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.restore();
}

/** Fixed, pointer-transparent canvas of gently falling snow. */
export function Snowfall() {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    const context = canvas?.getContext("2d");
    if (!canvas || !context) return;

    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
    let width = window.innerWidth;
    let height = window.innerHeight;
    let flakes: Flake[] = [];
    let frame = 0;
    let previous = 0;
    let disposed = false;

    const resize = () => {
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      width = window.innerWidth;
      height = window.innerHeight;
      canvas.width = Math.floor(width * dpr);
      canvas.height = Math.floor(height * dpr);
      canvas.style.width = `${width}px`;
      canvas.style.height = `${height}px`;
      context.setTransform(dpr, 0, 0, dpr, 0, 0);
      const count = Math.min(MAX_FLAKES, Math.max(45, Math.round(width / 11)));
      flakes = Array.from({ length: count }, () => createFlake(width, height));
    };

    const paint = (time: number) => {
      context.clearRect(0, 0, width, height);
      for (const flake of flakes) drawFlake(context, flake, time);
    };

    const tick = (time: number) => {
      if (disposed) return;
      const delta = Math.min(48, time - (previous || time));
      previous = time;

      for (const flake of flakes) {
        flake.y += (flake.speed * delta) / 16;
        flake.x += (Math.sin(time * 0.00035 + flake.phase) * flake.drift * delta) / 16;
        if (flake.y - flake.radius * 3 > height) {
          flake.y = -flake.radius * 3;
          flake.x = Math.random() * width;
        }
        if (flake.x < -24) flake.x = width + 24;
        if (flake.x > width + 24) flake.x = -24;
      }

      paint(time);
      frame = requestAnimationFrame(tick);
    };

    const start = () => {
      cancelAnimationFrame(frame);
      if (reduceMotion.matches) {
        paint(0);
        return;
      }
      previous = 0;
      frame = requestAnimationFrame(tick);
    };

    const onVisibility = () => {
      if (document.hidden) {
        cancelAnimationFrame(frame);
      } else {
        start();
      }
    };

    const onResize = () => {
      resize();
      if (reduceMotion.matches) paint(0);
    };

    resize();
    start();
    window.addEventListener("resize", onResize);
    document.addEventListener("visibilitychange", onVisibility);
    reduceMotion.addEventListener("change", start);

    return () => {
      disposed = true;
      cancelAnimationFrame(frame);
      window.removeEventListener("resize", onResize);
      document.removeEventListener("visibilitychange", onVisibility);
      reduceMotion.removeEventListener("change", start);
    };
  }, []);

  return <canvas ref={canvasRef} className="snowfall" aria-hidden="true" />;
}
