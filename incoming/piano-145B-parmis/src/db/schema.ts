import {
  boolean,
  index,
  integer,
  pgTable,
  real,
  serial,
  text,
  timestamp,
  uniqueIndex,
  varchar,
} from "drizzle-orm/pg-core";

export const users = pgTable("users", {
  id: varchar("id", { length: 64 }).primaryKey(),
  name: text("name").notNull().default(""),
  level: varchar("level", { length: 16 }).notNull().default("beginner"),
  createdAt: timestamp("created_at").notNull().defaultNow(),
});

export const settings = pgTable("settings", {
  userId: varchar("user_id", { length: 64 })
    .primaryKey()
    .references(() => users.id, { onDelete: "cascade" }),
  language: varchar("language", { length: 4 }).notNull().default("fa"),
  noteNaming: varchar("note_naming", { length: 12 }).notNull().default("solfege"),
  theme: varchar("theme", { length: 8 }).notNull().default("dark"),
  volume: real("volume").notNull().default(0.8),
  inputMode: varchar("input_mode", { length: 12 }).notNull().default("screen"),
  dailyGoal: integer("daily_goal").notNull().default(20),
});

export const attempts = pgTable(
  "attempts",
  {
    id: serial("id").primaryKey(),
    userId: varchar("user_id", { length: 64 })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    skill: varchar("skill", { length: 24 }).notNull(),
    itemKey: varchar("item_key", { length: 64 }).notNull(),
    expected: text("expected").notNull(),
    answer: text("answer").notNull(),
    isCorrect: boolean("is_correct").notNull(),
    responseMs: integer("response_ms").notNull(),
    difficulty: integer("difficulty").notNull().default(1),
    mode: varchar("mode", { length: 16 }).notNull().default("practice"),
    source: varchar("source", { length: 12 }).notNull().default("screen"),
    createdAt: timestamp("created_at").notNull().defaultNow(),
  },
  (t) => [index("attempts_user_idx").on(t.userId, t.createdAt)],
);

export const skillProgress = pgTable(
  "skill_progress",
  {
    id: serial("id").primaryKey(),
    userId: varchar("user_id", { length: 64 })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    skill: varchar("skill", { length: 24 }).notNull(),
    level: integer("level").notNull().default(1),
    windowTotal: integer("window_total").notNull().default(0),
    windowCorrect: integer("window_correct").notNull().default(0),
    updatedAt: timestamp("updated_at").notNull().defaultNow(),
  },
  (t) => [uniqueIndex("skill_progress_uq").on(t.userId, t.skill)],
);

export const sessions = pgTable(
  "sessions",
  {
    id: serial("id").primaryKey(),
    userId: varchar("user_id", { length: 64 })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    kind: varchar("kind", { length: 24 }).notNull(),
    skill: varchar("skill", { length: 24 }).notNull().default("mixed"),
    total: integer("total").notNull().default(0),
    correct: integer("correct").notNull().default(0),
    durationMs: integer("duration_ms").notNull().default(0),
    createdAt: timestamp("created_at").notNull().defaultNow(),
  },
  (t) => [index("sessions_user_idx").on(t.userId, t.createdAt)],
);

export const achievements = pgTable(
  "achievements",
  {
    id: serial("id").primaryKey(),
    userId: varchar("user_id", { length: 64 })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    code: varchar("code", { length: 32 }).notNull(),
    earnedAt: timestamp("earned_at").notNull().defaultNow(),
  },
  (t) => [uniqueIndex("achievements_uq").on(t.userId, t.code)],
);

export const lessonProgress = pgTable(
  "lesson_progress",
  {
    id: serial("id").primaryKey(),
    userId: varchar("user_id", { length: 64 })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    lessonId: varchar("lesson_id", { length: 32 }).notNull(),
    completedAt: timestamp("completed_at").notNull().defaultNow(),
  },
  (t) => [uniqueIndex("lesson_progress_uq").on(t.userId, t.lessonId)],
);
