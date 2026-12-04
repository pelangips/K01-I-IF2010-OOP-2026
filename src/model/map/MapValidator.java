package model.map;

import exception.InvalidMapException;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import model.block.Block;
import model.block.DestructibleBlock;
import model.block.IndestructibleBlock;
import model.powerup.PowerUpType;
import model.tile.ExitTile;
import model.tile.FloorTile;
import model.tile.GateTile;
import model.tile.SwitchTile;
import model.tile.Tile;
import model.tile.WaterTile;
import util.Direction;
import util.Position;

public class MapValidator {

    private static final int REQUIRED_WIDTH = 14;
    private static final int REQUIRED_HEIGHT = 10;
    private static final int REQUIRED_ENEMIES = 5;

    public void validate(GameMap map) throws InvalidMapException {

        if (map == null) {
            throw new InvalidMapException("Map cannot be null.");
        }

        checkSize(map);
        checkTiles(map);
        checkSpawnCounts(map);
        checkBlueResortRequirements(map);
        checkPowerUps(map);
        checkInitialGateState(map);
        checkReachability(map);
        checkGuaranteedRemoteDetonator(map);
    }

    private void checkSize(GameMap map) throws InvalidMapException {

        if (map.getWidth() != REQUIRED_WIDTH
                || map.getHeight() != REQUIRED_HEIGHT) {

            throw new InvalidMapException(
                "Map must be 14x10. Found "
                + map.getWidth() + "x" + map.getHeight()
            );
        }
    }

    private void checkTiles(GameMap map) throws InvalidMapException {

        for (int row = 1; row <= map.getHeight(); row++) {
            for (int col = 1; col <= map.getWidth(); col++) {

                Position position = new Position(row, col);

                if (map.getTile(position) == null) {
                    throw new InvalidMapException(
                        "Missing tile at " + position
                    );
                }
            }
        }
    }

    private void checkSpawnCounts(GameMap map)
            throws InvalidMapException {

        if (map.getPlayerSpawn() == null) {
            throw new InvalidMapException("Player spawn is missing.");
        }

        if (map.getEnemySpawns().size() != REQUIRED_ENEMIES) {
            throw new InvalidMapException(
                "Map must contain exactly 5 Enemy spawns."
            );
        }

        if (map.getBossSpawn() == null) {
            throw new InvalidMapException("Boss spawn is missing.");
        }

        if (map.getExit() == null) {
            throw new InvalidMapException("Exit is missing.");
        }

        Set<Position> spawnPositions = new HashSet<>();

        addSpawn(spawnPositions, map.getPlayerSpawn(), "Player");

        for (Position enemy : map.getEnemySpawns()) {
            addSpawn(spawnPositions, enemy, "Enemy");
        }

        addSpawn(spawnPositions, map.getBossSpawn(), "Boss");
        addSpawn(spawnPositions, map.getExit(), "Exit");

        for (Position position : spawnPositions) {

            if (!map.isInside(position)) {
                throw new InvalidMapException(
                    "Spawn outside map: " + position
                );
            }

            Tile tile = map.getTile(position);

            if (tile == null || !tile.isWalkable()) {
                throw new InvalidMapException(
                    "Spawn is not on a walkable tile: " + position
                );
            }
        }

        // Metadata Exit harus menunjuk ke satu-satunya ExitTile pada map.
        int exitTileCount = 0;
        Position exitTilePosition = null;

        for (int row = 1; row <= map.getHeight(); row++) {
            for (int col = 1; col <= map.getWidth(); col++) {
                Position position = new Position(row, col);

                if (map.getTile(position) instanceof ExitTile) {
                    exitTileCount++;
                    exitTilePosition = position;
                }
            }
        }

        if (exitTileCount != 1 || !map.getExit().equals(exitTilePosition)) {
            throw new InvalidMapException(
                "Map must contain exactly one ExitTile matching the Exit spawn."
            );
        }
    }

    private void addSpawn(
            Set<Position> positions,
            Position position,
            String type) throws InvalidMapException {

        if (position == null) {
            throw new InvalidMapException(
                type + " spawn cannot be null."
            );
        }

        if (!positions.add(position)) {
            throw new InvalidMapException(
                "Overlapping spawn positions: " + position
            );
        }
    }

