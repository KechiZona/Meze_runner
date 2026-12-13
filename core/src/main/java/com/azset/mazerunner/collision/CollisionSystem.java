package com.azset.mazerunner.collision;

import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.model.Player;

public class CollisionSystem {

    private final GameMap map;

    public CollisionSystem(GameMap map) {
        this.map = map;
    }

    public boolean exitOpen(Player player) {
        return !map.requiresKey() || player.hasKey();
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

                if (map.getTile(x, mapY).blocksMovement(exitOpen(p))) {
                    return true;
                }


            }
        }

        return false;
    }

    public void movePlayer(Player p, float dx, float dy, float dt) {
        if (dx != 0) advance(p, dx, 0, dt, dy == 0);
        if (dy != 0) advance(p, 0, dy, dt, dx == 0);
    }

    // GameLevel bounds each step to at most three pixels, less than one tile.
    private void advance(Player p, float dx, float dy, float dt, boolean assist) {
        float x = p.getX(), y = p.getY();
        p.move(dx, dy, dt);
        if (!isColliding(p)) return;

        boolean horizontal = dx != 0;
        float tx = p.getX(), ty = p.getY();
        float delta = horizontal ? tx - x : ty - y;
        p.setPosition(x, y);
        if (delta == 0) return;
        BoxCollider b = p.getHitbox();
        float tile = map.getTileSize();
        float edge = horizontal ? b.getX() : b.getY();
        if (delta > 0) edge += horizontal ? b.getWidth() : b.getHeight();
        float wall = Math.round(edge / tile) * tile;
        float travel = wall - edge;
        if (travel * delta < 0 || Math.abs(travel) > Math.abs(delta)) return;
        x += horizontal ? travel : 0;
        y += horizontal ? 0 : travel;
        p.setPosition(x, y);
        if (!assist) return;

        // Round a corner only if the nearest passage actually admits this step.
        float half = (horizontal ? b.getHeight() : b.getWidth()) / 2;
        float center = (horizontal ? b.getY() : b.getX()) + half;
        float offset = ((float)Math.floor(center / tile) + .5f) * tile - center;
        float need = Math.abs(offset) + half - tile / 2;
        if (need <= 0 || Math.abs(offset) >= tile / 2) return;
        float shift = Math.copySign(need, offset);
        float sx = horizontal ? 0 : shift, sy = horizontal ? shift : 0;
        p.setPosition(tx + sx, ty + sy);
        boolean open = !isColliding(p);
        p.setPosition(x, y);
        if (!open) return;

        float budget = Math.abs(delta - travel);
        float fraction = Math.min(1, budget / need);
        float forward = Math.copySign(Math.max(0, budget - need), delta);
        p.setPosition(x + sx * fraction + (horizontal ? forward : 0),
                      y + sy * fraction + (horizontal ? 0 : forward));
        if (isColliding(p)) p.setPosition(x, y);
    }
}
