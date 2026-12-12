package com.azset.mazerunner;

import com.azset.mazerunner.model.Player;
import com.azset.mazerunner.ui.GameHud;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

/** Fixed-size overlay inside the same 16:9 viewport as the world. */
final class GameOverlay implements Disposable {
    private static final Color MINT = Color.valueOf("62f2cb");
    private static final Color MUTED = Color.valueOf("bdd0e6");
    private final Matrix4 projection = new Matrix4().setToOrtho2D(0, 0, 960, 540);
    private final BitmapFont font = new BitmapFont();
    private final SpriteBatch batch;
    private final Texture pixel;
    private final GameHud hud = new GameHud();

    GameOverlay(SpriteBatch batch) {
        this.batch = batch;
        Pixmap image = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        image.setColor(Color.WHITE);
        image.fill();
        pixel = new Texture(image);
        image.dispose();
    }

    void draw(GameLevel level, int number) {
        batch.setProjectionMatrix(projection);
        batch.begin();
        if (level == null) {
            line("MAZE RUNNER", 424, 4, MINT);
            line("Choose a maze", 325, 1.5f, MUTED);
            line("[1]   Level 1          [2]   Level 2          [3]   Level 3", 265, 2, Color.WHITE);
            line("Find the exit. Collect the key if the door is locked.", 180, 1.4f, MUTED);
            line("WASD / arrows   Move       Shift   Sprint       Wheel   Zoom", 112, 1.3f, Color.WHITE);
            line("Enter   Start level 1       R   Restart       Esc   Menu / Quit", 65, 1.3f, MINT);
        } else if (level.isComplete() || level.player().isDead()) {
            panel(0, 540);
            boolean won = level.isComplete();
            line(won ? "LEVEL COMPLETE" : "GAME OVER", 365, 3, won ? MINT : Color.SALMON);
            line("Score   " + level.score() + "          Time   " + (int) level.elapsedSeconds() + "s",
                    317, 1.5f, MUTED);
            if (won) {
                line(number < MazeRunnerGame.LEVEL_COUNT ? "Enter   Next level" : "Enter   Level menu",
                        275, 1.8f, Color.WHITE);
            }
            line("R   Restart          Esc   Level menu", 205, 1.5f, MUTED);
        } else {
            panel(502, 38);
            String status = level.exitOpen() ? "Exit open" : "Find the key";
            hud.render(batch, 960, 540, level.player().getHealth(), Player.MAX_HEALTH,
                    level.player().hasKey(), level.score(), level.elapsedSeconds());
            line("Level " + number + "     " + status, 529, 1.3f, Color.WHITE);
        }
        batch.end();
    }

    private void panel(int y, int height) {
        batch.setColor(0.025f, 0.045f, 0.09f, 0.87f);
        batch.draw(pixel, 0, y, 960, height);
        batch.setColor(Color.WHITE);
    }

    private void line(String text, int y, float scale, Color color) {
        font.setColor(color);
        font.getData().setScale(scale);
        font.draw(batch, text, 0, y, 960, Align.center, false);
    }

    @Override
    public void dispose() {
        hud.dispose();
        font.dispose();
        pixel.dispose();
    }
}
