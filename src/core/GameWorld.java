package core;

import java.util.concurrent.locks.ReentrantLock;

import model.entity.Player;
import model.map.GameMap;
import model.tile.Tile;
import util.Direction;
import util.Position;

public final class GameWorld {

    private final GameMap currentMap;
    private final Player player;
    private final ReentrantLock lock = new ReentrantLock();

    // Nilai awal sesuai dengan spesifikasi tubes
    private final int score = 0;
    private final int remainingSeconds = 300;

    GameWorld(GameMap map) {
        this.currentMap = map;

        Position playerSpawn = map.getPlayerSpawn();
        this.player = new Player(playerSpawn);
    }

    public boolean movePlayer(Direction direction) {
        lock.lock();
        try {
            if (!player.tryMove(direction, this::canEnter)) {
                return false;
            }

            Position playerPosition = player.getPosition();
            Tile destination = currentMap.getTile(playerPosition);

            // Efek air dan switch baru jalan kalo player beneran pindah tile.
            destination.onEnter(player, currentMap);
            currentMap.retryPendingGateClosures(playerPosition::equals);
            return true;
        } finally {
            lock.unlock();
        }
    }

    private boolean canEnter(Position position) {
        if (!currentMap.isInside(position)) {
            return false;
        }

        Tile tile = currentMap.getTile(position);
        return tile.isWalkable();
    }

    void updatePlayer(double deltaTime) {
        lock.lock();
        try {
            player.update(deltaTime);
        } finally {
            lock.unlock();
        }
    }

    public char[][] copyMapSymbols() {
        lock.lock();
        try {
            // Swing baca salinan biar posisi player dan gate berasal dari tick yang sama.
            char[][] symbols = new char[currentMap.getHeight()][currentMap.getWidth()];
            currentMap.forEachTile(tile -> {
                Position position = tile.getPosition();
                symbols[position.row() - 1][position.col() - 1] = tile.getSymbol();
            });

            Position playerPosition = player.getPosition();
            symbols[playerPosition.row() - 1][playerPosition.col() - 1] = player.getSymbol();
            return symbols;
        } finally {
            lock.unlock();
        }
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
