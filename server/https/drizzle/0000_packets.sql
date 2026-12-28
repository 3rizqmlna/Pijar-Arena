CREATE TABLE IF NOT EXISTS packets (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 arena TEXT NOT NULL,
 lane INTEGER NOT NULL,
 until_ms INTEGER NOT NULL,
 payload TEXT NOT NULL
);
--> statement-breakpoint
CREATE INDEX IF NOT EXISTS packets_room ON packets(arena,lane,id);
--> statement-breakpoint
CREATE INDEX IF NOT EXISTS packets_expiry ON packets(until_ms);
