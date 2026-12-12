# Maze Runner

Run the desktop game with a JDK from 17 through 21. Set `JAVA_HOME` on your machine if Gradle needs help finding it.

```sh
./gradlew :lwjgl3:run
```

On Windows use `gradlew.bat` in place of `./gradlew`. On macOS the Gradle run task supplies the required first-thread option.

## Motherboards

You play as a virus. Choose a motherboard and reach the port below its CPU. I/O Port starts in the bottom left, RAM Bus starts in the bottom right, and Core Lock requires a key from the central chamber. Avoid the orange robots and traps.

## Controls

| Key | Action |
| --- | --- |
| 1, 2, 3 | Choose a level from the menu |
| Enter | Start, resume, retry or advance after winning |
| WASD or arrow keys | Move |
| Shift | Sprint |
| Mouse wheel | Zoom |
| R | Restart the current level |
| P or Esc | Pause or resume. Esc returns from results or ranks and quits from the main menu |
| M | Return to the main menu while paused |
| L | Show the local top ten from the main menu |
| N | Set your player name in the main menu |

Reach the exit with at least one health point. Levels 1 and 2 start unlocked. In Level 3, collect the key to open the exit. The HUD shows health, key status, the objective, score and elapsed time. Each run starts with 1,000 points. Each full second costs two points and each missing health point costs 100. Restarting resets both the timer and the score. Traps and enemies share a two-second damage cooldown.

## Tests and desktop build

```sh
./gradlew :core:test :lwjgl3:jar
java -jar lwjgl3/build/libs/MazeRunner-1.0.0.jar
```

Use `java -XstartOnFirstThread -jar lwjgl3/build/libs/MazeRunner-1.0.0.jar` on macOS.

Maps live in `assets/maps`. Enemy and item coordinates use the same top-left origin as terrain. Place `enemy`, `key`, or `lifePickup` on walkable tiles and use suffixes such as `enemy.2` for extra objects. A key property locks the exit until the player collects a key. A life pickup restores one missing health point and stays available when health is full.

`GameLevel` owns each run's simulation and pickup state. `MazeRunnerGame` handles input and level transitions. `GameOverlay` draws the menu and uses `GameHud` for the in-game status bar. The older architecture snapshot in `AllInfosForAI.md` predates these changes.

## Results and audio

Each CPU capture records one local score. After the final board, Enter opens the leaderboard. The ten highest scores and audio settings persist in the desktop preferences named `MazeRunner.local`. SFX and music can be toggled independently in the pause panel. The game draws the artwork and generates the short audio loops at startup or first use.
