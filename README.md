 
# Meteor Strike

**Team 1 · Fall 2026 · CS2212, Western University**
Developed by Ettore Woods, Mayar Al Jawhary, Rayan Ghazal, Sahaib Rakhra and Lance Zou.

---

## 1. What the game is

Meteor Strike is a typing game for kids, built with Java and JavaFX. Asteroids fall toward your planet, and each one carries a word. Type the word to destroy the asteroid before it hits the planet's shield.

* **5 levels (planets):** Moon, Mars, Saturn, Neptune and Titan. Each one has longer words and more asteroids. Every level ends with a titan boss: the Moon Titan, Mars Titan, Saturn Titan, Neptune Titan and finally the Titan King.
* **3 difficulties:** Easy, Normal and Hardcore. They change how many asteroids are on screen, how often power-ups appear, the titan's health and the points you earn.
* **3 power-ups:** Slow Time, Grapeshot and Mega Blast. You earn them by typing coloured asteroids.
* **A playable tutorial** and a How to Play guide.
* **Player accounts** that save progress, typing statistics (WPM, accuracy, errors and more) and best scores automatically.
* **A high-score table** (top 10) for each level.
* **Parental controls:** a parent or teacher password, a parent menu to manage every account, daily or weekly play-time limits, and allowed play hours.
* Everything can be done with the keyboard alone.

---

## 2. Required software and libraries

| What | Version | Do you need to install it? |
|---|---|---|
| Java Development Kit (JDK) | **25** | **Yes.** Any JDK 25 works, for example Eclipse Temurin 25 or Oracle JDK 25. |
| Apache Maven | 3.9.9 | **No.** The Maven Wrapper (`mvnw` / `mvnw.cmd`) in the project downloads it the first time. |
| JavaFX (`javafx-controls`, `javafx-fxml`, `javafx-media`) | 25 | **No.** Maven downloads it. |
| Gson (saves data as JSON) | 2.13.2 | **No.** Maven downloads it. |
| JUnit Jupiter (unit tests) | 5.13.4 | **No.** Maven downloads it. |
| Maven Surefire Plugin (runs the tests) | 3.5.2 | **No.** Maven downloads it. |
| JavaFX Maven Plugin (runs the game) | 0.0.8 | **No.** Maven downloads it. |
| IntelliJ IDEA (optional) | any recent version that supports Java 25 | Only if you want to run the game from an IDE. |

An **internet connection is needed the first time** you build, so Maven can download the libraries. After that the game builds and runs offline.

The steps below are for **Windows**. The game also runs on macOS and Linux with the same steps (use `./mvnw` instead of `mvnw.cmd`).

---

## 3. Building the game from source

### Step 1: Install JDK 25

1. Download a JDK 25 installer for Windows (x64), for example Eclipse Temurin 25 from <https://adoptium.net>.
2. Run the installer. On the "Custom Setup" page, turn on **Set JAVA_HOME variable** and **Add to PATH**.
3. Open a **new** Command Prompt and check the version:

   ```
   java -version
   ```

   It must say version **25**. If it shows an older version, or `java` is not found, see step 4.
4. Only if step 3 failed: set `JAVA_HOME` by hand.
   1. Open **Start → "Edit the system environment variables" → Environment Variables**.
   2. Under *System variables* click **New**. Set the name to `JAVA_HOME` and the value to the JDK folder, for example `C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot`.
   3. Edit **Path** and add `%JAVA_HOME%\bin` at the top.
   4. Close the window, open a new Command Prompt and run `java -version` again.

### Step 2: Get the source code

Clone the repository with Git, or download it as a ZIP from GitLab and unzip it. The project folder (the one with `pom.xml`, `mvnw.cmd` and `src`) is called the *project folder* below.

### Step 3: Compile

Open a Command Prompt in the project folder and run:

```
mvnw.cmd clean compile
```

The first run downloads Maven, JavaFX, Gson and the plugins, so it takes a few minutes. It should end with **BUILD SUCCESS**. The compiled classes go in `target\classes`.

On macOS or Linux, run `chmod +x mvnw` once, then use `./mvnw clean compile`.

### Step 4 (optional): Run the unit tests

```
mvnw.cmd clean test
```

This runs the JUnit tests in `src\test\java` and should end with **Tests run: 277, Failures: 0, Errors: 0** and **BUILD SUCCESS**. The tests use temporary folders, so they do not touch your saved game data.

---

## 4. Running the game

### Option A: Command line (recommended)

In the project folder run:

```
mvnw.cmd javafx:run
```

This uses the compiled game and opens the **METEOR STRIKE** window. If you have not compiled yet, it compiles first.

### Option B: IntelliJ IDEA

