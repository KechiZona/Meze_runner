
package com.azset.mazerunner.model;

public class ScoreManager {

    private static final int STARTING_SCORE = 1000;
    private static final int STARTING_HEALTH = 3;

    private static final int TIME_PENALTY = 2;
    private static final int HEALTH_PENALTY = 100;

    private float elapsedSeconds = 0f;

    public void update(float delta) {
        elapsedSeconds += Math.max(0f, delta);
    }

    public int calculateScore(int currentHealth) {

        int timePenalty =
                (int) elapsedSeconds * TIME_PENALTY;

        int lostLives =
                Math.max(0, STARTING_HEALTH - currentHealth);

        int healthPenalty =
                lostLives * HEALTH_PENALTY;

        return Math.max(
                0,
                STARTING_SCORE - timePenalty - healthPenalty
        );
    }

    public float getElapsedSeconds() {
        return elapsedSeconds;
    }

    public void reset() {
        elapsedSeconds = 0f;
    }
}
