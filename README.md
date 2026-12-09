# DKU Campus Life: Week 7 Survival Trial

COMPSCI 201 · Fall 2026, Session 2 · Final Group Project

Group members: Arric Shi, Tianqi Yin, Minghua Su

A Java Swing game about getting through the last week of classes at DKU.
You have seven days to work on a final project, prepare presentations, and
manage your energy, stress, health, social life, and money. Classes and deadlines
follow a fixed schedule, while random events can interrupt your plans.

The game runs from **Friday, December 4 at 08:00 to Thursday, December 10 at
24:00**, with four possible endings. The game interface is in English.

## Run

Install Java 8 or newer, then run this command from the project folder:

```sh
java -jar Week7SurvivalTrial.jar
```

You can also open the project in IntelliJ IDEA and run `week7.App`.
The included module file marks `src`, `test`, and `resources` as their
respective source, test, and resource folders.

## How to play

Enter your name and assign points to four starting attributes: STEM,
Humanities, Resilience, and Family Wealth. Each ranges from 1 to 5, with
at most 14 points in total. STEM and Humanities affect task progress and
quality, Resilience reduces stress gains, and Family Wealth sets your
starting money (`50 + 50 × wealth`).

Click a building on the map to move there. Walking takes up to 10 minutes
and does not use an action. The buttons on the right let you work on a task
or do an activity at your current location.

You get **three actions per day**. After those actions and any events they
trigger, the game advances through the remaining schedule and sends you back
to the dorm to sleep. A new day starts at 08:00. Sleeping restores 80 energy
and 5 health, and reduces stress by 10, within the stat limits.

| Location | Activities |
| --- | --- |
| Dorm | Rest for one hour |
| Library | Work on the Final Project or Final Presentation |
| Academic Building | Prepare for the Simulation |
| Dining Hall | Eat a meal (¥25) |
| Student Center | Relax (¥40) or hang out with friends (¥60) |
| Gym | Work out |
| Lawn | Take a walk |

Working on a task normally takes an hour. Choose **Push progress** or
**Polish quality**; both contribute to the task's score, which is the average
of its progress and quality. Low energy reduces how much work you get done.

Classes, presentations, and deadlines happen automatically when their time
arrives. If an activity reaches the next scheduled event, it ends early and
its stat changes and task gains are scaled to the time spent. Results appear
in the log at the bottom of the window, with the newest entry first.

After you continue from an activity or random-event result, there is a 20%
chance of another random event. These include a dinner invitation, watching
too many videos, or a teammate missing a group meeting. Some depend on your
stats or whether the Final Project has been submitted.

### Schedule

| Day | Events |
| --- | --- |
| Mon 12/07 | Simulation 10:00; CS201 13:15; Swimming 18:00 |
| Tue 12/08 | CS201 13:15 |
| Wed 12/09 | Simulation 10:00; CS201 13:15; Swimming 18:00; Final Project deadline 23:50 |
| Thu 12/10 | Simulation 10:00; CS201 13:15; Final Presentation 16:15 |

### Score and endings

At the end of Thursday, the game rounds the following score to an integer:

```text
Academic × 0.40 + (100 − Stress) × 0.15
+ Life × 0.15 + Health × 0.20 + Project bonus
```

The Project bonus is one tenth of the Final Project's task score, awarded
only if it has been submitted.

| Score | Ending |
| --- | --- |
| 76–100 | I. Legendary Week 7 Survivor |
| 59–75 | II. Close Call |
| 42–58 | III. Barely Alive |
| 0–41 | IV. This Week Won |

The ending screen also shows each task's progress and quality.
Choose **Play again** to reset the game.

## Build from source

Building requires a JDK. The commands below use JDK 9 or newer and target
Java 8. With JDK 8, omit `--release 8`.

Run the commands from the project folder, using an empty `build/` directory
so old compiled classes are not included in the JAR.

**macOS / Linux**

```sh
mkdir -p build
javac --release 8 -encoding UTF-8 -d build src/week7/*.java
cp -R resources/images build/
cp resources/story.txt build/
java -cp build week7.App
```

**Windows PowerShell**

```powershell
New-Item -ItemType Directory -Force build | Out-Null
javac --release 8 -encoding UTF-8 -d build (Get-ChildItem src/week7/*.java | ForEach-Object { $_.FullName })
Copy-Item -Recurse -Force resources/images build/
Copy-Item -Force resources/story.txt build/
java -cp build week7.App
```

To package the compiled game and resources, run:

```sh
jar cfe Week7SurvivalTrial.jar week7.App -C build .
```

## Tests

After building, compile the test into a separate folder:

```sh
javac --release 8 -encoding UTF-8 -cp build -d build-test test/week7/SelfTest.java
```

Run it on macOS / Linux:

```sh
java -Djava.awt.headless=true -cp "build:build-test" week7.SelfTest
```

On Windows:

```powershell
java -Djava.awt.headless=true -cp "build;build-test" week7.SelfTest
```

`SelfTest` runs without opening a window. It includes 200 random games to
check that the game finishes and attends every scheduled event, along with
checks for replay, scoring, the daily action limit, insufficient money,
crossing midnight, and task conditions on random events.

## Project files

| Path | Purpose |
| --- | --- |
| `src/week7/App.java` | Program entry point |
| `src/week7/Game.java` | Game state, actions, time, scoring, and event rules |
| `src/week7/MainFrame.java` | Swing window, controls, and image loading |
| `src/week7/MapPanel.java` | Map drawing and location clicks |
| `src/week7/Story.java` | Reads the story file |
| `src/week7/Task.java`, `Event.java`, `Option.java`, `Outcome.java`, `ScheduleEntry.java`, `Location.java` | Data objects used by the game |
| `resources/story.txt` | Tasks, locations, schedule, events, and endings |
| `resources/images/` | Map background, campus photos, portrait, and window icon |
| `editor/story-editor.html` | Browser tool for editing the story |
| `test/week7/SelfTest.java` | Tests for the game logic |

The game uses `ArrayList` for lists of tasks, locations, and choices;
`HashMap` for event lookup, stats, and cached images; `PriorityQueue` for
scheduled events in time order; and `ArrayDeque` for the most recent 30 log
entries. `ScheduleEntry` implements `Comparable` to order the queue by time.

## Edit the story

Open `editor/story-editor.html` in a browser and click **打开 story.txt** to
select `resources/story.txt`. The editor lets you change events, choices,
outcomes, the schedule, locations, tasks, and endings.

Click **检查** to check for issues such as missing event references or empty
choices, then **保存**. If the browser supports writing to the selected file,
the editor saves directly; otherwise it downloads a new `story.txt` for you
to copy into `resources/`.

The file uses one record per line, with fields separated by `|` and `-` for
empty fields. Keep the `T_PROJECT` task ID, give performance choices exactly
three outcomes in good/average/poor order, and list endings from highest to
lowest score. The file's comments describe each record format.

After editing, copy the updated story into `build/`, run the tests, and
repackage the JAR. An existing JAR keeps its bundled story until rebuilt.
