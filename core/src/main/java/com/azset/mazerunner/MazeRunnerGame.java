package com.azset.mazerunner;

import com.azset.mazerunner.controls.KeyBindings;
import com.azset.mazerunner.controls.KeyBindingsLoader;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import java.io.IOException;
import java.io.Reader;
import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.map.MapLoader;
import com.azset.mazerunner.map.MapRenderer;
import com.azset.mazerunner.map.TileType;
import com.azset.mazerunner.model.Player;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.azset.mazerunner.ui.GameMenu;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.InputAdapter;
import com.azset.mazerunner.collision.CollisionSystem;
import com.azset.mazerunner.model.EnemyManager;
import com.azset.mazerunner.model.EnemyRenderer;
import com.azset.mazerunner.model.EnemyCollision;

import com.azset.mazerunner.model.KeyManager;
import com.azset.mazerunner.model.KeyRenderer;

import com.azset.mazerunner.model.KeyCollision;
import com.azset.mazerunner.model.ScoreManager;

import com.azset.mazerunner.ui.GameHud;


public class MazeRunnerGame extends Game {
    private GameMenu menu;
    private GameAudio audio;
    private int level;
    private float radarRadius;
    private FitViewport hudViewport;
    private OrthographicCamera cam;
    private Player player;
    private KeyBindings keyBindings;
    private SpriteBatch batch;
    private Texture playerTexture;
    private FitViewport viewport;
    private CollisionSystem collisionSystem;
    private EnemyManager enemyManager;
    private EnemyRenderer enemyRenderer;
    private boolean win = false;
    private ScoreManager scoreManager;
    private GameHud gameHud;
    private OrthographicCamera hudCamera;

    private static final int PLAYER_MAX_HEALTH = 3;



    private MapRenderer mapRenderer;

    private GameMap map;

    private static final float VIEW_WIDTH = 240f;
    private static final float VIEW_HEIGHT = 135f;

    private static final float MIN_ZOOM = 0.75f;
    private static final float MAX_ZOOM = 1.25f;

    private KeyManager keyManager;
    private KeyRenderer keyRenderer;

    public boolean isWin() {
        return win;
    }

    private void checkWinCondition() {

        if (!player.hasKey()) {
            return;
        }

        float centerX = player.getX() + player.getWidth() / 2f;
        float centerY = player.getY() + player.getHeight() / 2f;

        int tileSize = map.getTileSize();

        int tileX = (int) Math.floor(centerX / tileSize);

        int worldTileY = (int) Math.floor(centerY / tileSize);

        int mapY = map.getHeight() - 1 - worldTileY;

        if (tileX < 0 || tileX >= map.getWidth()
                || mapY < 0 || mapY >= map.getHeight()) {
            return;
        }

        if (map.getTile(tileX, mapY) == TileType.EXIT) {

            win = true;

            int finalScore =
                    scoreManager.calculateScore(player.getHealth());

            System.out.println("YOU WIN!");
            System.out.println("FINAL SCORE: " + finalScore);
        }
    }

    public void loadMap(int number) {
        GameMap next = new MapLoader().load("maps/level" + number + ".properties");
        if (mapRenderer != null) {
            mapRenderer.dispose();
        }
        level = number;
        map = next;
        mapRenderer = new MapRenderer(map, batch);
        collisionSystem = new CollisionSystem(map);
        gameHud.setMap(map);
        cam.zoom = 1f;
        restartGame();
    }

    public void restartGame() {

        int[] entry = map.getEntryCoordinates();

        float tileSize = map.getTileSize();
        float playerSize = 12f;

        float startX = entry[0] * tileSize;
        float startY = (map.getHeight() - 1 - entry[1]) * tileSize;
        win = false;
        scoreManager.reset();
        radarRadius = 0;

        startX += (tileSize - playerSize) / 2f;
        startY += (tileSize - playerSize) / 2f;

        player = new Player(startX, startY, playerSize);

        enemyManager = new EnemyManager(map);
        keyManager = new KeyManager(map);

        System.out.println("GAME RESTARTED!");
    }

