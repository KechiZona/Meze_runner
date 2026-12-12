package com.azset.mazerunner;

import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.map.TileType;
import com.azset.mazerunner.model.EnemyAI;
import com.azset.mazerunner.model.Player;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class GameLevelTest {
    private GameMap bundled(int number) throws IOException {
        Properties properties = new Properties();
        try (InputStream stream = getClass().getResourceAsStream("/maps/level" + number + ".properties")) {
            assertNotNull(stream);
            properties.load(stream);
        }
        return new GameMap(properties);
    }

    @Test
    void shippedLevelsLoadWithTheirExpectedObjects() throws IOException {
        GameLevel first = new GameLevel(bundled(1));
        assertTrue(first.exitOpen());
        assertEquals(2, first.enemies().getEnemies().size());
        for (int[] spawn : first.map().getEnemyCoordinates()) {
            assertEquals(TileType.PATH, first.map().getTile(spawn[0], spawn[1]));
        }
        assertTrue(new GameLevel(bundled(2)).exitOpen());
        GameLevel last = new GameLevel(bundled(3));
        assertFalse(last.exitOpen());
        assertArrayEquals(new int[]{15, 7}, last.map().getKeyCoordinates().get(0));
    }

    @Test
    void shippedLevelsHaveSafeRoutesToItemsAndExit() throws IOException {
        for (int number = 1; number <= 3; number++) {
            GameMap map = bundled(number);
            boolean[][] seen = new boolean[map.getWidth()][map.getHeight()];
            ArrayDeque<int[]> queue = new ArrayDeque<>();
            queue.add(map.getEntryCoordinates());
            boolean reachedExit = false;
            while (!queue.isEmpty()) {
                int[] cell = queue.remove();
                int x = cell[0], y = cell[1];
                if (x < 0 || y < 0 || x >= map.getWidth() || y >= map.getHeight() || seen[x][y]) continue;
                TileType tile = map.getTile(x, y);
                if (tile.isWall() || tile == TileType.TRAP) continue;
                seen[x][y] = true;
                // The exit ends the run, so it cannot be a shortcut to the key.
                if (tile == TileType.EXIT) {
                    reachedExit = true;
                    continue;
                }
                queue.add(new int[]{x + 1, y});
                queue.add(new int[]{x - 1, y});
                queue.add(new int[]{x, y + 1});
                queue.add(new int[]{x, y - 1});
            }
            assertTrue(reachedExit, "Exit on level " + number);
            for (int[] key : map.getKeyCoordinates()) assertTrue(seen[key[0]][key[1]]);
            for (int[] life : map.getLifePickupCoordinates()) assertTrue(seen[life[0]][life[1]]);
        }
    }

    private GameMap maze(String... objects) {
        Properties data = new Properties();
        data.setProperty("width", "5");
        data.setProperty("height", "3");
        data.setProperty("tileSize", "16");
        // Top row: entry, floor, exit, wall, wall. Bottom row includes a trap.
        int[][] rows = {{2, 0, 3, 1, 1}, {0, 0, 1, 0, 0}, {4, 0, 0, 0, 0}};
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length; x++) {
                data.setProperty(x + "," + y, Integer.toString(rows[y][x]));
            }
        }
        for (String object : objects) {
            String[] pair = object.split("=");
            data.setProperty(pair[0], pair[1]);
        }
        return new GameMap(data);
    }

    @Test
    void lockedExitStopsMovementUntilKeyIsCollectedAndRestartResetsIt() {
        GameMap map = maze("key=1,1");
        GameLevel level = new GameLevel(map);
        level.update(0.4f, 1, 0, false);
        assertFalse(level.isComplete());
        assertTrue(level.player().getHitbox().getX() + level.player().getHitbox().getWidth() <= 32);
        level.update(0.13f, 0, -1, false);
        assertTrue(level.player().hasKey());
        assertTrue(level.keys().getKeys().isEmpty());
        level.update(0.13f, 0, 1, false);
        level.update(0.15f, 1, 0, false);
        assertTrue(level.isComplete());
        assertFalse(new GameLevel(map).exitOpen());
    }

    @Test
    void mapWithoutKeyCanBeCompletedAndStopsUpdating() {
        GameLevel level = new GameLevel(maze());
        level.update(0.3f, 1, 0, false);
        assertTrue(level.isComplete());
        float elapsed = level.elapsedSeconds();
        float x = level.player().getX();
        level.update(0.2f, -1, 0, false);
        assertEquals(x, level.player().getX());
        assertEquals(elapsed, level.elapsedSeconds());
    }

    @Test
    void trapsRespectDamageCooldownAndStopAtGameOver() {
        GameLevel level = new GameLevel(maze());
        level.update(0.27f, 0, -1, false);
        assertEquals(2, level.player().getHealth());
        level.update(1f, 0, 0, false);
        assertEquals(2, level.player().getHealth());
        level.update(1.1f, 0, 0, false);
        assertEquals(1, level.player().getHealth());
        level.update(2.1f, 0, 0, false);
        assertTrue(level.player().isDead());
        float y = level.player().getY();
        level.update(0.1f, 0, 1, false);
        assertEquals(y, level.player().getY());
    }

    @Test
    void lifePickupIsConsumedOnlyOnceAndOnlyWhenInjured() {
        GameLevel level = new GameLevel(maze("lifePickup=1,0"));
        level.update(0.13f, 1, 0, false);
        assertEquals(1, level.lives().size());
        level.player().takeDamage(1);
        level.update(0.01f, 0, 0, false);
        assertEquals(Player.MAX_HEALTH, level.player().getHealth());
        assertTrue(level.lives().isEmpty());
        assertEquals(1, new GameLevel(level.map()).lives().size());
    }

    @Test
    void scoreIncludesTimeAndDamageAndResetsWithLevel() {
        GameLevel level = new GameLevel(maze());
        level.update(1.2f, 0, 0, false);
        assertEquals(998, level.score());
        level.player().takeDamage(1);
        assertEquals(898, level.score());
        GameLevel restart = new GameLevel(level.map());
        assertEquals(1000, restart.score());
        assertEquals(0f, restart.elapsedSeconds());
    }

    @Test
    void diagonalAndStraightTravelAreEqualAndSprintIsFaster() {
        GameLevel level = new GameLevel(maze());
        Player p = level.player();
        float x = p.getX(), y = p.getY();
        level.update(0.05f, 1, 0, false);
        float straight = p.getX() - x;
        p.setPosition(x, y);
        level.update(0.05f, 1, -1, false);
        assertEquals(straight, Math.hypot(p.getX() - x, p.getY() - y), 0.001);
        p.setPosition(x, y);
        level.update(0.05f, 1, 0, true);
        assertTrue(p.getX() - x > straight);
    }

    @Test
    void sprintCannotCrossWallsEvenOnSlowFrames() {
        GameLevel level = new GameLevel(maze());
        level.update(0.13f, 0, -1, false);
        level.update(0.35f, 1, 0, true);
        assertTrue(level.player().getX() > 16);
        assertTrue(level.player().getX() < 32);
    }

    @Test
    void enemiesNavigateAroundWallsAndCannotWalkOntoExit() {
        EnemyAI ai = new EnemyAI(maze());
        assertFalse(ai.isWalkable(2, 0));
        assertArrayEquals(new int[]{1, 2}, ai.findNextStep(1, 1, 3, 1));
        assertNull(ai.findNextStep(1, 1, 2, 1));
    }
}
