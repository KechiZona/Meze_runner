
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

    public GameHud() {
        font = createFont();
    }

    private BitmapFont createFont() {

        FreeTypeFontGenerator generator =
                new FreeTypeFontGenerator(
                        Gdx.files.internal("fonts/Oxanium-Medium.ttf")
                );

        try {
            FreeTypeFontGenerator.FreeTypeFontParameter params =
                    new FreeTypeFontGenerator.FreeTypeFontParameter();

            params.size = 20;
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
            int health,
            int maxHealth,
            boolean hasKey,
            int score,
            float elapsedSeconds) {

        int totalSeconds = Math.max(0, (int) elapsedSeconds);
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;

        String leftHud = String.format(
                "HP: %d/%d   KEY: %s",
                Math.max(0, health),
                maxHealth,
                hasKey ? "YES" : "NO"
        );

        String rightHud = String.format(
                "SCORE: %04d   TIME: %02d:%02d",
                Math.max(0, score),
                minutes,
                seconds
        );

        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();

        float topY = height - 24f;

        font.setColor(hasKey ? Color.LIME : Color.CYAN);
        font.draw(batch, leftHud, 20f, topY);

        layout.setText(font, rightHud);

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
