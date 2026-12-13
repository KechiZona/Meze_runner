package com.azset.mazerunner.model;

import com.azset.mazerunner.map.GameMap;

import java.util.Arrays;

public class EnemyAI {

    private final GameMap map;
    // Searches are sequential on the game thread. Reuse the buffers during pursuit.
    private final int[] frontier;
    private final int[] parent;

    private final int[][] directions = {
            {1, 0},
            {-1, 0},
            {0, 1},
            {0, -1}
    };

    public EnemyAI(GameMap map) {
        this.map = map;
        int cells = map.getWidth() * map.getHeight();
        frontier = new int[cells];
        parent = new int[cells];
    }

    public boolean isWalkable(int x, int y) {

        if (x < 0 || x >= map.getWidth()
                || y < 0 || y >= map.getHeight()) {
            return false;
        }

        return !map.getTile(x, y).blocksMovement(false);
    }

    public int[] findNextStep(
            int startX, int startY,
            int targetX, int targetY) {

        if (!isWalkable(startX, startY)
                || !isWalkable(targetX, targetY)) {
            return null;
        }

        int width = map.getWidth();
        int start = startY * width + startX;
        int target = targetY * width + targetX;
        Arrays.fill(parent, -1);
        parent[start] = start;
        frontier[0] = start;
        int end = 1;
        for (int i = 0; i < end; i++) {
            int current = frontier[i];
            if (current == target) {
                while (parent[current] != start) current = parent[current];
                return new int[]{current % width, current / width};
            }
            for (int[] direction : directions) {
                int x = current % width + direction[0];
                int y = current / width + direction[1];
                if (!isWalkable(x, y)) continue;
                int next = y * width + x;
                if (parent[next] != -1) continue;
                parent[next] = current;
                frontier[end++] = next;
            }
        }
        return null;
    }
}
