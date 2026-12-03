package model.map;

import exception.InvalidMapException;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import model.block.Block;
import model.powerup.PowerUpType;
import model.tile.FloorTile;
import model.tile.GateTile;
import model.tile.SwitchTile;
import model.tile.Tile;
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
        checkPowerUps(map);
        checkReachability(map);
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
            throw new InvalidMapException(
                "Player spawn is missing."
            );
        }

        if (map.getEnemySpawns().size() != REQUIRED_ENEMIES) {
            throw new InvalidMapException(
                "Map must contain exactly 5 Enemy spawns."
            );
        }

        if (map.getBossSpawn() == null) {
            throw new InvalidMapException(
                "Boss spawn is missing."
            );
        }

        if (map.getExit() == null) {
            throw new InvalidMapException(
                "Exit is missing."
            );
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

    // Cek jalur dengan menyimpan posisi dan kondisi gate karena satu tile bisa dicapai dalam dua kondisi.
    private void checkReachability(GameMap map)
            throws InvalidMapException {

        boolean initialGatesOpen = getInitialGateState(map);

        Position start = map.getPlayerSpawn();

        Queue<SearchState> queue = new ArrayDeque<>();
        Set<SearchState> visited = new HashSet<>();

        SearchState initialState =
            new SearchState(start, initialGatesOpen);

        queue.add(initialState);
        visited.add(initialState);

        boolean bossReachable = false;
        boolean exitReachable = false;

        while (!queue.isEmpty()) {

            SearchState current = queue.poll();

            Position currentPosition = current.position();

            if (currentPosition.equals(map.getBossSpawn())) {
                bossReachable = true;
            }

            if (currentPosition.equals(map.getExit())) {
                exitReachable = true;
            }

            if (bossReachable && exitReachable) {
                return;
            }

            for (Direction direction : Direction.values()) {

                Position nextPosition =
                    currentPosition.translate(direction);

                if (!map.isInside(nextPosition)) {
                    continue;
                }

                Tile nextTile = map.getTile(nextPosition);

                if (!isPassable(nextTile, current.gatesOpen())) {
                    continue;
                }

                boolean nextGateState = current.gatesOpen();

                // Entering a switch toggles all gates.
                if (nextTile instanceof SwitchTile) {
                    nextGateState = !nextGateState;
                }

                SearchState nextState =
                    new SearchState(nextPosition, nextGateState);

                if (visited.add(nextState)) {
                    queue.add(nextState);
                }
            }
        }

        if (!bossReachable) {
            throw new InvalidMapException(
                "Boss spawn cannot be reached from Player spawn."
            );
        }

        if (!exitReachable) {
            throw new InvalidMapException(
                "Exit cannot be reached from Player spawn."
            );
        }
    }

    private boolean getInitialGateState(GameMap map)
            throws InvalidMapException {

        if (map.getGates().isEmpty()) {
            return false;
        }

        boolean initialState = map.getGates().get(0).isOpen();

        for (GateTile gate : map.getGates()) {

            if (gate.isOpen() != initialState) {
                throw new InvalidMapException(
                    "All gates must have the same initial state."
                );
            }
        }

        return initialState;
    }

    private boolean isPassable(Tile tile, boolean gatesOpen) {

        if (tile == null) {
            return false;
        }

        if (tile instanceof Block block && block.isActive()) {
            return false;
        }

        if (tile instanceof GateTile) {
            return gatesOpen;
        }

        return tile.isWalkable();
    }

    private record SearchState(
        Position position,
        boolean gatesOpen
    ) {
    }
}
