package core;

import model.entity.Player;
import model.map.GameMap;
import util.Position;

public final class GameWorld {

    private final GameMap currentMap;
    private final Player player;

    // Nilai awal sesuai dengan spesifikasi tubes
    private final int score = 0;
    private final int remainingSeconds = 300;

    GameWorld(GameMap map) {
        this.currentMap = map;

        Position playerSpawn = map.getPlayerSpawn();
        this.player = new Player(playerSpawn);
    }

    public GameMap getMap() {
        return currentMap;
    }

    public Player getPlayer() {
        return player;
    }

    public int getScore() {
        return score;
    }

    public int getRemainingSeconds() {
        return remainingSeconds;
    }
}
