package core;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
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
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread gameThread = new Thread(task, "game-loop");
            gameThread.setDaemon(true);
            return gameThread;
        });
        executor.scheduleWithFixedDelay(gameLoop, 0, GameLoop.TICK_MILLIS, TimeUnit.MILLISECONDS);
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
            // Antrean ikut sesi lama, jadi inputnya ga kebawa pas start lagi.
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
