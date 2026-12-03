package model.map;

import exception.InvalidMapException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import model.powerup.PowerUpType;
import model.tile.Tile;
import util.Position;

public class MapLoader {

    public GameMap load(String filePath)
            throws InvalidMapException {

        if (filePath == null || filePath.isBlank()) {
            throw new InvalidMapException(
                "Map file path cannot be empty."
            );
        }

        List<String> lines;

        try {
            lines = Files.readAllLines(
                Path.of(filePath),
                StandardCharsets.UTF_8
            );

        } catch (IOException | RuntimeException e) {
            throw new InvalidMapException(
                "Failed to read map file: " + e.getMessage()
            );
        }

        if (lines.isEmpty()) {
            throw new InvalidMapException(
                "Map file is empty."
            );
        }

        // Remove UTF-8 BOM if present.
        if (lines.get(0).startsWith("\uFEFF")) {
            lines.set(
                0,
                lines.get(0).substring(1)
            );
        }

        int height = lines.size();
        int width = lines.get(0).length();

        if (width == 0) {
            throw new InvalidMapException(
                "Map rows cannot be empty."
            );
        }

        GameMap map = new GameMap(width, height);

        for (int row = 0; row < height; row++) {

            String line = lines.get(row);

            if (line.length() != width) {
                throw new InvalidMapException(
                    "Inconsistent row width at row "
                    + (row + 1)
                );
            }

            for (int col = 0; col < width; col++) {

                char symbol = line.charAt(col);

                Position position = new Position(
                    row + 1,
                    col + 1
                );

                // Record spawn and exit metadata.
                switch (symbol) {

                    case 'P' -> {
                        if (map.getPlayerSpawn() != null) {
                            throw new InvalidMapException(
                                "Multiple Player spawns found."
                            );
                        }

                        map.setPlayerSpawn(position);
                    }

                    case 'E' -> map.addEnemySpawn(position);

                    case 'B' -> {
                        if (map.getBossSpawn() != null) {
                            throw new InvalidMapException(
                                "Multiple Boss spawns found."
                            );
                        }

                        map.setBossSpawn(position);
                    }

                    case 'X' -> {
                        if (map.getExit() != null) {
                            throw new InvalidMapException(
                                "Multiple Exit tiles found."
                            );
                        }

                        map.setExit(position);
                    }

                    default -> {
                        // No spawn metadata.
                    }
                }

                // Create the underlying tile.
                Tile tile = TileFactory.fromSymbol(
                    symbol,
                    position
                );

                map.setTile(position, tile);

                // Record Power-Up metadata.
                PowerUpType powerUpType =
                    getPowerUpType(symbol);

                if (powerUpType != null) {
                    map.addPowerUpSpawn(
                        position,
                        powerUpType
                    );
                }
            }
        }

        // Connect every Switch to every Gate.
        map.connectSwitchesAndGates();

        return map;
    }

    /**
     * Converts map symbols into PowerUpType.
     * Returns null if the symbol is not a Power-Up.
     */
    private PowerUpType getPowerUpType(char symbol) {

        return switch (symbol) {
            case '+' -> PowerUpType.BOMB_UP;
            case 'f' -> PowerUpType.FIRE_UP;
            case 's' -> PowerUpType.SPEED_UP;
            case 'r' -> PowerUpType.REMOTE_DETONATOR;
            case 'h' -> PowerUpType.HEART;

            default -> null;
        };
    }
}