    /**
     * Blue Resort wajib memiliki block dan mekanisme lingkungan
     * yang ditentukan pada F07.1 dan F07.3.2.
     */
    private void checkBlueResortRequirements(GameMap map)
            throws InvalidMapException {

        int indestructibleCount = 0;
        int destructibleCount = 0;
        int waterCount = 0;

        for (int row = 1; row <= map.getHeight(); row++) {
            for (int col = 1; col <= map.getWidth(); col++) {

                Tile tile = map.getTile(new Position(row, col));

                if (tile instanceof IndestructibleBlock) {
                    indestructibleCount++;
                } else if (tile instanceof DestructibleBlock) {
                    destructibleCount++;
                }

                if (tile instanceof WaterTile) {
                    waterCount++;
                }
            }
        }

        if (indestructibleCount == 0) {
            throw new InvalidMapException(
                "Blue Resort must contain at least one Indestructible Block (#)."
            );
        }

        if (destructibleCount == 0) {
            throw new InvalidMapException(
                "Blue Resort must contain at least one Destructible Block (D)."
            );
        }

        if (waterCount == 0) {
            throw new InvalidMapException(
                "Blue Resort must contain at least one Water Tile (W)."
            );
        }

        if (map.getSwitches().isEmpty()) {
            throw new InvalidMapException(
                "Blue Resort must contain at least one Switch (S)."
            );
        }

        if (map.getGates().isEmpty()) {
            throw new InvalidMapException(
                "Blue Resort must contain at least one Gate (G)."
            );
        }
    }

    /**
     * Validates every Power-Up position and type.
     */
    private void checkPowerUps(GameMap map)
            throws InvalidMapException {

        Set<Position> occupiedPositions = new HashSet<>();

        occupiedPositions.add(map.getPlayerSpawn());
        occupiedPositions.add(map.getBossSpawn());
        occupiedPositions.add(map.getExit());
        occupiedPositions.addAll(map.getEnemySpawns());

        for (Map.Entry<Position, PowerUpType> entry
                : map.getPowerUpSpawns().entrySet()) {

            Position position = entry.getKey();
            PowerUpType type = entry.getValue();

            if (position == null) {
                throw new InvalidMapException(
                    "Power-Up position cannot be null."
                );
            }

            if (!map.isInside(position)) {
                throw new InvalidMapException(
                    "Power-Up outside map: " + position
                );
            }

            if (type == null) {
                throw new InvalidMapException(
                    "Power-Up type cannot be null at " + position
                );
            }

            if (occupiedPositions.contains(position)) {
                throw new InvalidMapException(
                    "Power-Up overlaps with a spawn or exit at "
                    + position
                );
            }

            Tile tile = map.getTile(position);

            if (!(tile instanceof FloorTile)) {
                throw new InvalidMapException(
                    "Power-Up must be placed on a FloorTile: "
                    + position
                );
            }
        }
    }

    /**
     * Seluruh Gate Blue Resort wajib dimulai dalam kondisi CLOSED.
     */
    private void checkInitialGateState(GameMap map)
            throws InvalidMapException {

        for (GateTile gate : map.getGates()) {
            if (gate.isOpen() || gate.isPendingClose()) {
                throw new InvalidMapException(
                    "All Blue Resort Gates must start CLOSED. "
                    + "Invalid Gate at " + gate.getPosition()
                );
            }
        }
    }

    /**
     * Memastikan semua enemy, boss, dan exit dapat dicapai secara berurutan.
     * Destructible Block dan Reinforced Block dianggap dapat dihancurkan;
     * Indestructible Block tetap menjadi penghalang. Kondisi Gate mengikuti
     * perpindahan Switch.
     */
    private void checkReachability(GameMap map)
            throws InvalidMapException {

        SearchState initialState = new SearchState(
            map.getPlayerSpawn(),
            false
        );

        Set<SearchState> reachableFromPlayer = findReachableStates(
            map,
            initialState,
            true,
            false
        );

        for (Position enemySpawn : map.getEnemySpawns()) {
            if (!containsPosition(reachableFromPlayer, enemySpawn)) {
                throw new InvalidMapException(
                    "Enemy spawn cannot be reached from Player spawn: "
                    + enemySpawn
                );
            }
        }

        Set<SearchState> bossStates = new HashSet<>();

        for (SearchState state : reachableFromPlayer) {
            if (state.position().equals(map.getBossSpawn())) {
                bossStates.add(state);
            }
        }

        if (bossStates.isEmpty()) {
            throw new InvalidMapException(
                "Boss spawn cannot be reached from Player spawn."
            );
        }

        // Periksa jalur dari posisi Boss menuju Exit, bukan hanya
        // memastikan keduanya dapat dicapai secara terpisah dari Player.
        for (SearchState bossState : bossStates) {

            Set<SearchState> reachableAfterBoss = findReachableStates(
                map,
                bossState,
                true,
                true
            );

            if (containsPosition(reachableAfterBoss, map.getExit())) {
                return;
            }
        }

        throw new InvalidMapException(
            "Exit cannot be reached after reaching the Boss spawn."
        );
    }

