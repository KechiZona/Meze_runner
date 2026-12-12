package com.azset.mazerunner.map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
import java.util.EnumMap;

/** Cache the original motherboard sprites for both gameplay and menu thumbnails. */
public final class CircuitBoard implements Disposable {
    private static final int CELL = 32;
    public final GameMap map;
    public final String name;
    public final Color accent;
    public final Texture texture;
    public final int exitX, exitY;

    public CircuitBoard(GameMap map, String name, String tint) {
        this.map = map;
        this.name = name;
        accent = Color.valueOf(tint);
        Pixmap board = new Pixmap(map.getWidth() * CELL, map.getHeight() * CELL, Pixmap.Format.RGBA8888);
        EnumMap<TileType, Pixmap> sprites = new EnumMap<>(TileType.class);
        int ex = 0, ey = 0;
        try {
            for (int y = 0; y < map.getHeight(); y++) {
                for (int x = 0; x < map.getWidth(); x++) {
                    TileType tile = map.getTile(x, y);
                    if (tile == TileType.EXIT) {
                        ex = x;
                        ey = y;
                        if (!map.requiresKey()) tile = TileType.PATH;
                    }
                    board.drawPixmap(sprite(sprites, TileType.PATH), x * CELL, y * CELL);
                    if (tile != TileType.PATH) board.drawPixmap(sprite(sprites, tile), x * CELL, y * CELL);
                }
            }
            // A solid 3x3 socket with a CPU at its centre sits just above the port.
            if (ey >= 3 && map.getTile(ex, ey - 2) == TileType.WALL_CPU) {
                board.setFilter(Pixmap.Filter.NearestNeighbour);
                board.drawPixmap(sprite(sprites, TileType.WALL_CPU), 0, 0, CELL, CELL,
                        (ex - 1) * CELL, (ey - 3) * CELL, 3 * CELL, 3 * CELL);
            }
            texture = new Texture(board);
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        } finally {
            sprites.values().forEach(Pixmap::dispose);
            board.dispose();
        }
        exitX = ex;
        exitY = ey;
    }

    private static Pixmap sprite(EnumMap<TileType, Pixmap> sprites, TileType type) {
        return sprites.computeIfAbsent(type, t ->
                new Pixmap(Gdx.files.internal("maze_runner_sprites/assets/" + t.getAssetName())));
    }

    @Override public void dispose() {
        texture.dispose();
    }
}
