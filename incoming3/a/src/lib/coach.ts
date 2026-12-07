import type { ProgressData } from "./useProgress";

export function coachAdvice(d: ProgressData | null, t: (k: string, v?: Record<string, string | number>) => string, n: (x: string | number) => string): string {
  if (!d || d.total < 5) return t("coach.none");
  const rated = d.skills.filter((s) => s.total >= 5);
  const weak = [...rated].sort((a, b) => a.accuracy - b.accuracy)[0];
  if (d.weak[0] && d.weak[0].wrong >= 3)
    return t("coach.review", { item: d.weak[0].expected, skill: t(`skill.${d.weak[0].skill}`) });
  if (weak && weak.accuracy < 0.7) return t("coach.weak", { skill: t(`skill.${weak.skill}`), acc: n(Math.round(weak.accuracy * 100)) });
  const slow = rated.find((s) => s.accuracy >= 0.8 && s.avgMs > 6000);
  if (slow) return t("coach.slow", { skill: t(`skill.${slow.skill}`), sec: n((slow.avgMs / 1000).toFixed(1)) });
  const best = [...rated].sort((a, b) => b.accuracy - a.accuracy)[0];
  return best ? t("coach.good", { skill: t(`skill.${best.skill}`) }) : t("coach.none");
}
