package model.map;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import model.powerup.PowerUpType;
import model.tile.ExitTile;
import model.tile.FloorTile;
import model.tile.Tile;
import util.Position;

public class MapSaver {

    /**
     * Menyimpan hasil MapEditor ke file.
     */
    public void save(MapEditor editor, String filePath)
            throws IOException {

        if (editor == null) {
            throw new IllegalArgumentException(
                "MapEditor cannot be null."
            );
        }

        save(editor.createSnapshot(), filePath);
    }

    /**
     * Menyimpan GameMap ke file .txt.
     */
    public void save(GameMap map, String filePath)
            throws IOException {

        if (map == null) {
            throw new IllegalArgumentException(
                "GameMap cannot be null."
            );
        }

        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException(
                "File path cannot be empty."
            );
        }

        String content = serialize(map);

        Path path = Path.of(filePath);

        // Membuat folder tujuan jika belum tersedia.
        Path parent = path.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        // Menulis map menggunakan UTF-8.
        Files.writeString(
            path,
            content,
            StandardCharsets.UTF_8
        );
    }

    /**
     * Mengubah seluruh isi GameMap menjadi teks.
     */
    private String serialize(GameMap map) {

        StringBuilder result = new StringBuilder();

        Map<Position, PowerUpType> powerUps =
            map.getPowerUpSpawns();

        for (int row = 1; row <= map.getHeight(); row++) {

            for (int col = 1; col <= map.getWidth(); col++) {

                Position position = new Position(row, col);

                Tile tile = map.getTile(position);

                if (tile == null) {
                    throw new IllegalStateException(
                        "Missing tile at position " + position
                    );
                }

                char symbol = getSymbol(
                    map,
                    position,
                    tile,
                    powerUps
                );

                result.append(symbol);
            }

            if (row < map.getHeight()) {
                result.append(System.lineSeparator());
            }
        }

        return result.toString();
    }

    /**
     * Menentukan simbol berdasarkan metadata map
     * dan jenis tile pada posisi tertentu.
     */
    private char getSymbol(
            GameMap map,
            Position position,
            Tile tile,
            Map<Position, PowerUpType> powerUps) {

        boolean isPlayer =
            position.equals(map.getPlayerSpawn());

        boolean isEnemy =
            map.getEnemySpawns().contains(position);

        boolean isBoss =
            position.equals(map.getBossSpawn());

        boolean isExit =
            position.equals(map.getExit());

        int spawnCount = 0;

        if (isPlayer) spawnCount++;
        if (isEnemy) spawnCount++;
        if (isBoss) spawnCount++;
        if (isExit) spawnCount++;

        if (spawnCount > 1) {
            throw new IllegalStateException(
                "Multiple spawn markers at " + position
            );
        }

        if (spawnCount > 0 && powerUps.containsKey(position)) {
            throw new IllegalStateException(
                "Spawn and Power-Up overlap at " + position
            );
        }

        // Spawn markers.
        if (isPlayer) {
            if (!(tile instanceof FloorTile)) {
                throw new IllegalStateException(
                    "Player spawn must be on a FloorTile."
                );
            }
            return 'P';
        }

        if (isEnemy) {
            if (!(tile instanceof FloorTile)) {
                throw new IllegalStateException(
                    "Enemy spawn must be on a FloorTile."
                );
            }
            return 'E';
        }

        if (isBoss) {
            if (!(tile instanceof FloorTile)) {
                throw new IllegalStateException(
                    "Boss spawn must be on a FloorTile."
                );
            }
            return 'B';
        }

        if (isExit) {
            if (!(tile instanceof ExitTile)) {
                throw new IllegalStateException(
                    "Exit position must contain an ExitTile."
                );
            }
            return 'X';
        }

        // Power-Up markers.
        PowerUpType powerUpType = powerUps.get(position);

        if (powerUpType != null) {

            if (!(tile instanceof FloorTile)) {
                throw new IllegalStateException(
                    "Power-Up must be placed on a FloorTile."
                );
            }

            return getPowerUpSymbol(powerUpType);
        }

        // Ordinary tile symbol.
        return tile.getSymbol();
    }

    /**
     * Mengubah PowerUpType menjadi simbol sesuai F07.2.
     */
    private char getPowerUpSymbol(PowerUpType type) {

        return switch (type) {
            case BOMB_UP -> '+';
            case FIRE_UP -> 'f';
            case SPEED_UP -> 's';
            case REMOTE_DETONATOR -> 'r';
            case HEART -> 'h';
        };
    }
}
