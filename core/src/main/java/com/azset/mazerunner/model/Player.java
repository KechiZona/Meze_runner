
package com.azset.mazerunner.model;

import com.azset.mazerunner.collision.BoxCollider;

public class Player extends GameObject {

    private float speed = 200f;
    private final BoxCollider hitbox;

    public static final int MAX_HEALTH = 3;
    private int health = MAX_HEALTH;
    private boolean hasKey;
    private float damageCooldown = 0f;

    private static final float DAMAGE_COOLDOWN = 2f;

    public Player(float x, float y, float size) {
        super(x, y, size, size);

        float hitboxSize = 10f;
        float offset = (size - hitboxSize) / 2f;

        hitbox = new BoxCollider(
                x + offset,
                y + offset,
                hitboxSize,
                hitboxSize
        );
    }

    public BoxCollider getHitbox() {
        return hitbox;
    }

    @Override
    public void update(float delta) {

        if (damageCooldown > 0) {
            damageCooldown = Math.max(
                    0f,
                    damageCooldown - delta
            );
        }
    }

    public void move(float dx, float dy, float dt) {

        if (isDead()) {
            return;
        }

        x += dx * speed * dt;
        y += dy * speed * dt;

        hitbox.setPosition(
                x + (width - hitbox.getWidth()) / 2f,
                y + (height - hitbox.getHeight()) / 2f
        );
    }

    @Override
    public void setPosition(float x, float y) {
        super.setPosition(x, y);

        float offsetX = (width - hitbox.getWidth()) / 2f;
        float offsetY = (height - hitbox.getHeight()) / 2f;

        hitbox.setPosition(
                x + offsetX,
                y + offsetY
        );
    }

    public void takeDamage(int damage) {

        if (damageCooldown > 0 || isDead() || damage <= 0) {
            return;
        }

        health = Math.max(0, health - damage);

        damageCooldown = DAMAGE_COOLDOWN;

        System.out.println("Player health: " + health);

        if (isDead()) {
            System.out.println("GAME OVER");
        }
    }

    public boolean hasKey() {
        return hasKey;
    }

    public void collectKey() {
        hasKey = true;
    }

    public boolean restoreLife() {
        if (isDead() || health == MAX_HEALTH) {
            return false;
        }
        health++;
        return true;
    }

    public int getHealth() {
        return health;
    }

    public boolean isDead() {
        return health <= 0;
    }

    public boolean isInvulnerable() {
        return damageCooldown > 0;
    }
}
