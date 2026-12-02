package core;

import exception.InvalidMapException;
import model.map.GameMap;
import model.map.MapLoader;
import model.map.MapValidator;

public final class GameManager {

    private static final GameManager INSTANCE = new GameManager();

    private GameState state = GameState.MENU;
    private GameWorld world;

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

        world = new GameWorld(loadedMap);
        state = GameState.PLAYING;
    }

    public void backToMenu() {
        world = null;
        state = GameState.MENU;
    }

    public GameState getState() {
        return state;
    }

    public GameWorld getWorld() {
        return world;
    }
}
