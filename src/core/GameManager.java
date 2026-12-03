package core;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

import core.command.Command;
import exception.InvalidMapException;
import model.map.GameMap;
import model.map.MapLoader;
import model.map.MapValidator;

public final class GameManager {

    private static final GameManager INSTANCE = new GameManager();

    private GameState state = GameState.MENU;
    private GameWorld world;
    private GameLoop gameLoop;
    private ScheduledExecutorService executor;

    private GameManager() {
    }

    public static GameManager getInstance() {
        return INSTANCE;
    }

    public void startGame(String mapPath) throws InvalidMapException {
        MapLoader mapLoader = new MapLoader();
        GameMap loadedMap = mapLoader.load(mapPath);

        // Sesi baru dibuat setelah map lolos validasi.
        MapValidator mapValidator = new MapValidator();
        mapValidator.validate(loadedMap);

        stopGameLoop();
        world = new GameWorld(loadedMap);
        gameLoop = new GameLoop(world);
        BombMapLoop bombMapLoop = new BombMapLoop(world);

        // Input dan fuse punya tick masing-masing, akses world diatur lewat lock.
        ThreadFactory threadFactory = Executors.defaultThreadFactory();
        executor = Executors.newScheduledThreadPool(2, task -> {
            Thread gameThread = threadFactory.newThread(task);
            gameThread.setDaemon(true);
            return gameThread;
        });
        executor.scheduleWithFixedDelay(gameLoop, 0, GameLoop.TICK_MILLIS, TimeUnit.MILLISECONDS);
        executor.scheduleWithFixedDelay(bombMapLoop, 0, GameLoop.TICK_MILLIS, TimeUnit.MILLISECONDS);
        state = GameState.PLAYING;
    }

    public void enqueueCommand(Command command) {
        if (state == GameState.PLAYING) {
            gameLoop.enqueue(command);
        }
    }

    public void backToMenu() {
        stopGameLoop();
        world = null;
        state = GameState.MENU;
    }

    private void stopGameLoop() {
        if (executor != null) {
            // Kedua loop berhenti bareng supaya input dan bom ga kebawa ke sesi baru.
            executor.shutdownNow();
            executor = null;
            gameLoop = null;
        }
    }

    public GameState getState() {
        return state;
    }

    public GameWorld getWorld() {
        return world;
    }
}
