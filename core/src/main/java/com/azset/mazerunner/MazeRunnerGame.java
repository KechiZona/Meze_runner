package com.azset.mazerunner;

import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.map.MapLoader;
import com.azset.mazerunner.map.MapRenderer;
import com.azset.mazerunner.model.EnemyRenderer;
import com.azset.mazerunner.model.Player;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class MazeRunnerGame extends Game {
    static final int LEVEL_COUNT = 3;
    private final OrthographicCamera cam = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(240f, 135f, cam);
    private SpriteBatch batch;
    private Texture playerTexture;
    private EnemyRenderer enemyRenderer;
    private MapRenderer mapRenderer;
    private GameOverlay overlay;
    private GameLevel level;
    private int number = 1;

    @Override
    public void create() {
        batch = new SpriteBatch();
        playerTexture = new Texture(Gdx.files.internal("maze_runner_sprites/assets/player1.png"));
        mapRenderer = new MapRenderer(batch);
        enemyRenderer = new EnemyRenderer();
        overlay = new GameOverlay(batch);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean scrolled(float amountX, float amountY) {
                cam.zoom = MathUtils.clamp(cam.zoom + amountY * 0.1f, 0.75f, 1.25f);
                return true;
            }
        });
    }

    public boolean isWin() {
        return level != null && level.isComplete();
    }

    private void start(int selected) {
        number = selected;
        level = new GameLevel(new MapLoader().load("maps/level" + number + ".properties"));
        cam.zoom = 1f;
    }

    private int held(int key, int alternate) {
        return Gdx.input.isKeyPressed(key) || Gdx.input.isKeyPressed(alternate) ? 1 : 0;
    }

    private void handleInput() {
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            if (level == null) {
                Gdx.app.exit();
            } else {
                level = null;
            }
        } else if (level == null) {
            if (Gdx.input.isKeyJustPressed(Keys.ENTER)) {
                start(1);
            }
            for (int i = 1; i <= LEVEL_COUNT; i++) {
                if (Gdx.input.isKeyJustPressed(Keys.NUM_0 + i)) {
                    start(i);
                    break;
                }
            }
        } else if (Gdx.input.isKeyJustPressed(Keys.R)) {
            start(number);
        } else if (level.isComplete()) {
            if (Gdx.input.isKeyJustPressed(Keys.ENTER)) {
                if (number < LEVEL_COUNT) {
                    start(number + 1);
                } else {
                    level = null;
                }
            }
        } else {
            int dx = held(Keys.D, Keys.RIGHT) - held(Keys.A, Keys.LEFT);
            int dy = held(Keys.W, Keys.UP) - held(Keys.S, Keys.DOWN);
            boolean sprint = held(Keys.SHIFT_LEFT, Keys.SHIFT_RIGHT) != 0;
            level.update(Math.min(0.1f, Gdx.graphics.getDeltaTime()), dx, dy, sprint);
        }
    }

    @Override
    public void render() {
        handleInput();
        ScreenUtils.clear(0.035f, 0.055f, 0.105f, 1);
        viewport.apply();
        if (level != null) {
            drawWorld();
        }
        overlay.draw(level, number);
    }

    private void drawWorld() {
        GameMap map = level.map();
        Player player = level.player();
        float mapWidth = map.getWidth() * map.getTileSize();
        float mapHeight = map.getHeight() * map.getTileSize();
        float halfWidth = Math.min(mapWidth, cam.viewportWidth * cam.zoom) / 2;
        float halfHeight = Math.min(mapHeight, cam.viewportHeight * cam.zoom) / 2;
        cam.position.set(
                MathUtils.clamp(player.getX() + player.getWidth() / 2, halfWidth, mapWidth - halfWidth),
                MathUtils.clamp(player.getY() + player.getHeight() / 2, halfHeight, mapHeight - halfHeight),
                0);
        cam.update();
        batch.setProjectionMatrix(cam.combined);
        mapRenderer.render(level);

        batch.begin();
        enemyRenderer.render(batch, level.enemies());
        batch.draw(playerTexture, player.getX(), player.getY(), player.getWidth(), player.getHeight());
        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        Gdx.input.setInputProcessor(null);
        mapRenderer.dispose();
        playerTexture.dispose();
        enemyRenderer.dispose();
        overlay.dispose();
        batch.dispose();
    }
}
