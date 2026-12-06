# DKU Campus Life: Week 7 Survival Trial

COMPSCI 201, Fall 2026 (Session 2), Final Group Project
Group members: Arric Shi, Tianqi Yin, Minghua Su

A small Java Swing life-sim. You play a DKU student trying to survive "Week 7",
from **Friday 12/04 08:00 to Thursday 12/10 24:00**. Move around a simple
campus map, work on three assignments, attend fixed classes and presentations,
and deal with random events while keeping six stats in balance. The game ends
on its own and gives one of four endings. (In-game text is in Chinese.)

This is the slimmed-down version: about 1,000 lines of Java (not counting
comments or blank lines). The UI is plain Swing components on a plain gray map;
the location and event photos come from `resources/images/`. All story content
(schedule, events, choices, results, locations, tasks, endings) lives in
`resources/story.json`, which you can edit in a browser with
`editor/story-editor.html` (see section 7).

---

## 1. Run

Requires Java 8 or newer. From this folder:

```bash
java -jar Week7SurvivalTrial.jar
```

## 2. Build from source

`-encoding UTF-8` is required because the source contains Chinese text.

**Windows (PowerShell)**

```powershell
javac -encoding UTF-8 -d build (Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName })
Copy-Item -Recurse -Force resources\images, resources\story.json build\
java -cp build week7.App
```

**macOS / Linux**

```bash
javac -encoding UTF-8 -d build $(find src -name '*.java')
cp -r resources/images resources/story.json build/
java -cp build week7.App
```

Copying the images and `story.json` into `build/` puts them inside the JAR
when you re-package. If you skip it, the game still finds them in `resources/`
as long as you run it from the project folder; a missing image just leaves that
spot blank. If `story.json` is missing or has a mistake (for example an event
ID that does not exist), the game shows an error dialog naming the problem.

On JDK 9 or newer, add `--release 8` to `javac` so the classes still run on Java 8.

**Re-package the JAR** (JDK 9+):

```bash
jar --create --file Week7SurvivalTrial.jar --main-class week7.App -C build .
```

In IntelliJ IDEA, open the folder (`Week7SurvivalTrial.iml` marks `src` as the
source root) and run `week7.App`.

## 3. Test

```bash
java -cp build week7.test.SelfTest
```

This runs without opening a window. It plays 200 random games and checks that
each one reaches Thursday 24:00 with all four CS201 lectures. It also checks
the attribute budget, that the same seed gives the same result, that
"play again" still has the full schedule, and that the Final Project bonus
follows the project's progress and quality.

## 4. Code structure

```
src/week7/App.java                 Entry point: loads the story, opens MainFrame
src/week7/model/                   Data classes
    Stats                          6 stats (academic, stress, energy, life, health, money)
    Attributes                     4 starting attributes and their multipliers
    Task                           assignment with progress / quality, can be submitted
    GameEvent, Option, Outcome     event -> buttons -> possible results
    Ending                         final title and text for a score range
    ScheduleEntry                  fixed event at a set time (sorted in a PriorityQueue)
    Location                       map rectangle and the actions available there
    GameState                      everything that changes during one game
src/week7/engine/GameEngine.java   Game loop, time, settlement, random events, ending
src/week7/content/Content.java     Reads and checks resources/story.json
src/week7/content/Json.java        Small JSON parser (no libraries needed)
src/week7/ui/MainFrame.java        The only window: stats bar, event text, buttons, log
src/week7/ui/MapPanel.java         Campus map: gray background, one clickable photo per location
src/week7/ui/Images.java           Loads and caches images from resources/images
resources/story.json               All story content
resources/images/                  locations/*, events/*, portrait, seal
editor/story-editor.html           Browser editor for story.json
src/week7/test/SelfTest.java       Headless automatic test
```

Dependencies go one way: `ui -> engine -> model` and `content -> model`.
The engine has no Swing code.
Data structures used: `HashMap` / `LinkedHashMap` (events, tasks, stats by
name), `PriorityQueue` (schedule ordered by time), `ArrayDeque` (recent log,
newest first), `ArrayList` (options, outcomes, locations).

## 5. How to play

