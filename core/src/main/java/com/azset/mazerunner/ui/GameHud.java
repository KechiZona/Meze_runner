package com.azset.mazerunner.ui;

import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.map.TileType;
import com.azset.mazerunner.model.Player;
import com.azset.mazerunner.model.ScoreManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

public class GameHud implements Disposable {
    private final BitmapFont font = createFont(19);
    private final BitmapFont title = createFont(46);
    private final Texture pixel;
    private final String path = "maze_runner_sprites/assets/hud_";
    private final Texture full = new Texture(path + "heart_full.png");
    private final Texture empty = new Texture(path + "heart_empty.png");
    private final Texture keyOn = new Texture(path + "key_on.png");
    private final Texture keyOff = new Texture(path + "key_off.png");
    private final Texture arrow = new Texture(path + "exit_arrow.png");
    private float exitX;
    private float exitY;

    public GameHud() {
        Pixmap image = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        image.setColor(Color.WHITE);
        image.fill();
        pixel = new Texture(image);
        image.dispose();
    }

    private BitmapFont createFont(int size) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
                Gdx.files.internal("fonts/Oxanium-Medium.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter params =
                new FreeTypeFontGenerator.FreeTypeFontParameter();
        params.size = size;
        params.characters += "İıĞğŞşÇçÖöÜüƏə";
        BitmapFont result = generator.generateFont(params);
        generator.dispose();
        return result;
    }

    boolean canType(char letter) {
        return font.getData().getGlyph(letter) != null
                && (Character.isLetterOrDigit(letter) || " _-".indexOf(letter) >= 0);
    }

    public void setMap(GameMap map) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.getTile(x, y) == TileType.EXIT) {
                    exitX = (x + 0.5f) * map.getTileSize();
                    exitY = (map.getHeight() - y - 0.5f) * map.getTileSize();
                    return;
                }
            }
        }
    }

    void rectangle(SpriteBatch batch, float x, float y, float w, float h, Color color) {
        batch.setColor(color);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    void heading(SpriteBatch batch, String text, float y) {
        title.draw(batch, text, 0, y, 960, Align.center, false);
    }

    void label(SpriteBatch batch, String text, float x, float y, Color color) {
        font.setColor(color);
        font.draw(batch, text, x - 240, y + 7, 480, Align.center, false);
    }

    public void render(SpriteBatch batch, Player player, int maxHealth, ScoreManager score, int level) {
        rectangle(batch, 0, 498, 960, 42, Color.valueOf("061321ed"));
        for (int i = 0; i < maxHealth; i++) {
            Texture heart = i < player.getHealth() ? full : empty;
            batch.draw(heart, 16 + i * 30, 506, 26, 26);
        }
        batch.draw(player.hasKey() ? keyOn : keyOff, 125, 505, 28, 28);
        label(batch, player.hasKey() ? "EXIT OPEN" : "FIND KEY", 216, 519, Color.GOLD);
        label(batch, "MAP " + level, 392, 519, Color.CYAN);

        float dx = exitX - player.getX() - player.getWidth() / 2;
        float dy = exitY - player.getY() - player.getHeight() / 2;
        float angle = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;
        label(batch, "EXIT", 497, 519, Color.WHITE);
        batch.draw(arrow, 526, 503, 16, 16, 32, 32, 1, 1, angle, 0, 0, 32, 32, false, false);

        int time = (int) score.getElapsedSeconds();
        label(batch, "SCORE  " + score.calculateScore(player.getHealth()), 710, 519, Color.GOLD);
        label(batch, String.format("TIME  %02d:%02d", time / 60, time % 60), 883, 519, Color.WHITE);
    }

    @Override
    public void dispose() {
        font.dispose();
        title.dispose();
        pixel.dispose();
        full.dispose();
        empty.dispose();
        keyOn.dispose();
        keyOff.dispose();
        arrow.dispose();
    }
}
