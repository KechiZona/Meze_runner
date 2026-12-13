
package com.azset.mazerunner.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.Disposable;

public class GameHud implements Disposable {

    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();

    private int lastHealth=-1, lastMax=-1, lastTime=-1, lastScore=-1;
    private boolean lastKey;
    private String leftHud, rightHud;

    public GameHud() {
        font = createFont(20);
    }

    public static BitmapFont createFont(int size) {

        FreeTypeFontGenerator generator =
                new FreeTypeFontGenerator(
                        Gdx.files.internal("fonts/Oxanium-Medium.ttf")
                );

        try {
            FreeTypeFontGenerator.FreeTypeFontParameter params =
                    new FreeTypeFontGenerator.FreeTypeFontParameter();

            params.size = size;
            params.color = Color.WHITE;
            params.borderWidth = 1f;
            params.borderColor = new Color(
                    0.02f, 0.06f, 0.12f, 1f
            );

            return generator.generateFont(params);

        } finally {
            generator.dispose();
        }
    }

    public void render(
            SpriteBatch batch,
            float width,
            float height,
            int health,
            int maxHealth,
            boolean hasKey,
            int score,
            float elapsedSeconds) {

        int totalSeconds = Math.max(0, (int) elapsedSeconds);
        if (health!=lastHealth || maxHealth!=lastMax || hasKey!=lastKey || leftHud==null) {
            leftHud = "HP: " + Math.max(0, health) + "/" + maxHealth + "   KEY: " + (hasKey?"YES":"NO");
            lastHealth=health;
            lastMax=maxHealth;
            lastKey=hasKey;
        }
        if (totalSeconds!=lastTime || score!=lastScore) {
            rightHud = String.format(java.util.Locale.ROOT, "SCORE: %04d   TIME: %02d:%02d",
                    Math.max(0,score),totalSeconds/60,totalSeconds%60);
            layout.setText(font, rightHud);
            lastTime=totalSeconds;
            lastScore=score;
        }

        float topY = height - 16f;

        font.setColor(hasKey ? Color.LIME : Color.CYAN);
        font.draw(batch, leftHud, 20f, topY);

        font.setColor(Color.GOLD);
        font.draw(
                batch,
                rightHud,
                width - layout.width - 20f,
                topY
        );
    }

    @Override
    public void dispose() {
        font.dispose();
    }
}
