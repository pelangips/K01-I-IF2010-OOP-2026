package core;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import exception.BombPlacementException;
import model.block.DestructibleBlock;
import model.bomb.Bomb;
import model.bomb.BombType;
import model.bomb.Explosion;
import model.bomb.ExplosionHandler;
import model.bomb.ExplosionResult;
import model.entity.Player;
import model.map.GameMap;
import model.powerup.PowerUp;
import model.powerup.PowerUpSpawner;
import model.powerup.PowerUpType;
import model.tile.Tile;
import util.Direction;
import util.Position;

public final class GameWorld {

    private final GameMap currentMap;
    private final Player player;
    private final ReentrantLock lock = new ReentrantLock();
    private final List<Bomb> bombs = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private final ExplosionHandler explosionHandler;
    private final GameTimer timer = new GameTimer();
    private String message = "";

    // Nilai awal sesuai dengan spesifikasi tubes
    private final int score = 0;

    GameWorld(GameMap map) {
        this.currentMap = map;

        Position playerSpawn = map.getPlayerSpawn();
        this.player = new Player(playerSpawn);

        loadPlacedPowerUps();

        PowerUpSpawner powerUpSpawner = new PowerUpSpawner();
        reserveRemoteDetonator(powerUpSpawner);
        this.explosionHandler = new ExplosionHandler(map, powerUpSpawner);
    }

    private void loadPlacedPowerUps() {

        currentMap.getPowerUpSpawns().forEach(
            (position, type) -> {
                powerUps.add(new PowerUp(position, type));
            }
        );
    }

    private void reserveRemoteDetonator(PowerUpSpawner powerUpSpawner) {
        // Blok D pertama di Blue Resort bisa dicapai lewat jalur dari spawn.
        for (int row = 1; row <= currentMap.getHeight(); row++) {
            for (int col = 1; col <= currentMap.getWidth(); col++) {
                Position position = new Position(row, col);
                if (currentMap.getTile(position) instanceof DestructibleBlock) {
                    powerUpSpawner.addGuaranteedDrop(position, PowerUpType.REMOTE_DETONATOR);
                    return;
                }
            }
        }
    }

