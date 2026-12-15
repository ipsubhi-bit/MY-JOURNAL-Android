"""Builds a demo journal.db with sample entries, for store screenshots.

Usage: python seed_demo.py <out.db>
Then push it into a *debug* build:
  adb -s emulator-5554 push out.db /data/local/tmp/journal.db
  adb -s emulator-5554 shell run-as com.ipsubhi.myjournal.android cp /data/local/tmp/journal.db databases/journal.db
"""
import json, sqlite3, sys, time, uuid, os

DAY = 86_400_000
now = int(time.time() * 1000)
today = now - (now % DAY)  # close enough for demo data

entries = [
    (0, 9, 4, "TEXT", "A calmer morning",
     "Went for a walk before work and actually noticed the trees. The meeting with my manager went better than I expected. I still feel a little anxious about the deadline, but I made a plan.",
     ["Work", "Anxiety"],
     [("What part of work is weighing on you most?", "The deadline on Friday, but the plan helps."), ("What does the worry say will happen?", "")]),
    (1, 21, 3, "VOICE", "Talking it through",
     "Long day. I slept badly last night so everything felt heavier. Called my sister and that helped a lot.",
     ["Sleep", "Family"],
     [("What has been getting in the way of rest?", ""), ("How did that conversation leave you feeling?", "Lighter. I should call more often.")]),
    (2, 19, 5, "TEXT", "Small wins",
     "Finished the project draft. Cooked dinner with friends and laughed more than I have in weeks. Grateful for today.",
     ["Work", "Friends", "Gratitude"], []),
    (3, 22, 2, "TEXT", "Overwhelmed",
     "Too many things at once. I felt stressed and snapped at someone I care about. Want to bring this up in therapy.",
     ["Anxiety", "Relationships"],
     [("What would help you feel a little more in control?", "")]),
    (4, 8, 4, "TEXT", "Morning pages", "Coffee, sunshine, and a quiet start. Planning the week ahead.", [], []),
    (5, 20, 3, "VOICE", "Evening check-in", "Okay day. Tired but fine.", ["Sleep"], []),
    (6, 18, 4, "TEXT", "Weekend reset", "Cleaned the flat, went to the park, read a few chapters.", [], []),
]

out = sys.argv[1]
if os.path.exists(out):
    os.remove(out)
db = sqlite3.connect(out)
db.executescript("""
CREATE TABLE android_metadata (locale TEXT);
INSERT INTO android_metadata VALUES ('en_US');
CREATE TABLE entries (id TEXT PRIMARY KEY NOT NULL, title TEXT NOT NULL, created_at INTEGER NOT NULL, kind TEXT NOT NULL,
  mood INTEGER, body TEXT NOT NULL, themes TEXT, reflections TEXT, duration_ms INTEGER NOT NULL DEFAULT 0);
CREATE TABLE prep_items (id INTEGER PRIMARY KEY AUTOINCREMENT, text TEXT NOT NULL, done INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL, entry_id TEXT);
CREATE TABLE settings (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL);
PRAGMA user_version = 1;
""")
ids = []
for days_ago, hour, mood, kind, title, body, themes, refl in entries:
    eid = str(uuid.uuid4()); ids.append(eid)
    ts = int(time.time() * 1000) - days_ago * DAY
    lt = time.localtime(ts / 1000)
    ts = int(time.mktime((lt.tm_year, lt.tm_mon, lt.tm_mday, hour, 12, 0, 0, 0, -1)) * 1000)
    if ts > now:
        ts = now - 60_000
    db.execute("INSERT INTO entries VALUES (?,?,?,?,?,?,?,?,?)", (
        eid, title, ts, kind, mood, body, json.dumps(themes),
        json.dumps([{"question": q, "answer": a} for q, a in refl]), 95_000 if kind == "VOICE" else 0))
for text, done, eid in [("Snapping at people when I'm stressed", 0, ids[3]), ("Sleep has been rough this week", 0, ids[1]),
                        ("Setting boundaries at work", 1, None)]:
    db.execute("INSERT INTO prep_items (text, done, created_at, entry_id) VALUES (?,?,?,?)", (text, done, now, eid))
db.commit(); db.close()
print("wrote", out)
