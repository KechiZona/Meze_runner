package com.azset.mazerunner.collision;

import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.map.TileType;
import com.azset.mazerunner.model.Player;

import java.util.ArrayList;
import java.util.List;

public class CollisionSystem {

    private final GameMap map;
    private final List<BoxCollider> traps = new ArrayList<>();

    public CollisionSystem(GameMap map) {
        this.map = map;
        int size = map.getTileSize();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.getTile(x, y) == TileType.TRAP) {
                    int bottom = (map.getHeight() - 1 - y) * size;
                    traps.add(new BoxCollider(x * size, bottom, size, size));
                }
            }
        }
    }

    public void checkTraps(Player player, float radius) {
        for (BoxCollider trap : traps) {
            if (player.getHitbox().overlaps(trap)) {
                player.takeDamage(1);
                return;
            }
        }

        if (radius <= 0) return;
        float centerX = player.getX() + player.getWidth() / 2;
        float centerY = player.getY() + player.getHeight() / 2;
        for (int[] radar : map.getRadars()) {
            float x = (radar[0] + 0.5f) * map.getTileSize();
            float y = (map.getHeight() - radar[1] - 0.5f) * map.getTileSize();
            double distance = Math.hypot(centerX - x, centerY - y);
            if (Math.abs(distance - radius) <= player.getHitbox().getWidth() / 2) {
                player.takeDamage(1);
                return;
            }
        }
    }

    public boolean isColliding(Player p) {

        BoxCollider hitbox = p.getHitbox();

        int tileSize = map.getTileSize();

        float left = hitbox.getX();
        float right = hitbox.getX() + hitbox.getWidth();

        float bottom = hitbox.getY();
        float top = hitbox.getY() + hitbox.getHeight();

        int minTileX = (int) Math.floor(left / tileSize);
        int maxTileX = (int) Math.floor((right - 0.0001f) / tileSize);

        int minTileY = (int) Math.floor(bottom / tileSize);
        int maxTileY = (int) Math.floor((top - 0.0001f) / tileSize);

        for (int y = minTileY; y <= maxTileY; y++) {

            for (int x = minTileX; x <= maxTileX; x++) {

                if (x < 0 || x >= map.getWidth() ||
                        y < 0 || y >= map.getHeight()) {

                    return true;
                }
                int mapY = map.getHeight() - 1 - y;

                if (map.getTile(x, mapY).blocksMovement(p.hasKey())) {
                    return true;
                }


            }
        }

        return false;
    }

    public void movePlayer(Player p, float dx, float dy, float dt) {

        float oldX = p.getX();
        float oldY = p.getY();

        p.move(dx, 0, dt);
        if (isColliding(p)) {
            p.setPosition(oldX, p.getY());
        }
        p.move(0, dy, dt);
        if (isColliding(p)) {
            p.setPosition(p.getX(), oldY);
        }


    }

}