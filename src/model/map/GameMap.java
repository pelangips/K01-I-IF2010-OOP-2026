package model.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.LinkedHashMap;
import java.util.Map;

import model.powerup.PowerUpType;
import model.block.Block;
import model.block.DestructibleBlock;
import model.block.ReinforcedBlock;
import model.bomb.BlastReaction;
import model.bomb.Bomb;
import model.bomb.ExplosionMap;
import model.tile.FloorTile;
import model.tile.GateTile;
import model.tile.SwitchTile;
import model.tile.Tile;
import util.Position;

public class GameMap implements ExplosionMap {

    private final int width;
    private final int height;
    private final Grid<Tile> tiles;

    private Position playerSpawn;
    private final List<Position> enemySpawns = new ArrayList<>();
    private Position bossSpawn;
    private Position exit;

    // Lokasi Power-Up yang ditentukan dalam konfigurasi map.
    private final Map<Position, PowerUpType> powerUpSpawns = new LinkedHashMap<>();

    private final List<GateTile> gates = new ArrayList<>();
    private final List<SwitchTile> switches = new ArrayList<>();

    public GameMap(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Map dimensions must be positive.");
        }

        this.width = width;
        this.height = height;
        this.tiles = new Grid<>(width, height);
    }

    public Tile getTile(Position position) {
        return tiles.get(position);
    }

    public void setTile(Position position, Tile tile) {
        if (tile == null) {
            throw new IllegalArgumentException("Tile cannot be null.");
        }
        if (powerUpSpawns.containsKey(position) && !(tile instanceof FloorTile)) {
            throw new IllegalArgumentException("Remove the Power-Up before replacing its FloorTile.");
        }

        if (!position.equals(tile.getPosition())) {
            throw new IllegalArgumentException(
                "Tile position does not match grid position."
            );
        }

        Tile oldTile = tiles.get(position);

        if (oldTile instanceof GateTile oldGate) {
            gates.remove(oldGate);
        }

        if (oldTile instanceof SwitchTile oldSwitch) {
            switches.remove(oldSwitch);
        }

        tiles.set(position, tile);

        if (tile instanceof GateTile gate) {
            gates.add(gate);
        }

        if (tile instanceof SwitchTile switchTile) {
            switches.add(switchTile);
        }
    }

    public boolean isInside(Position position) {
        return tiles.isInside(position);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Grid<Tile> getTiles() {
        return tiles;
    }

    public Position getPlayerSpawn() {
        return playerSpawn;
    }

    public void setPlayerSpawn(Position position) {
        this.playerSpawn = position;
    }

    public List<Position> getEnemySpawns() {
        return Collections.unmodifiableList(enemySpawns);
    }

    public void addEnemySpawn(Position position) {
        enemySpawns.add(position);
    }

    public boolean removeEnemySpawn(Position position) {
        return enemySpawns.remove(position);
    }

    public Position getBossSpawn() {
        return bossSpawn;
    }

    public void setBossSpawn(Position position) {
        this.bossSpawn = position;
    }

    public Position getExit() {
        return exit;
    }

    public void setExit(Position position) {
        this.exit = position;
    }

    // Mengambil seluruh lokasi Power-Up.
    public Map<Position, PowerUpType> getPowerUpSpawns() {
        return Collections.unmodifiableMap(powerUpSpawns);
    }

    // Menambahkan Power-Up pada posisi tertentu.
    public void addPowerUpSpawn(Position position, PowerUpType type) {
        if (position == null) {
            throw new IllegalArgumentException("Power-Up position cannot be null.");
        }

        if (!isInside(position)) {
            throw new IllegalArgumentException("Power-Up position is outside the map.");
        }

        if (type == null) {
            throw new IllegalArgumentException("Power-Up type cannot be null.");
        }

        if (!(getTile(position) instanceof FloorTile)) {
            throw new IllegalArgumentException("Power-Up must be placed on a FloorTile.");
        }

        if (position.equals(playerSpawn) || position.equals(bossSpawn) || position.equals(exit) || enemySpawns.contains(position)) {
            throw new IllegalArgumentException("Power-Up cannot overlap with a spawn or exit position.");
        }

        powerUpSpawns.put(position, type);
    }

    // Menghapus Power-Up dari posisi tertentu.
    public void removePowerUpSpawn(Position position) {
        powerUpSpawns.remove(position);
    }

    public List<GateTile> getGates() {
        return Collections.unmodifiableList(gates);
    }

    public List<SwitchTile> getSwitches() {
        return Collections.unmodifiableList(switches);
    }

    /**
     * Connects every switch to every gate.
     */
    public void connectSwitchesAndGates() {
        for (SwitchTile switchTile : switches) {
            for (GateTile gate : gates) {
                switchTile.addObserver(gate);
            }
        }
    }

    /**
     * Retries closing gates that were waiting for their
     * occupied positions to become empty.
     *
     * The predicate must check Player, Enemy, and Bomb positions.
     */
    public void retryPendingGateClosures(
            Predicate<Position> isOccupied) {

        for (GateTile gate : gates) {
            gate.tryClose(isOccupied);
        }
    }

    public void forEachTile(Consumer<Tile> action) {
        tiles.forEach(action);
    }

    public boolean hasActiveBlockAt(Position position) {
        Tile tile = getTile(position);

        return tile instanceof Block block && block.isActive();
    }

    @Override
    public BlastReaction reactTo(Position position, Bomb source) {
        if (!isInside(position)) {
            return BlastReaction.STOP;
        }

        Tile tile = getTile(position);
        if (tile == null) {
            return BlastReaction.STOP;
        }

        if (!tile.blocksExplosion()) {
            return BlastReaction.PASS;
        }

        if (tile instanceof DestructibleBlock) {
            return BlastReaction.DESTROY_AND_STOP;
        }

        if (tile instanceof ReinforcedBlock && source.canBreakReinforced()) {
            return BlastReaction.DESTROY_AND_STOP;
        }

        // Tembok dan gate tertutup menahan ledakan tanpa ikut hancur.
        return BlastReaction.STOP;
    }

    @Override
    public boolean canDropPowerUpAt(Position position) {
        return getTile(position) instanceof DestructibleBlock;
    }

    @Override
    public void destroyBlock(Position position) {
        Tile tile = getTile(position);
        if (tile instanceof DestructibleBlock || tile instanceof ReinforcedBlock) {
            // Tile bekas blok jadi lantai supaya player bisa lewat dan ambil drop-nya.
            setTile(position, new FloorTile(position));
        }
    }
}
