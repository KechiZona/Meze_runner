
package com.azset.mazerunner.model;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public class KeyRenderer {

    private final Texture keyTexture;

    public KeyRenderer() {

        keyTexture = new Texture(
                Gdx.files.internal(
                        "maze_runner_sprites/assets/key.png"
                )
        );

        keyTexture.setFilter(
                Texture.TextureFilter.Nearest,
                Texture.TextureFilter.Nearest
        );
    }

    public void render(SpriteBatch batch, KeyManager keyManager) {

        for (Key key : keyManager.getKeys()) {

            batch.draw(
                    keyTexture,
                    key.getX(),
                    key.getY(),
                    key.getWidth(),
                    key.getHeight()
            );
        }
    }

    public void dispose() {
        keyTexture.dispose();
    }
}