1. **File → Open**, then pick the project folder. IntelliJ reads `pom.xml` and downloads the libraries.
2. **File → Project Structure → Project** and set the SDK to JDK 25.
3. Open `src/main/java/meteorstrike/Launcher.java` and click the green **Run** arrow next to `main`.
   * Run **`Launcher`**, not `Main`. Running `Main` directly gives "JavaFX runtime components are missing".
   * A console warning such as "Unsupported JavaFX configuration: classes were loaded from 'unnamed module'" is harmless.
   * You can also run the game from the Maven tool window: **Plugins → javafx → javafx:run**.

### Where the game saves

Everything is saved in a folder called **`data`** inside the folder the game is started from. That is the project folder for both options above. The game creates the folder the first time it runs.

```
data\
  settings.json          parent password
  highscores.json        top 10 for each level
  players\<username>\    credentials.json, progress.json, statistics.json
```

To start again from nothing (no accounts, no parent password), close the game and delete the `data` folder.

---

## 5. Accounts and passwords

**There are no built-in accounts and no default parent password.** The game starts with an empty `data` folder, and you create everything yourself:

* **Player passwords** need **6 or more characters, at least 1 number and at least 2 symbols** (for example `!@#`).
* **The parent / teacher password** needs **4 or more characters**.
* Usernames cannot be blank, cannot use `/ \ : * ? " < > |` or `..`, and are case-insensitive (`Kid1` and `kid1` are the same account).

For marking, we suggest:

| Account | Username | Password |
|---|---|---|
| Parent / teacher | (no username) | `teach` |
| Player with parental controls | `kid1` | `typ!ng#1` |
| Player without parental controls | `kid2` | `typ!ng#2` |

To set these up from an empty `data` folder:

1. Start the game. On the main menu choose **LOG IN → CREATE ACCOUNT**.
2. Enter `kid1` and `typ!ng#1` twice. Tick **Enable parental controls** and enter `teach` in **New parent password**. Click **CREATE**. This also sets the parent password.
3. Choose **CREATE ACCOUNT** again for `kid2` / `typ!ng#2`, leaving the box unticked. Because a parent password now exists, the popup asks for **Parent password (required)**: enter `teach`.
4. Log in as `kid1` or `kid2`.

---

## 6. User guide

### Main menu (before logging in)

The first screen shows the game's name and the credits, with these buttons:

* **LOG IN:** log in, or create an account with **CREATE ACCOUNT**.
* **HIGH SCORES:** the top 10 for each planet.
* **HOW TO PLAY:** a 6-step illustrated guide. **TRY IT!** starts the tutorial level, but you must be logged in.
* **PARENT / TEACHER:** the parental controls (see section 7).
* **EXIT:** asks "Exit Meteor Strike?" (YES / NO).

### Player screen (after logging in)

It shows your total points, best WPM and levels cleared, with these buttons:

* **START NEW GAME:** continue from your current level.
* **SELECT LEVEL:** pick a planet. Locked planets cannot be picked. The info panel shows the goal, the titan, the WPM you need for each difficulty and your best score. Choose **EASY**, **NORMAL** or **HARDCORE**, then **START LEVEL**.
* **HOW TO PLAY** and **HIGH SCORES**, as on the main menu. Your own score is marked "(you)".
* **STATS & SETTINGS:**
  * **SESSION** and **LIFETIME** typing statistics: total points, best and average WPM, accuracy, errors, words typed, time played, bosses defeated and boosters (power-ups) used.
  * Settings: **Sound** ON/OFF and **Default difficulty**.
  * **CHANGE PASSWORD:** needs your current password. An account with parental controls also needs the parent password.
  * **PARENT / TEACHER MENU.**
* **PARENT / TEACHER:** the parental controls.
* **LOG OUT:** back to the main menu.
* **EXIT:** asks "Do you want to exit the game?". YES saves and closes the game.

### Playing a level

* Asteroids fall toward the planet at the bottom, each with a word. **Type the first letter** to lock onto an asteroid, then type the rest of the word. Upper and lower case both work.
* **Each finished word destroys its asteroid.** Longer words come on bigger asteroids that are worth more:

  | Word length | Asteroid | Easy (×0.75) | Normal (×1) | Hardcore (×1.5) |
  |---|---|---|---|---|
  | 1–5 letters | small | 8 | 10 | 15 |
  | 6–8 letters | medium | 38 | 50 | 75 |
  | 9+ letters | big | 75 | 100 | 150 |

* **A wrong key costs 5 points.** The score never goes below 0.
* **The shield has 5 bars.** Each asteroid that reaches the planet takes one bar, and the bar at the bottom turns from green to yellow to red. At 0 the level is lost ("SHIELD DOWN"), and you can **RETRY**.
* **Destroy the goal number of asteroids** (Moon 10, Mars 15, Saturn 20, Neptune 25, Titan 30) and the level's **titan** appears:
  * Asteroids you type now fly into the titan, and each letter takes 1 HP.
  * The titan attacks every 10 seconds and takes 1 shield bar.
  * Bring its HP to 0 to clear the level and unlock the next planet.
  * Beating the Titan King on Titan clears the game.
