package com.azset.mazerunner;

import com.azset.mazerunner.collision.CollisionSystem;
import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.map.TileType;
import com.azset.mazerunner.model.EnemyCollision;
import com.azset.mazerunner.model.EnemyManager;
import com.azset.mazerunner.model.Player;

import com.azset.mazerunner.model.KeyManager;
import com.azset.mazerunner.model.KeyCollision;
import com.azset.mazerunner.model.ScoreManager;

import java.util.ArrayList;
import java.util.List;

/** One playthrough. Map data stays intact when a pickup is collected or the level restarts. */
public final class GameLevel {
    private final GameMap map;
    private final Player player;
    private final CollisionSystem collisions;
    private final EnemyManager enemies;
    private final KeyManager keys;
    private final ScoreManager score = new ScoreManager();
    private final List<int[]> lives;
    private boolean complete;

    public GameLevel(GameMap map) {
        this.map = map;
        int[] entry = map.getEntryCoordinates();
        int tile = map.getTileSize();
        float size = 12f;
        float offset = (tile - size) / 2f;
        player = new Player(entry[0] * tile + offset,
                (map.getHeight() - 1 - entry[1]) * tile + offset, size);
        collisions = new CollisionSystem(map);
        enemies = new EnemyManager(map);
        keys = new KeyManager(map);
        lives = new ArrayList<>(map.getLifePickupCoordinates());
    }

    public void update(float dt, int dx, int dy, boolean sprint) {
        if (complete || player.isDead()) {
            return;
        }
        float scale = sprint ? 0.9f : 0.6f;
        if (dx != 0 && dy != 0) {
            scale /= (float) Math.sqrt(2);
        }
        // Small steps keep movement and tile contacts reliable on slow frames.
        int steps = Math.max(1, (int) Math.ceil(dt * 60));
        float step = dt / steps;
        for (int i = 0; i < steps && !complete && !player.isDead(); i++) {
            score.update(step);
            player.update(step);
            collisions.movePlayer(player, dx * scale, dy * scale, step);
            checkTile();
            if (!complete && !player.isDead()) {
                enemies.update(step, player);
                EnemyCollision.checkCollisions(player, enemies);
            }
        }
    }

    private void checkTile() {
        int tile = map.getTileSize();
        int x = (int) ((player.getX() + player.getWidth() / 2) / tile);
        int y = map.getHeight() - 1 - (int) ((player.getY() + player.getHeight() / 2) / tile);

        KeyCollision.checkCollisions(player, keys);
        for (int i = 0; i < lives.size(); i++) {
            int[] life = lives.get(i);
            if (life[0] == x && life[1] == y && player.restoreLife()) {
                lives.remove(i);
                break;
            }
        }
        TileType terrain = map.getTile(x, y);
        if (terrain == TileType.TRAP) {
            player.takeDamage(1);
        }
        complete = terrain == TileType.EXIT && exitOpen();
    }

    public KeyManager keys() { return keys; }
    public int score() { return score.calculateScore(player.getHealth()); }
    public float elapsedSeconds() { return score.getElapsedSeconds(); }

    public List<int[]> lives() { return lives; }
    public boolean exitOpen() { return collisions.exitOpen(player); }
    public boolean isComplete() { return complete; }
    public Player player() { return player; }
    public EnemyManager enemies() { return enemies; }
    public GameMap map() { return map; }
}
