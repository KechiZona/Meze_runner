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
    private float noticeUntil;
    private String notice = "";
    private boolean onTrap;
    private boolean nearLife;

    public String lifeNotice() {
        if (elapsedSeconds() < noticeUntil) return notice;
        if (onTrap && player.isInvulnerable()) return "TRAP BLOCKED";
        return nearLife && player.getHealth() == Player.MAX_HEALTH ? "HP FULL" : "";
    }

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
        // Include the starting position even on a sprint away from the icon.
        collectLife(0, 0);
        checkTrap();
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
            float oldX = player.getX(), oldY = player.getY();
            collisions.movePlayer(player, dx * scale, dy * scale, step);
            collectLife(player.getX()-oldX, player.getY()-oldY);
            checkTrap();
            if (player.isDead()) break;
            checkTile();
            if (!complete && !player.isDead()) {
                enemies.update(step, player);
                int hp = player.getHealth();
                EnemyCollision.checkCollisions(player, enemies);
                if (player.getHealth() < hp) showNotice("-1 HP");
                // Damage and pickup can occur on the same frame.
                if (nearLife && player.getHealth() < Player.MAX_HEALTH) collectLife(0, 0);
            }
        }
    }

    private void showNotice(String text) {
        notice = text;
        noticeUntil = elapsedSeconds() + .5f;
    }

    private void collectLife(float moveX, float moveY) {
        nearLife = false;
        if (player.isDead() || lives.isEmpty()) return;
        int tile = map.getTileSize();
        float x = player.getX() + player.getWidth()/2;
        float y = player.getY() + player.getHeight()/2;
        float reach = tile - .5f;
        for (int i = 0; i < lives.size(); i++) {
            int[] life = lives.get(i);
            float dx = Math.abs(x - (life[0] + .5f) * tile);
            float dy = Math.abs(y - (map.getHeight() - life[1] - .5f) * tile);
            // Reach the halo with the leading edge only when moving down the same lane.
            // A neighbouring lane or a diagonal behind a wall must not pull in a pickup.
            boolean approaching = (moveX * ((life[0] + .5f)*tile - x) > 0
                    && dy <= tile/2f && dx <= tile + player.getWidth()/2)
                    || (moveY * ((map.getHeight()-life[1]-.5f)*tile - y) > 0
                    && dx <= tile/2f && dy <= tile + player.getHeight()/2);
            if (!approaching && (dx > 12 || dy > 12) && dx*dx + dy*dy > reach*reach) continue;
            if (player.restoreLife()) {
                lives.remove(i);
                showNotice("+1 HP");
            } else {
                nearLife = true;
            }
            return;
        }
    }

    private void checkTrap() {
        int tile = map.getTileSize();
        int right = Math.min(map.getWidth()-1, (int)((player.getX()+player.getWidth())/tile));
        int top = Math.min(map.getHeight()-1, (int)((player.getY()+player.getHeight())/tile));
        int left = Math.max(0,(int)Math.floor(Math.nextDown(player.getX())/tile));
        int bottom = Math.max(0,(int)Math.floor(Math.nextDown(player.getY())/tile));
        onTrap = false;
        for (int row = bottom; row <= top; row++) {
            for (int col = left; col <= right; col++) {
                if (map.getTile(col, map.getHeight()-1-row) != TileType.TRAP) continue;
                onTrap = true;
                if (!player.isInvulnerable()) {
                    player.takeDamage(1);
                    showNotice("-1 HP");
                }
                return;
            }
        }
    }

    private void checkTile() {
        int tile = map.getTileSize();
        int x = (int) ((player.getX() + player.getWidth() / 2) / tile);
        int y = map.getHeight() - 1 - (int) ((player.getY() + player.getHeight() / 2) / tile);

        KeyCollision.checkCollisions(player, keys);
        TileType terrain = map.getTile(x, y);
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
