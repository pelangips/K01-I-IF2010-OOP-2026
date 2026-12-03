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
    private String currentMapPath;
    private GameLoop gameLoop;
    private ScheduledExecutorService executor;

    private GameManager() {
    }

    public static GameManager getInstance() {
        return INSTANCE;
    }

    public synchronized void startGame(String mapPath) throws InvalidMapException {
        MapLoader mapLoader = new MapLoader();
        GameMap loadedMap = mapLoader.load(mapPath);

        // Sesi baru dibuat setelah map lolos validasi.
        MapValidator mapValidator = new MapValidator();
        mapValidator.validate(loadedMap);

        stopGameLoops();
        world = new GameWorld(loadedMap);
        currentMapPath = mapPath;
        startGameLoops();
    }

    public synchronized void pause() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
            stopGameLoops();
        }
    }

    public synchronized void resume() {
        if (state == GameState.PAUSED) {
            // Loop dibikin ulang biar delta tick-nya ga ngitung waktu selama pause.
            startGameLoops();
        }
    }

    public synchronized void restart() throws InvalidMapException {
        if (world != null) {
            startGame(currentMapPath);
        }
    }

    private void startGameLoops() {
        GameLoop playerLoop = new GameLoop(world);
        BombMapLoop bombMapLoop = new BombMapLoop(world);

        // Input dan fuse punya tick masing-masing, akses world diatur lewat lock.
        ThreadFactory threadFactory = Executors.defaultThreadFactory();
        ScheduledExecutorService runningExecutor = Executors.newScheduledThreadPool(2, task -> {
            Thread gameThread = threadFactory.newThread(task);
            gameThread.setDaemon(true);
            return gameThread;
        });
        executor = runningExecutor;
        gameLoop = playerLoop;
        state = GameState.PLAYING;

        runningExecutor.scheduleWithFixedDelay(
            () -> runTick(runningExecutor, playerLoop), 0, GameLoop.TICK_MILLIS, TimeUnit.MILLISECONDS
        );
        runningExecutor.scheduleWithFixedDelay(
            () -> runTick(runningExecutor, bombMapLoop), 0, GameLoop.TICK_MILLIS, TimeUnit.MILLISECONDS
        );
    }

    private synchronized void runTick(ScheduledExecutorService runningExecutor, Runnable loop) {
        // Pause dan tick gantian masuk, dan task lama ga boleh jalan setelah resume.
        if (state != GameState.PLAYING || executor != runningExecutor) {
            return;
        }

        loop.run();
        if (world.hasEnded()) {
            state = GameState.LOSE;
            stopGameLoops();
        }
    }

    public synchronized void enqueueCommand(Command command) {
        if (state == GameState.PLAYING) {
            gameLoop.enqueue(command);
        }
    }

    public synchronized void backToMenu() {
        stopGameLoops();
        world = null;
        currentMapPath = null;
        state = GameState.MENU;
    }

    private void stopGameLoops() {
        if (executor != null) {
            // Kedua loop berhenti bareng supaya input dan bom ga kebawa ke sesi baru.
            executor.shutdownNow();
            executor = null;
            gameLoop = null;
        }
    }

    public synchronized GameState getState() {
        return state;
    }

    public synchronized GameWorld getWorld() {
        return world;
    }
}