    public boolean movePlayer(Direction direction) {
        lock.lock();
        try {
            if (!player.isAlive() || !player.tryMove(direction, this::canEnter)) {
                return false;
            }

            enterPlayerTile();
            applyExplosionDamage();
            currentMap.retryPendingGateClosures(this::isOccupied);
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
        // Yang dicek tile tujuan, jadi player masih bisa keluar dari tile bomnya sendiri.
        return tile.isWalkable() && !hasActiveBombAt(position);
    }

    private boolean hasActiveBombAt(Position position) {
        for (Bomb bomb : bombs) {
            if (bomb.isActive() && bomb.getPosition().equals(position)) {
                return true;
            }
        }
        return false;
    }

    private boolean isOccupied(Position position) {
        return (player.isAlive() && player.getPosition().equals(position))
            || hasActiveBombAt(position);
    }

    private void enterPlayerTile() {
        Position position = player.getPosition();
        Tile tile = currentMap.getTile(position);
        tile.onEnter(player, currentMap);

        for (PowerUp powerUp : powerUps) {
            if (powerUp.getPosition().equals(position)) {
                powerUp.applyTo(player);
                if (powerUp.getType() == PowerUpType.REMOTE_DETONATOR) {
                    message = "Remote Bomb unlocked.";
                }
            }
        }
        powerUps.removeIf(powerUp -> !powerUp.isActive());
    }

    public void placeBomb() {
        lock.lock();
        try {
            if (!player.isAlive()) {
                return;
            }

            Bomb bomb = player.placeBomb(this::canEnter);
            bombs.add(bomb);
            message = "";
        } catch (BombPlacementException exception) {
            message = exception.getMessage();
        } finally {
            lock.unlock();
        }
    }

    public void selectBomb(BombType type) {
        lock.lock();
        try {
            if (!player.isAlive()) {
                return;
            }

            if (player.selectBomb(type)) {
                message = "";
            } else {
                message = "Collect a Remote Detonator to select Remote Bomb.";
            }
        } finally {
            lock.unlock();
        }
    }

    public void detonateRemoteBombs() {
        lock.lock();
        try {
            if (!player.isAlive()) {
                return;
            }

            if (player.detonateRemoteBombs()) {
                message = "";
            } else {
                message = "No active Remote Bombs.";
            }
        } finally {
            lock.unlock();
        }
    }

    boolean updatePlayerAndTimer(double deltaTime) {
        lock.lock();
        try {
            timer.tick(deltaTime);
            if (timer.isTimeUp() || !player.isAlive()) {
                return false;
            }

            player.update(deltaTime);
            return true;
        } finally {
            lock.unlock();
        }
    }

    boolean hasEnded() {
        lock.lock();
        try {
            return timer.isTimeUp() || !player.isAlive();
        } finally {
            lock.unlock();
        }
    }

    void updateBombsAndMap(double deltaTime) {
        lock.lock();
        try {
            // Ledakan baru ditambah setelah yang lama di-update, biar durasinya utuh.
            for (Explosion explosion : explosions) {
                explosion.update(deltaTime);
            }
            explosions.removeIf(explosion -> !explosion.isActive());

            for (Bomb bomb : bombs) {
                bomb.update(deltaTime);
                for (Explosion explosion : explosions) {
                    if (explosion.covers(bomb.getPosition())) {
                        bomb.trigger();
                        break;
                    }
                }
            }

            ExplosionResult result = explosionHandler.resolve(bombs);
            explosions.addAll(result.explosions());
            powerUps.addAll(result.newPowerUps());
            bombs.removeIf(bomb -> !bomb.isActive());

            applyExplosionDamage();
            // Gate bisa nutup setelah bom yang tadi nahan gate selesai meledak.
            currentMap.retryPendingGateClosures(this::isOccupied);
        } finally {
            lock.unlock();
        }
    }

    private void applyExplosionDamage() {
        if (!player.isAlive() || player.isInvulnerable()) {
            return;
        }

        for (Explosion explosion : explosions) {
            explosionHandler.applyDamage(explosion, List.of(player));
            if (player.isRespawnPending()) {
                // Respawn langsung ngasih invulnerability, termasuk kalau chain-nya numpuk.
                player.respawn(this::canEnter);
                enterPlayerTile();
                return;
            }

            if (!player.isAlive()) {
                return;
            }
        }
    }

    public WorldSnapshot snapshot() {
        lock.lock();
        try {
            char[][] symbols = new char[currentMap.getHeight()][currentMap.getWidth()];
            currentMap.forEachTile(tile -> writeSymbol(symbols, tile.getPosition(), tile.getSymbol()));

            for (PowerUp powerUp : powerUps) {
                writeSymbol(symbols, powerUp.getPosition(), powerUp.getSymbol());
            }
            for (Bomb bomb : bombs) {
                writeSymbol(symbols, bomb.getPosition(), bomb.getSymbol());
            }
            for (Explosion explosion : explosions) {
                for (Position position : explosion.getAffectedTiles()) {
                    writeSymbol(symbols, position, explosion.getSymbol());
                }
            }

            Position playerPosition = player.isAlive() ? player.getPosition() : null;
            int bombCapacity = player.getBombCapacity();
            return new WorldSnapshot(
                symbols, playerPosition, player.getLives(), score, timer.getRemainingSeconds(),
                player.getSelectedBombType(), bombCapacity - player.getActiveBombs(),
                bombCapacity, message
            );
        } finally {
            lock.unlock();
        }
    }

    public char[][] copyMapSymbols() {
        WorldSnapshot snapshot = snapshot();
        char[][] symbols = snapshot.mapSymbols();
        if (snapshot.playerPosition() != null) {
            writeSymbol(symbols, snapshot.playerPosition(), player.getSymbol());
        }
        return symbols;
    }

    private static void writeSymbol(char[][] symbols, Position position, char symbol) {
        symbols[position.row() - 1][position.col() - 1] = symbol;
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
        lock.lock();
        try {
            return timer.getRemainingSeconds();
        } finally {
            lock.unlock();
        }
    }
}
