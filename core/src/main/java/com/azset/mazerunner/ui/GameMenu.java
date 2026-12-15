package com.azset.mazerunner.ui;

import com.azset.mazerunner.GameAudio;
import com.azset.mazerunner.MazeRunnerGame;
import com.azset.mazerunner.controls.KeyBindings;
import com.azset.mazerunner.controls.KeyBindingsSaver;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.io.IOException;
import java.io.Writer;
import java.util.List;
import com.azset.mazerunner.model.Leaderboard;

public class GameMenu {
    private enum Page { MAIN, NAME, SCORES, MAPS, CONTROLS, AUDIO, PAUSE, RESULT, PLAY }

    private final MazeRunnerGame game;
    private final KeyBindings keys;
    private final GameAudio audio;
    private final GameHud hud;
    private final Leaderboard board = new Leaderboard();
    private String typedName = "";
    private int scoreMap = 1;
    private List<String> names;
    private Page page = Page.MAIN;
    private Page previous = Page.MAIN;
    private String title;
    private String[] rows;
    private int selected;
    private boolean waiting;
    private String message = "";
    private final Vector2 mouse = new Vector2();

    public GameMenu(MazeRunnerGame game, KeyBindings keys, GameAudio audio, GameHud hud) {
        this.game = game;
        this.keys = keys;
        this.audio = audio;
        this.hud = hud;
        mainMenu();
    }

    private void open(Page next, String heading, String... options) {
        page = next;
        title = heading;
        rows = options;
        selected = 0;
        waiting = false;
        message = "";
    }

    private void mainMenu() {
        audio.playMusic("menu");
        open(Page.MAIN, "MAZE RUNNER", "Play", "Player name", "Leaderboard", "Controls", "Sound", "Quit");
    }

    public boolean playing() {
        return page == Page.PLAY;
    }

    private void resume() {
        page = Page.PLAY;
        audio.playMusic("game");
    }

    public void pause() {
        audio.playMusic("pause");
        open(Page.PAUSE, "PAUSED", "Resume", "Controls", "Sound", "Restart", "Main menu");
    }

    public void finish(boolean won, int score, int level) {
        scoreMap = level;
        if (won) {
            board.saveScore(level, score);
        }
        audio.playMusic("menu");
        open(Page.RESULT, won ? "VICTORY" : "GAME OVER", "Play again", "Select map", "Leaderboard", "Main menu");
        message = board.getName() + "     /     Final score   " + score;
    }

    private void back() {
        if (page == Page.PAUSE) {
            resume();
        } else if ((page == Page.CONTROLS || page == Page.AUDIO) && previous == Page.PAUSE) {
            pause();
        } else if (page != Page.MAIN) {
            mainMenu();
        }
    }

    public boolean typeName(char letter) {
        if (page != Page.NAME) {
            return false;
        }
        if (letter == 8 && !typedName.isEmpty()) {
            typedName = typedName.substring(0, typedName.length() - 1);
        } else if (typedName.length() < 14 && hud.canType(letter)) {
            typedName += letter;
        }
        message = "";
        return true;
    }

    private void showScores(int level) {
        scoreMap = level;
        names = board.topPlayers(level);
        open(Page.SCORES, "LEADERBOARD", "Map", "Back");
    }

    private void choose() {
        switch (rows[selected]) {
            case "Play", "Select map" ->
                    open(Page.MAPS, "SELECT MAP", "Map 1     21 x 15", "Map 2     30 x 38", "Map 3     25 x 20", "Back");
            case "Player name" -> {
                typedName = "";
                open(Page.NAME, "PLAYER NAME", "Save", "Cancel");
            }
            case "Save" -> {
                if (typedName.isBlank()) {
                    message = "Enter a name first";
                    return;
                }
                board.setName(typedName);
                mainMenu();
            }
            case "Cancel" -> mainMenu();
            case "Leaderboard" -> showScores(scoreMap);
            case "Controls" -> {
                previous = page;
                open(Page.CONTROLS, "CONTROLS", "Up", "Down", "Left", "Right",
                        "Sprint", "Pause", "Reset defaults", "Back");
            }
            case "Sound" -> {
                previous = page;
                open(Page.AUDIO, "SOUND", "Music", "Effects", "Back");
            }
            case "Resume" -> resume();
            case "Restart", "Play again" -> {
                game.restartGame();
                resume();
            }
            case "Main menu" -> mainMenu();
            case "Quit" -> Gdx.app.exit();
            case "Back" -> back();
            case "Reset defaults" -> {
                keys.resetToDefaults();
                saveKeys();
            }
            default -> {
                if (page == Page.MAPS) {
                    game.loadMap(selected + 1);
                    resume();
                } else if (page == Page.CONTROLS) {
                    waiting = true;
                    message = "Press a key     /     Backspace to cancel";
                }
            }
        }
    }

    private int[] bindings() {
        return new int[]{keys.getUp(), keys.getDown(), keys.getLeft(),
                keys.getRight(), keys.getSprint(), keys.getPause()};
    }

    private void saveKeys() {
        try (Writer writer = Gdx.files.local("user-controls.properties").writer(false, "UTF-8")) {
            new KeyBindingsSaver().save(keys, writer);
            message = "Controls saved";
        } catch (IOException | GdxRuntimeException e) {
            message = "Could not save. Changes apply to this session.";
        }
    }

