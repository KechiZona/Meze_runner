
package com.azset.mazerunner.model;

import com.azset.mazerunner.map.GameMap;

import java.util.ArrayList;
import java.util.List;

public class KeyManager {

    private final List<Key> keys = new ArrayList<>();

    private final GameMap map;

    public KeyManager(GameMap map) {
        this.map = map;

        spawnKeys();
    }

    private void spawnKeys() {

        int tileSize = map.getTileSize();

        float keySize = tileSize * 0.6f;
        float offset = (tileSize - keySize) / 2f;

        for (int[] coordinates : map.getKeyCoordinates()) {

            int x = coordinates[0];
            int y = coordinates[1];

            float worldX = x * tileSize + offset;

            float worldY =
                    (map.getHeight() - 1 - y)
                            * tileSize + offset;

            Key key = new Key(
                    worldX,
                    worldY,
                    keySize
            );

            keys.add(key);
        }
    }

    public List<Key> getKeys() {
        return keys;
    }
}