1. **Setup:** give four attributes 1 to 5 points each, at most 14 in total:
   STEM and humanities (how much each hour of work adds to a task), resilience
   (how fast stress grows), and family wealth (starting money = 50 + 50 x wealth).
2. **Main window:**
   - Top: current time, the next fixed event and the six stats.
   - Top left: the student portrait. The window icon is the campus seal.
   - Left: the campus map. Click a building photo to walk there (10 minutes).
   - Right: a photo of where you are (in free time) or that place's event
     picture (during an event), then the event text and one button per choice.
   - Bottom: a log of what happened, newest first.
3. **Free time:** the right side lists your three tasks (clicking one walks you
   to the right building first) and the actions available where you are:

   | Location | What you can do there |
   |---|---|
   | Dorm | Sleep 8 hours, rest 1 hour |
   | Library | Final Project, Final Presentation prep |
   | Academic Building | Simulation prep |
   | Dining Hall | Eat (¥25) |
   | Student Center | Have fun (¥40), go out with friends (¥60) |
   | Gym | Work out |
   | Lawn (Outdoor Commons) | Take a walk |

4. **Working on a task** takes an hour. Pick "push progress" or "polish
   quality". How much you get done depends on the matching attribute and your
   energy: below 60 energy you work at 80%, below 40 at 60%, and below 20 at 40%.
5. **Fixed schedule:** these events interrupt whatever you are doing. If an
   action gets cut short, all of its effects (money included) are scaled down
   to the minutes you actually spent.

   | Day | Events |
   |---|---|
   | Mon 12/07 | Simulation Day 1 10:00, CS201 13:15, swimming 18:00 |
   | Tue 12/08 | CS201 13:15 |
   | Wed 12/09 | Simulation Day 2 10:00, CS201 13:15, swimming 18:00, **Final Project due 23:50** |
   | Thu 12/10 | Simulation Day 3 10:00, CS201 13:15, CS201 Final Presentation 16:15 |

   Presentations go well, okay or badly depending on how far along the matching
   task is (score = average of progress and quality: 80 or more gives a 75% chance
   of "good", 50 or more gives 45%, otherwise 15%).
6. **Random events:** after each action there is a 20% chance of one: scrolling
   Bilibili, a friend's dinner invite, the shared AI quota running out, a group
   mate not showing up, a breakdown (only when stress is 80 or more), or dozing
   off (only when energy is below 30).
7. **Ending:** at Thursday 24:00 the score out of 100 is
   `academic x 0.4 + (100 - stress) x 0.15 + life x 0.15 + health x 0.2 + Final Project score / 10`.
   The endings and their score thresholds are in `story.json`; by default
   82 or more: "Legendary Week 7 survivor"; 65 or more: "Close call";
   48 or more: "Barely alive"; below that: "This week beat you". The ending
   shows every task's result and each presentation's result. "Play again"
   starts a completely fresh game.

## 6. Known limitations

- The numbers are rough. In 200 random-play games most scores landed between
  70 and 89, so the balance still needs playtesting with real players.
- The previous full version (roles, random backgrounds, optional events, more
  tests) is on the `main` branch.

## 7. Editing the story

Open `editor/story-editor.html` in a browser (Chrome or Edge work best),
click **打开 story.json** and pick `resources/story.json`.

- **流程总览** (overview) shows the game loop, the 7-day schedule, what each
  location offers, the random events with their chances, and the endings.
  Click any card to open that event.
- Each **event** page lets you edit the title and text, every choice
  (required money, whether it is a "performance" choice) and every result
  (chance weight, minutes, stat changes, task progress/quality, task submission).
  Tick "作为随机事件" to make it a random event with a weight and an optional
  stat condition. Changing an event ID updates every reference to it.
- **日程表**, **地点**, **任务** and **结局** edit the schedule, locations,
  tasks and endings.
- **检查** runs the same checks as the game. **保存** writes back to the file
  in Chrome/Edge; in other browsers it downloads a new `story.json` that you
  copy over `resources/story.json`.

Rules the game relies on: task `T_PROJECT` must exist (it gives the final
bonus); a performance choice needs exactly 3 results (good, okay, bad); stat
names are `academic`, `stress`, `energy`, `life`, `health`, `money`. After
editing, rebuild (or at least copy `story.json` into `build/`) and run the
self-test.
