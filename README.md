# Maze Runner

Run the desktop game with a JDK from 17 through 21. Set `JAVA_HOME` on your machine if Gradle needs help finding it.

```sh
./gradlew :lwjgl3:run
```

On Windows use `gradlew.bat` in place of `./gradlew`. On macOS the Gradle run task supplies the required first-thread option.

## Play

Choose Start to enter the original maze in `assets/maps/level3.properties`. Find the key, avoid enemies and reach the exit. The HUD shows health, key status, elapsed time and the score from ScoreManager. MazeRunnerGame owns the simulation. GameOverlay handles menus and passes live values to GameHud.

| Key | Action |
| --- | --- |
| Enter | Start, resume or restart after a result |
| WASD | Move |
| Mouse wheel | Zoom |
| R | Restart during play, pause or results |
| P or Esc | Pause or resume |
| M | Return to the main menu while paused |
| L | Open the local top ten from the main menu |
| Tab | Switch between scores and achievements |
| N | Edit your name from the main menu. Enter saves it |
| Esc | Cancel editing, go back from a panel or exit from the main menu |

## Results and audio

Victories enter the local top ten. Each name keeps its highest score across launches. Names are case insensitive and support up to 12 letters A–Z, digits or underscores. The game stores scores, achievement progress and settings in MazeRunner.local preferences. System Master unlocks after three wins. Previously earned badges are retained.

Open Settings from the main menu or pause panel to change fullscreen mode, music and effects. The game generates audio at startup. Player names can only be changed outside a run.

## Tests and desktop build

```sh
./gradlew :core:test :lwjgl3:jar
java -jar lwjgl3/build/libs/MazeRunner-1.0.0.jar
```

Use `java -XstartOnFirstThread -jar lwjgl3/build/libs/MazeRunner-1.0.0.jar` on macOS.
