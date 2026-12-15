
package com.azset.mazerunner.map;
import java.util.EnumMap;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

public class MapRenderer implements Disposable {

    private final ShapeRenderer wave = new ShapeRenderer();
    private final Texture openExit = new Texture("maze_runner_sprites/assets/tile_exit_open.png");
    private final GameMap map;
    private final SpriteBatch batch;

    private final Map<TileType, Texture> textures =
            new EnumMap<>(TileType.class);



    public MapRenderer(GameMap map, SpriteBatch batch) {

        this.map = map;
        this.batch = batch;

        for (TileType tile : TileType.values()) {

            Texture texture = new Texture(
                    Gdx.files.internal(
                            "maze_runner_sprites/assets/" + tile.getAssetName()
                    )
            );

            textures.put(tile, texture);
        }
    }

    public void render(boolean hasKey, float radius) {

        batch.begin();

        for (int y = 0; y < map.getHeight(); y++) {

            for (int x = 0; x < map.getWidth(); x++) {

                TileType tile = map.getTile(x, y);

                float drawX = x * map.getTileSize();

                float drawY = (map.getHeight() - 1 - y)
                        * map.getTileSize();

                Texture texture = textures.get(tile);
                if (tile == TileType.EXIT && hasKey) {
                    texture = openExit;
                }

                if (tile == TileType.RADAR || tile == TileType.TRAP) {
                    batch.draw(textures.get(TileType.PATH), drawX, drawY, map.getTileSize(), map.getTileSize());
                }
                batch.draw(
                        texture,
                        drawX,
                        drawY,
                        map.getTileSize(),
                        map.getTileSize()
                );
            }
        }

        batch.end();

        if (radius <= 0 || map.getRadars().isEmpty()) return;
        wave.setProjectionMatrix(batch.getProjectionMatrix());
        wave.begin(ShapeRenderer.ShapeType.Line);
        wave.setColor(1f, 0.25f, 0.1f, 1f);
        for (int[] radar : map.getRadars()) {
            float x = (radar[0] + 0.5f) * map.getTileSize();
            float y = (map.getHeight() - radar[1] - 0.5f) * map.getTileSize();
            wave.circle(x, y, radius, 48);
            wave.circle(x, y, radius + 0.4f, 48);
        }
        wave.end();
    }

    @Override
    public void dispose() {
        wave.dispose();
        openExit.dispose();

        for (Texture texture : textures.values()) {
            texture.dispose();
        }
    }
}
