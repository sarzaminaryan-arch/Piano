/** YIN pitch detection (de Cheveigné & Kawahara, 2002). */
export function yin(
  buf: Float32Array,
  sampleRate: number,
  threshold = 0.12,
): { freq: number; prob: number } | null {
  const W = Math.floor(buf.length / 2);
  const tauMax = Math.min(W - 1, Math.floor(sampleRate / 50));
  const tauMin = Math.max(2, Math.floor(sampleRate / 2400));
  const d = new Float32Array(tauMax + 1);
  for (let tau = 1; tau <= tauMax; tau++) {
    let sum = 0;
    for (let i = 0; i < W; i++) {
      const delta = buf[i] - buf[i + tau];
      sum += delta * delta;
    }
    d[tau] = sum;
  }
  const cm = new Float32Array(tauMax + 1);
  cm[0] = 1;
  let run = 0;
  for (let tau = 1; tau <= tauMax; tau++) {
    run += d[tau];
    cm[tau] = run === 0 ? 1 : (d[tau] * tau) / run;
  }
  let tau = -1;
  for (let t = tauMin; t < tauMax; t++) {
    if (cm[t] < threshold) {
      while (t + 1 < tauMax && cm[t + 1] < cm[t]) t++;
      tau = t;
      break;
    }
  }
  if (tau === -1) return null;
  const x0 = tau > 1 ? tau - 1 : tau;
  const x2 = tau + 1 <= tauMax ? tau + 1 : tau;
  let better = tau;
  if (x0 !== tau && x2 !== tau) {
    const s0 = cm[x0], s1 = cm[tau], s2 = cm[x2];
    const denom = 2 * (2 * s1 - s2 - s0);
    if (denom !== 0) better = tau + (s2 - s0) / denom;
  }
  return { freq: sampleRate / better, prob: 1 - cm[tau] };
}

export function rms(buf: Float32Array) {
  let s = 0;
  for (let i = 0; i < buf.length; i++) s += buf[i] * buf[i];
  return Math.sqrt(s / buf.length);
}
