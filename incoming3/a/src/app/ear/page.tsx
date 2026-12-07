"use client";
import { SkillHub } from "@/components/SkillHub";
import { useApp } from "@/components/AppProvider";
import { EAR_SKILLS } from "@/lib/questions";

export default function Page() {
  const { t } = useApp();
  return <SkillHub area="ear" skills={EAR_SKILLS} title={t("ear.title")} sub={t("ear.sub")} />;
}
