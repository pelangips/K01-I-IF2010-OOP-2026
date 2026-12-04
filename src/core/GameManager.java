package core;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import core.command.Command;
import exception.InvalidMapException;
import model.map.GameMap;
import model.map.MapLoader;
import model.map.MapValidator;
import util.Direction;

public final class GameManager {

    private static final GameManager INSTANCE = new GameManager();

    // Tick berbagi read lock. Perubahan sesi menunggu semua tick aktif selesai.
    private final ReentrantReadWriteLock lifecycle = new ReentrantReadWriteLock(true);
    private volatile GameState state = GameState.MENU;
    private volatile GameWorld world;
    private String currentMapPath;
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

        lifecycle.writeLock().lock();
        try {
            stopGameLoops();
            world = new GameWorld(loadedMap);
            currentMapPath = mapPath;
            startGameLoops();
        } finally {
            lifecycle.writeLock().unlock();
        }
    }

    public void pause() {
        lifecycle.writeLock().lock();
        try {
            if (state == GameState.PLAYING) {
                GameState result = world.checkResult();
                stopGameLoops();
                state = result == GameState.PLAYING ? GameState.PAUSED : result;
            }
        } finally {
            lifecycle.writeLock().unlock();
        }
    }

    public void resume() {
        lifecycle.writeLock().lock();
        try {
            if (state == GameState.PAUSED) {
                // Loop dibikin ulang biar delta tick-nya ga ngitung waktu selama pause.
                startGameLoops();
            }
        } finally {
            lifecycle.writeLock().unlock();
        }
    }

    public void restart() throws InvalidMapException {
        lifecycle.writeLock().lock();
        try {
            if (world != null) {
                startGame(currentMapPath);
            }
        } finally {
            lifecycle.writeLock().unlock();
        }
    }

    private void startGameLoops() {
        GameLoop playerLoop = new GameLoop(world);
        BombMapLoop bombMapLoop = new BombMapLoop(world);
        EnemyLoop enemyLoop = new EnemyLoop(world);

        // Input, bom, dan musuh punya tick masing-masing, tapi tetap berbagi satu world.
        ThreadFactory threadFactory = Executors.defaultThreadFactory();
        ScheduledExecutorService runningExecutor = Executors.newScheduledThreadPool(3, task -> {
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
        runningExecutor.scheduleWithFixedDelay(
            () -> runTick(runningExecutor, enemyLoop), 0, GameLoop.TICK_MILLIS, TimeUnit.MILLISECONDS
        );
    }

    private void runTick(ScheduledExecutorService runningExecutor, Runnable loop) {
        GameState result;
        lifecycle.readLock().lock();
        try {
            if (executor != runningExecutor) {
                return;
            }

            loop.run();
            result = world.checkResult();
        } finally {
            lifecycle.readLock().unlock();
        }

        if (result != GameState.PLAYING) {
            lifecycle.writeLock().lock();
            try {
                if (executor == runningExecutor) {
                    stopGameLoops();
                    state = result;
                }
            } finally {
                lifecycle.writeLock().unlock();
            }
        }
    }

    public void enqueueCommand(Command command) {
        lifecycle.readLock().lock();
        try {
            if (state == GameState.PLAYING) {
                gameLoop.enqueue(command);
            }
        } finally {
            lifecycle.readLock().unlock();
        }
    }

    public void setHeldDirection(Direction direction) {
        lifecycle.readLock().lock();
        try {
            if (state == GameState.PLAYING) {
                gameLoop.setHeldDirection(direction);
            }
        } finally {
            lifecycle.readLock().unlock();
        }
    }

    public void backToMenu() {
        lifecycle.writeLock().lock();
        try {
            stopGameLoops();
            world = null;
            currentMapPath = null;
            state = GameState.MENU;
        } finally {
            lifecycle.writeLock().unlock();
        }
    }

    private void stopGameLoops() {
        if (executor != null) {
            // Semua loop berhenti bareng supaya task lama ga kebawa ke sesi baru.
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
