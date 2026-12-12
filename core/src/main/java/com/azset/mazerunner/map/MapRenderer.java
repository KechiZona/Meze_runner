
package com.azset.mazerunner.map;
import java.util.EnumMap;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.azset.mazerunner.GameLevel;
import com.azset.mazerunner.model.KeyRenderer;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

public class MapRenderer implements Disposable {

    private static final String ROOT = "maze_runner_sprites/assets/";
    private final Texture openExit = new Texture(Gdx.files.internal(ROOT + "tile_exit_open.png"));
    private final KeyRenderer keyRenderer = new KeyRenderer();
    private final Texture life = new Texture(Gdx.files.internal(ROOT + "life_pickup.png"));
    private final SpriteBatch batch;

    private final Map<TileType, Texture> textures =
            new EnumMap<>(TileType.class);



    public MapRenderer(SpriteBatch batch) {

        this.batch = batch;

        for (TileType tile : TileType.values()) {

            Texture texture = new Texture(
                    Gdx.files.internal(
                            ROOT + tile.getAssetName()
                    )
            );

            textures.put(tile, texture);
        }
    }

    public void render(GameLevel level) {
        GameMap map = level.map();

        batch.begin();

        for (int y = 0; y < map.getHeight(); y++) {

            for (int x = 0; x < map.getWidth(); x++) {

                TileType tile = map.getTile(x, y);

                float drawX = x * map.getTileSize();

                float drawY = (map.getHeight() - 1 - y)
                        * map.getTileSize();

                Texture texture = tile == TileType.EXIT && level.exitOpen()
                        ? openExit : textures.get(tile);

                batch.draw(
                        texture,
                        drawX,
                        drawY,
                        map.getTileSize(),
                        map.getTileSize()
                );
            }
        }

        keyRenderer.render(batch, level.keys());
        drawItems(map, level.lives(), life);
        batch.end();
    }

    private void drawItems(GameMap map, Iterable<int[]> items, Texture texture) {
        int size = map.getTileSize();
        for (int[] item : items) {
            batch.draw(texture, item[0] * size, (map.getHeight() - 1 - item[1]) * size, size, size);
        }
    }

    @Override
    public void dispose() {

        openExit.dispose();
        keyRenderer.dispose();
        life.dispose();
        for (Texture texture : textures.values()) {
            texture.dispose();
        }
    }
}