    @Override
    public void create() {
        FileHandle controls = Gdx.files.local("user-controls.properties");
        if (!controls.exists()) {
            controls = Gdx.files.internal("controls.properties");
        }
        try (Reader reader = controls.reader("UTF-8")) {
            keyBindings = new KeyBindingsLoader().load(reader);
        } catch (IOException | GdxRuntimeException | IllegalArgumentException e) {
            Gdx.app.error("Controls", "Using default keys", e);
            keyBindings = new KeyBindings();
        }

        batch = new SpriteBatch();

        playerTexture = new Texture(
                Gdx.files.internal(
                        // Player gorunusu.
                        "maze_runner_sprites/assets/player1.png"
                )
        );

        playerTexture.setFilter(
                Texture.TextureFilter.Nearest,
                Texture.TextureFilter.Nearest
        );

        cam = new OrthographicCamera();
        viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, cam);
        hudCamera = new OrthographicCamera();
        hudViewport = new FitViewport(960, 540, hudCamera);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        enemyRenderer = new EnemyRenderer();
        keyRenderer = new KeyRenderer();
        scoreManager = new ScoreManager();
        gameHud = new GameHud();
        audio = new GameAudio();
        menu = new GameMenu(this, keyBindings, audio, gameHud);
        loadMap(3);

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyTyped(char character) {
                return menu.typeName(character);
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {

                if (!menu.playing()) return false;
                cam.zoom += amountY * 0.1f;

                cam.zoom = MathUtils.clamp(
                        cam.zoom,
                        MIN_ZOOM,
                        MAX_ZOOM
                );

                return true;
            }
        });

    }

    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        if (!menu.playing()) {
            menu.update(hudViewport);
        } else if (Gdx.input.isKeyJustPressed(keyBindings.getPause())) {
            menu.pause();
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            restartGame();
        } else {
            int health = player.getHealth();
            boolean hadKey = player.hasKey();
            float speed = Gdx.input.isKeyPressed(keyBindings.getSprint()) ? 0.9f : 0.6f;
            scoreManager.update(dt);
            player.update(dt);

            if (Gdx.input.isKeyPressed(keyBindings.getUp())) {
                collisionSystem.movePlayer(player, 0, speed, dt);
            }

            if (Gdx.input.isKeyPressed(keyBindings.getDown())) {
                collisionSystem.movePlayer(player, 0, -speed, dt);
            }

            if (Gdx.input.isKeyPressed(keyBindings.getLeft())) {
                collisionSystem.movePlayer(player, -speed, 0, dt);
            }

            if (Gdx.input.isKeyPressed(keyBindings.getRight())) {
                collisionSystem.movePlayer(player, speed, 0, dt);
            }


            // One wave every four seconds, expanding for two seconds.
            float waveTime = scoreManager.getElapsedSeconds() % 4f;
            radarRadius = waveTime < 2f ? waveTime * map.getTileSize() * 1.5f : 0;
            collisionSystem.checkTraps(player, radarRadius);
            enemyManager.update(dt, player);

            EnemyCollision.checkCollisions(
                    player,
                    enemyManager
            );

            KeyCollision.checkCollisions(
                    player,
                    keyManager
            );

            if (!player.isDead()) {
                checkWinCondition();
            }
            audio.playEffect(win, player.isDead(), player.getHealth() < health,
                    !hadKey && player.hasKey());
            if (win || player.isDead()) {
                menu.finish(win, scoreManager.calculateScore(player.getHealth()), level);
            }

        }


        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1);

        viewport.apply();

        cam.position.set(
                player.getX() + player.getWidth() / 2f,
                player.getY() + player.getHeight() / 2f,
                0
        );

        float mapWidth = map.getWidth() * map.getTileSize();
        float mapHeight = map.getHeight() * map.getTileSize();

        float halfViewWidth = cam.viewportWidth * cam.zoom / 2f;
        float halfViewHeight = cam.viewportHeight * cam.zoom / 2f;

        if (mapWidth <= halfViewWidth * 2) {
            cam.position.x = mapWidth / 2f;
        } else {
            cam.position.x = MathUtils.clamp(
                    cam.position.x,
                    halfViewWidth,
                    mapWidth - halfViewWidth
            );
        }

        if (mapHeight <= halfViewHeight * 2) {
            cam.position.y = mapHeight / 2f;
        } else {
            cam.position.y = MathUtils.clamp(
                    cam.position.y,
                    halfViewHeight,
                    mapHeight - halfViewHeight
            );
        }

        cam.update();

        batch.setProjectionMatrix(cam.combined);
        mapRenderer.render(player.hasKey(), radarRadius);

        batch.begin();
        enemyRenderer.render(batch, enemyManager);
        keyRenderer.render(batch, keyManager);


        batch.draw(
                playerTexture,
                player.getX(),
                player.getY(),
                player.getWidth(),
                player.getHeight()
        );

        batch.end();

        hudViewport.apply();
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        if (menu.playing()) {
            gameHud.render(batch, player, PLAYER_MAX_HEALTH, scoreManager, level);
        } else {
            menu.render(batch);
        }
        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        hudViewport.update(width, height, true);
    }
    @Override
    public void dispose() {
        mapRenderer.dispose();
        batch.dispose();
        playerTexture.dispose();
        enemyRenderer.dispose();
        keyRenderer.dispose();
        audio.dispose();
        gameHud.dispose();
    }
}