    private void bind(int key) {
        if (key == Keys.BACKSPACE) {
            waiting = false;
            message = "";
            return;
        }
        if (key == Keys.R || Keys.toString(key) == null) {
            message = "Reserved key. Pick another or press Backspace.";
            return;
        }
        int[] current = bindings();
        for (int i = 0; i < current.length; i++) {
            if (i != selected && key == current[i]) {
                message = "Already used for " + rows[i] + ". Pick another key.";
                return;
            }
        }
        switch (selected) {
            case 0 -> keys.setUp(key);
            case 1 -> keys.setDown(key);
            case 2 -> keys.setLeft(key);
            case 3 -> keys.setRight(key);
            case 4 -> keys.setSprint(key);
            case 5 -> keys.setPause(key);
        }
        waiting = false;
        saveKeys();
    }

    private int rowY(int index) {
        if (page == Page.SCORES) return index == 0 ? 377 : 93;
        if (page == Page.NAME) return 210 - index * 42;
        return 240 + (rows.length - 1) * 21 - index * 42;
    }

    public void update(Viewport viewport) {
        if (waiting) {
            for (int key = 1; key <= 255; key++) {
                if (Gdx.input.isKeyJustPressed(key)) {
                    bind(key);
                    break;
                }
            }
            return;
        }
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)
                || (page == Page.PAUSE && Gdx.input.isKeyJustPressed(keys.getPause()))) {
            back();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Keys.UP)) {
            selected = (selected + rows.length - 1) % rows.length;
        }
        if (Gdx.input.isKeyJustPressed(Keys.DOWN)) {
            selected = (selected + 1) % rows.length;
        }

        boolean click = Gdx.input.justTouched();
        viewport.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        boolean hit = false;
        if (click || Gdx.input.getDeltaX() != 0 || Gdx.input.getDeltaY() != 0) {
            for (int i = 0; i < rows.length; i++) {
                if (Math.abs(mouse.x - 480) < 185 && Math.abs(mouse.y - rowY(i)) < 19) {
                    selected = i;
                    hit = click;
                }
            }
        }
        boolean enter = Gdx.input.isKeyJustPressed(Keys.ENTER);
        if (page == Page.SCORES && selected == 0) {
            if (Gdx.input.isKeyJustPressed(Keys.LEFT) || (hit && mouse.x < 480)) {
                showScores(scoreMap == 1 ? 3 : scoreMap - 1);
            } else if (Gdx.input.isKeyJustPressed(Keys.RIGHT) || enter || hit) {
                showScores(scoreMap % 3 + 1);
            }
            return;
        }
        if (page == Page.AUDIO && selected < 2) {
            if (Gdx.input.isKeyJustPressed(Keys.LEFT) || (hit && mouse.x < 480)) {
                audio.changeVolume(selected == 0, -10);
            } else if (Gdx.input.isKeyJustPressed(Keys.RIGHT) || enter || hit) {
                audio.changeVolume(selected == 0, 10);
            }
        } else if (hit || enter) {
            choose();
        }
    }

    public void render(SpriteBatch batch) {
        hud.rectangle(batch, 0, 0, 960, 540, Color.valueOf("030b19ca"));
        int top = rowY(0) + 90;
        if (page == Page.NAME) top = 409;
        hud.heading(batch, title, top);
        hud.rectangle(batch, 449, top - 55, 62, 3, Color.CYAN);
        if (page == Page.NAME) {
            hud.label(batch, typedName + "_", 480, 285, Color.CYAN);
        }
        if (page == Page.SCORES) {
            hud.rectangle(batch, 295, 126, 370, 223, Color.valueOf("071526ec"));
            if (names.isEmpty()) {
                hud.label(batch, "No wins yet", 480, 240, Color.WHITE);
            }
            for (int i = 0; i < names.size(); i++) {
                String name = names.get(i);
                int y = 325 - 35 * i;
                hud.label(batch, "" + (i + 1), 321, y, Color.GOLD);
                hud.label(batch, name, 463, y, Color.WHITE);
                hud.label(batch, "" + board.getScore(scoreMap, name), 621, y, Color.CYAN);
            }
        }
        int[] current = bindings();
        for (int i = 0; i < rows.length; i++) {
            int y = rowY(i);
            Color ink = i == selected ? Color.BLACK : Color.WHITE;
            Color fill = i == selected ? Color.valueOf("57f4dd") : Color.valueOf("102539f5");
            hud.rectangle(batch, 295, y - 18, 370, 36, fill);
            if (page == Page.SCORES && i == 0) {
                hud.label(batch, "<     Map " + scoreMap + "     >", 480, y, ink);
            } else if (page == Page.CONTROLS && i < current.length) {
                String key = waiting && selected == i ? "..." : Keys.toString(current[i]);
                hud.label(batch, rows[i], 365, y, ink);
                hud.label(batch, key, 585, y, ink);
            } else if (page == Page.AUDIO && i < 2) {
                int volume = i == 0 ? audio.getMusicVolume() : audio.getEffectsVolume();
                hud.label(batch, "<     " + rows[i] + "    " + volume + "%     >", 480, y, ink);
            } else {
                hud.label(batch, rows[i], 480, y, ink);
            }
        }
        String hint = "Up / Down     Enter to select     Esc to go back";
        if (page == Page.MAIN) hint = "Playing as " + board.getName() + "     /     Collect the key and reach the exit";
        if (page == Page.NAME) hint = "Type a name (1-14 characters)     /     Enter to save";
        if (page == Page.SCORES) hint = "Top 6 wins     /     Left and Right to switch maps";
        if (page == Page.AUDIO) hint = "Left / Right to adjust volume";
        if (page == Page.CONTROLS) hint = "Select a control to change it     /     R to restart in game";
        hud.label(batch, message.isEmpty() ? hint : message, 480, 42, Color.GOLD);
    }
}