    private Set<SearchState> findReachableStates(
            GameMap map,
            SearchState initialState,
            boolean destructibleBlocksPassable,
            boolean allowExit) {

        Queue<SearchState> queue = new ArrayDeque<>();
        Set<SearchState> visited = new HashSet<>();

        queue.add(initialState);
        visited.add(initialState);

        while (!queue.isEmpty()) {

            SearchState current = queue.poll();

            for (Direction direction : Direction.values()) {

                Position nextPosition =
                    current.position().translate(direction);

                if (!map.isInside(nextPosition)) {
                    continue;
                }

                Tile nextTile = map.getTile(nextPosition);

                // Exit baru dapat dimasuki setelah seluruh musuh dan Boss dikalahkan.
                if (nextTile instanceof ExitTile && !allowExit) {
                    continue;
                }

                if (!isPassable(
                        nextTile,
                        current.gatesOpen(),
                        destructibleBlocksPassable)) {
                    continue;
                }

                boolean nextGateState = current.gatesOpen();

                // Memasuki Switch mengubah kondisi seluruh Gate.
                if (nextTile instanceof SwitchTile) {
                    nextGateState = !nextGateState;
                }

                SearchState nextState = new SearchState(
                    nextPosition,
                    nextGateState
                );

                if (visited.add(nextState)) {
                    queue.add(nextState);
                }
            }
        }

        return visited;
    }

    private boolean isPassable(
            Tile tile,
            boolean gatesOpen,
            boolean destructibleBlocksPassable) {

        if (tile == null) {
            return false;
        }

        if (tile instanceof GateTile) {
            return gatesOpen;
        }

        if (tile instanceof Block block && block.isActive()) {
            if (block instanceof IndestructibleBlock) {
                return false;
            }

            return destructibleBlocksPassable;
        }

        return tile.isWalkable();
    }

    private boolean containsPosition(
            Set<SearchState> states,
            Position position) {

        for (SearchState state : states) {
            if (state.position().equals(position)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Mencari Destructible Block yang dapat diserang dari tile yang
     * bisa dicapai Player tanpa harus menghancurkan block lain terlebih dahulu.
     * Posisi ini dipakai GameWorld untuk menempatkan guaranteed drop.
     */
    public Position findReachableDestructibleBlock(GameMap map) {

        if (map == null || map.getPlayerSpawn() == null
                || !map.isInside(map.getPlayerSpawn())) {
            return null;
        }

        Set<SearchState> reachableStates = findReachableStates(
            map,
            new SearchState(map.getPlayerSpawn(), false),
            false,
            false
        );

        Set<Position> reachablePositions = new HashSet<>();
        for (SearchState state : reachableStates) {
            reachablePositions.add(state.position());
        }

        // Urutan scan dibuat deterministik agar hasil validasi dan gameplay sama.
        for (int row = 1; row <= map.getHeight(); row++) {
            for (int col = 1; col <= map.getWidth(); col++) {

                Position blockPosition = new Position(row, col);
                Tile tile = map.getTile(blockPosition);

                if (!(tile instanceof DestructibleBlock block)
                        || !block.isActive()) {
                    continue;
                }

                for (Direction direction : Direction.values()) {
                    Position adjacent = blockPosition.translate(direction);

                    if (reachablePositions.contains(adjacent)) {
                        return blockPosition;
                    }
                }
            }
        }

        return null;
    }

    /**
     * Memeriksa apakah Remote Detonator yang ditempatkan langsung pada map
     * dapat dicapai, termasuk setelah Destructible/Reinforced Block dihancurkan.
     */
    public boolean hasReachableRemoteDetonator(GameMap map) {

        if (map == null || map.getPlayerSpawn() == null
                || !map.isInside(map.getPlayerSpawn())) {
            return false;
        }

        Set<SearchState> reachableStates = findReachableStates(
            map,
            new SearchState(map.getPlayerSpawn(), false),
            true,
            false
        );

        for (Map.Entry<Position, PowerUpType> entry
                : map.getPowerUpSpawns().entrySet()) {

            if (entry.getValue() == PowerUpType.REMOTE_DETONATOR
                    && containsPosition(reachableStates, entry.getKey())) {
                return true;
            }
        }

        return false;
    }

    private void checkGuaranteedRemoteDetonator(GameMap map)
            throws InvalidMapException {

        if (hasReachableRemoteDetonator(map)) {
            return;
        }

        if (findReachableDestructibleBlock(map) != null) {
            return;
        }

        throw new InvalidMapException(
            "Map must provide a reachable Remote Detonator: place one on a "
            + "reachable FloorTile or make at least one Destructible Block "
            + "reachable so it can guarantee the drop."
        );
    }

    private record SearchState(
        Position position,
        boolean gatesOpen
    ) {
    }
}