* **Power-ups:** type a coloured asteroid to earn one (you can hold up to 3 of each), then press its number key:
  * **1 · Slow Time:** asteroids fall at 40% speed for 5 seconds.
  * **2 · Grapeshot:** the next word you finish also destroys every asteroid within a short distance of it.
  * **3 · Mega Blast:** destroys every asteroid on screen. On Easy and Normal you get a free Mega Blast when the screen fills up ("FREE MEGA BLAST! PRESS 3").
* **Pause:** press **Esc** or **0** (or click PAUSE). The pause menu has **RESUME**, **RESTART LEVEL** and **QUIT TO MENU**.
* **The game saves automatically** at the end of every level, win or lose ("Game successfully saved"), and whenever you change a setting.

### The tutorial

**HOW TO PLAY → TRY IT!** starts a practice level: every word is "asteroid" and the shield cannot break. Destroy 5 asteroids to finish. The tutorial does not change your saved progress, lifetime statistics or high scores.

### Keyboard controls

| Key | Where | What it does |
|---|---|---|
| Tab / Shift+Tab | menus | move between buttons and fields |
| Enter | menus | press the selected button or log in |
| Esc | menus | go back. On the player screen it logs out. |
| Esc or 0 | in a level | pause or resume |
| letters | in a level | type words |
| 1 / 2 / 3 | in a level | Slow Time / Grapeshot / Mega Blast |
| 1–5 | Select Level | pick a planet |
| F11 | anywhere | full screen on or off |

---

## 7. Parental controls

Parental controls are part of the game; there is no separate program to build or install.

### How to open them

* From the **main menu**, click **PARENT / TEACHER**, or
* After logging in, click **PARENT / TEACHER** on the player screen, or **STATS & SETTINGS → PARENT / TEACHER MENU**.

The first time, there is no parent password yet. The screen says "No parent password yet. Choose one to set it up." Type a password (4+ characters) twice. After that, the parent password is asked for every time. The parent password can also be set while creating the first account, by ticking **Enable parental controls** (see section 5).

### What a parent can do

The parent menu shows a table of **every account** on the computer: username, progress, score, time limit and play hours. Select a player in the table, then use:

* **CREATE ACCOUNT:** once a parent password exists, only a parent can create accounts.
* **VIEW STATS & PROGRESS:** the player's lifetime statistics, current level, levels cleared, difficulty and best scores.
* **RESET PASSWORD:** give the player a new password (it must follow the password rule).
* **RESET TYPING STATS:** set the player's statistics and best scores back to zero.
* **SET PLAY TIME LIMIT:** a number of minutes per day (**DAILY**) or per week (**WEEKLY**). Enter 0 to remove the limit. When the limit is used up, the player sees "TIME'S UP" and cannot start a level. A level already in progress can be finished, and the tutorial is still allowed.
* **SET PLAY HOURS:** the hours of the day the player may play, by the computer's clock. Enter times like `4 PM` or `16:00`. For overnight hours, make the end time earlier than the start, for example 8 PM to 7 AM. Outside these hours the player sees "NOT PLAY TIME". **ALLOW ANY TIME** removes the hours.
* **RESET HIGH SCORES:** clear every high-score table.
* **< BACK:** leave the parent menu. Parent mode locks again, so the password is needed next time.

A player whose account has parental controls also needs the parent password to change their own password.

---

## 8. Notes for the TA

* **Fastest way to check everything:** create the accounts in section 5, then:
  1. Log in as `kid1` and play the tutorial and level 1 on Easy.
  2. Open the parent menu with `teach`.
* **You do not need to play every level to see later planets.** To unlock them quickly, close the game and edit `data\players\kid1\progress.json`: set `"currentLevel": 5` and `"completedLevels": [1, 2, 3, 4]`.
* **To test the time limit quickly,** set a 1-minute DAILY limit for a player, play one level, then try to start another.
* **The parent password also works as a player's password on the LOG IN screen.** A parent or teacher can open any player's account with it.
* **If a save file is damaged,** the game does not crash. That file's data starts again from empty (for example progress back to level 1); if a player's `credentials.json` is damaged, that account can no longer log in.
* **No sound:** the Sound ON/OFF setting is saved for each player, but this version of the game has no sound effects.
* **Test results** are on the project wiki (Test Plan page).
* **Javadoc** for every class can be generated with `mvnw.cmd javadoc:javadoc` and is written to `target\reports\apidocs`.
