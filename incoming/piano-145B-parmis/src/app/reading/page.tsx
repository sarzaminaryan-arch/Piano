"use client";
import { SkillHub } from "@/components/SkillHub";
import { useApp } from "@/components/AppProvider";
import { READ_SKILLS } from "@/lib/questions";

export default function Page() {
  const { t } = useApp();
  return <SkillHub area="reading" skills={["treble", "bass", "grand", ...READ_SKILLS.filter((s) => s !== "treble" && s !== "bass")]} title={t("reading.title")} sub={t("reading.sub")} />;
}
