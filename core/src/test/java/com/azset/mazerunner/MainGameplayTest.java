package com.azset.mazerunner;

import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.map.TileType;
import com.azset.mazerunner.model.EnemyAI;
import com.azset.mazerunner.model.Player;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import com.azset.mazerunner.model.KeyManager;
import com.azset.mazerunner.model.KeyCollision;
import com.azset.mazerunner.model.ScoreManager;
import com.azset.mazerunner.collision.CollisionSystem;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class MainGameplayTest {
    private GameMap bundled(int number) throws IOException {
        Properties properties = new Properties();
        try (InputStream stream = getClass().getResourceAsStream("/maps/level" + number + ".properties")) {
            assertNotNull(stream);
            properties.load(stream);
        }
        return new GameMap(properties);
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
    void enemiesNavigateAroundWallsAndCannotWalkOntoExit() {
        EnemyAI ai = new EnemyAI(maze());
        assertFalse(ai.isWalkable(2, 0));
        assertArrayEquals(new int[]{1, 2}, ai.findNextStep(1, 1, 3, 1));
        assertNull(ai.findNextStep(1, 1, 2, 1));
    }
    private GameMap corridor() {
        Properties p = new Properties();
        p.setProperty("width","5");
        p.setProperty("height","3");
        p.setProperty("tileSize","16");
        for (int y=0;y<3;y++) for (int x=0;x<5;x++)
            p.setProperty(x+","+y, y==1 ? "0" : "1");
        p.setProperty("0,1","2");
        p.setProperty("4,1","3");
        p.setProperty("key","1,1");
        return new GameMap(p);
    }

    @Test void noStaleSearchState() {
        EnemyAI ai = new EnemyAI(corridor());
        assertArrayEquals(new int[]{2,1},ai.findNextStep(1,1,3,1));
        assertArrayEquals(new int[]{2,1},ai.findNextStep(3,1,1,1));
        assertArrayEquals(new int[]{1,1},ai.findNextStep(1,1,1,1));
        assertNull(ai.findNextStep(1,1,4,1));
    }

    @Test void originalExitAndKeyUsePlayerHitbox() {
        GameMap map=corridor();
        KeyManager keys=new KeyManager(map);
        CollisionSystem collision=new CollisionSystem(map);
        Player player=new Player(66,18,12);
        assertTrue(collision.isColliding(player));
        player.setPosition(2,18);
        KeyCollision.checkCollisions(player,keys);
        assertFalse(player.hasKey());
        player.setPosition(18,18);
        KeyCollision.checkCollisions(player,keys);
        assertTrue(player.hasKey());
        assertTrue(keys.getKeys().isEmpty());
        player.setPosition(66,18);
        assertFalse(collision.isColliding(player));
        assertFalse(new Player(2,18,12).hasKey());
    }

    @Test void defaultMapLoadsAndHasAKey() throws IOException {
        GameMap map=bundled(3);
        assertArrayEquals(new int[]{15,7},map.getKeyCoordinates().get(0));
        assertFalse(map.getEnemyCoordinates().isEmpty());
        assertEquals(TileType.ENTRY,map.getTile(map.getEntryCoordinates()[0],map.getEntryCoordinates()[1]));
    }

    @Test void originalTimerHealthAndReset() {
        ScoreManager scores=new ScoreManager();
        Player player=new Player(2,18,12);
        scores.update(2.75f);
        player.takeDamage(1);
        player.takeDamage(1);
        assertEquals(896,scores.calculateScore(player.getHealth()));
        scores.reset();
        assertEquals(0f,scores.getElapsedSeconds());
        assertEquals(1000,scores.calculateScore(3));
    }
}
