import {
  boolean,
  integer,
  pgTable,
  serial,
  text,
  timestamp,
} from "drizzle-orm/pg-core";

export const users = pgTable("users", {
  id: serial("id").primaryKey(),
  name: text("name").notNull().default("هنرجو"),
  level: integer("level").notNull().default(1),
  lang: text("lang").notNull().default("fa"),
  noteSystem: text("note_system").notNull().default("fa"),
  theme: text("theme").notNull().default("navy"),
  midiInput: text("midi_input").notNull().default("off"),
  createdAt: timestamp("created_at", { withTimezone: true })
    .notNull()
    .defaultNow(),
});

/** One row per answered question — the raw material for every report. */
export const attempts = pgTable("attempts", {
  id: serial("id").primaryKey(),
  userId: integer("user_id").notNull(),
  skill: text("skill").notNull(),
  expected: text("expected").notNull().default(""),
  given: text("given").notNull().default(""),
  correct: boolean("correct").notNull(),
  responseMs: integer("response_ms").notNull().default(0),
  difficulty: integer("difficulty").notNull().default(1),
  demo: boolean("demo").notNull().default(false),
  createdAt: timestamp("created_at", { withTimezone: true })
    .notNull()
    .defaultNow(),
});

export type User = typeof users.$inferSelect;
export type Attempt = typeof attempts.$inferSelect;
