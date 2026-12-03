package model.map;

import java.util.Map;
import java.util.List;

import exception.InvalidMapException;
import model.powerup.PowerUpType;
import model.tile.ExitTile;
import model.tile.FloorTile;
import model.tile.Tile;
import util.Position;

public final class MapEditor {

    public static final int DEFAULT_WIDTH = 14;
    public static final int DEFAULT_HEIGHT = 10;

    private final GameMap map;

    // Membuat map kosong berukuran 14 x 10.
    public MapEditor() {
        map = new GameMap(DEFAULT_WIDTH, DEFAULT_HEIGHT);

        for (int row = 1; row <= DEFAULT_HEIGHT; row++) {
            for (int col = 1; col <= DEFAULT_WIDTH; col++) {
                Position position = new Position(row, col);
                map.setTile(position, new FloorTile(position));
            }
        }
    }

    // Membuat editor berdasarkan salinan map yang sudah ada.
    public MapEditor(GameMap source) {
        if (source == null) {
            throw new IllegalArgumentException(
                "Source map cannot be null."
            );
        }

        map = copyMap(source);
    }

    // Getter informasi map.

    public int getWidth() {
        return map.getWidth();
    }

    public int getHeight() {
        return map.getHeight();
    }

    public Tile getTile(Position position) {
        return map.getTile(position);
    }

    public Position getPlayerSpawn() {
        return map.getPlayerSpawn();
    }

    public List<Position> getEnemySpawns() {
        return map.getEnemySpawns();
    }

    public Position getBossSpawn() {
        return map.getBossSpawn();
    }

    public Position getExit() {
        return map.getExit();
    }

    public Map<Position, PowerUpType> getPowerUpSpawns() {
        return map.getPowerUpSpawns();
    }

    // Mengganti tile berdasarkan simbol.
    public void setTile(Position position, char symbol)
            throws InvalidMapException {

        requireInside(position);

        // Spawn marker bukan jenis tile tersendiri.
        switch (symbol) {
            case 'P' -> {
                setPlayerSpawn(position);
                return;
            }
            case 'E' -> {
                addEnemySpawn(position);
                return;
            }
            case 'B' -> {
                setBossSpawn(position);
                return;
            }
            case 'X' -> {
                setExit(position);
                return;
            }
            default -> {
                // Lanjutkan pembuatan tile biasa.
            }
        }

        Tile newTile = TileFactory.fromSymbol(symbol, position);

        // Hapus metadata spawn pada posisi yang diganti.
        clearMarkersAt(position);

        // Power-Up hanya boleh berada di FloorTile.
        if (!(newTile instanceof FloorTile)) {
            map.removePowerUpSpawn(position);
        }

        map.setTile(position, newTile);
    }

    // Mengatur Player Spawn.
    public void setPlayerSpawn(Position position) {
        requireFloor(position);
        ensureNoOtherMarker(position, "Player");

        if (map.getPowerUpSpawns().containsKey(position)) {
            throw new IllegalArgumentException(
                "Player spawn cannot overlap with a Power-Up."
            );
        }

        map.setPlayerSpawn(position);
    }

    // Menambahkan Enemy Spawn.
    public void addEnemySpawn(Position position) {
        requireFloor(position);
        ensureNoOtherMarker(position, "Enemy");

        if (map.getPowerUpSpawns().containsKey(position)) {
            throw new IllegalArgumentException(
                "Enemy spawn cannot overlap with a Power-Up."
            );
        }

        if (map.getEnemySpawns().contains(position)) {
            throw new IllegalArgumentException(
                "Enemy spawn already exists at " + position
            );
        }

        map.addEnemySpawn(position);
    }

    // Menghapus Enemy Spawn.
    public void removeEnemySpawn(Position position) {
        map.removeEnemySpawn(position);
    }

    // Mengatur Boss Spawn.
    public void setBossSpawn(Position position) {
        requireFloor(position);
        ensureNoOtherMarker(position, "Boss");

        if (map.getPowerUpSpawns().containsKey(position)) {
            throw new IllegalArgumentException(
                "Boss spawn cannot overlap with a Power-Up."
            );
        }

        map.setBossSpawn(position);
    }

    // Mengatur Exit.
    public void setExit(Position position) {

        if (position == null) {
            clearExit();
            return;
        }

        if (position.equals(map.getExit())) {
            return;
        }

        requireFloor(position);
        ensureNoOtherMarker(position, "Exit");

        if (map.getPowerUpSpawns().containsKey(position)) {
            throw new IllegalArgumentException(
                "Exit cannot overlap with a Power-Up."
            );
        }

        clearExit();

        map.setTile(position, new ExitTile(position));
        map.setExit(position);
    }

    // Mengatur Power-Up.
    public void addPowerUp(
            Position position,
            PowerUpType type) {

        requireFloor(position);

        if (isMarkerPosition(position)) {
            throw new IllegalArgumentException(
                "Power-Up cannot overlap with a spawn or exit."
            );
        }

        map.addPowerUpSpawn(position, type);
    }

    public void removePowerUp(Position position) {
        map.removePowerUpSpawn(position);
    }

    // Menghasilkan salinan map untuk validasi dan penyimpanan.
    public GameMap createSnapshot() {
        return copyMap(map);
    }

    // Helper: memastikan posisi berada di dalam map.
    private void requireInside(Position position) {
        if (!map.isInside(position)) {
            throw new IllegalArgumentException(
                "Position outside map: " + position
            );
        }
    }

    // Helper: spawn dan Power-Up harus berada di FloorTile.
    private void requireFloor(Position position) {
        requireInside(position);

        if (!(map.getTile(position) instanceof FloorTile)) {
            throw new IllegalArgumentException(
                "Position must contain a FloorTile: " + position
            );
        }
    }

    // Helper: memastikan tidak ada marker lain di posisi tersebut.
    private void ensureNoOtherMarker(
            Position position,
            String markerType) {

        boolean occupied =
            position.equals(map.getPlayerSpawn())
            || position.equals(map.getBossSpawn())
            || position.equals(map.getExit())
            || map.getEnemySpawns().contains(position);

        if (occupied) {
            throw new IllegalArgumentException(
                markerType + " cannot overlap another marker at "
                + position
            );
        }
    }

    private boolean isMarkerPosition(Position position) {
        return position.equals(map.getPlayerSpawn())
            || position.equals(map.getBossSpawn())
            || position.equals(map.getExit())
            || map.getEnemySpawns().contains(position);
    }

    // Menghapus metadata marker pada posisi yang akan diganti.
    private void clearMarkersAt(Position position) {

        if (position.equals(map.getPlayerSpawn())) {
            map.setPlayerSpawn(null);
        }

        if (position.equals(map.getBossSpawn())) {
            map.setBossSpawn(null);
        }

        if (map.getEnemySpawns().contains(position)) {
            map.removeEnemySpawn(position);
        }

        if (position.equals(map.getExit())) {
            clearExit();
        }
    }

    // Menghapus Exit sekaligus mengembalikan tile menjadi lantai.
    private void clearExit() {
        Position oldExit = map.getExit();

        if (oldExit != null) {
            if (map.getTile(oldExit) instanceof ExitTile) {
                map.setTile(oldExit, new FloorTile(oldExit));
            }

            map.setExit(null);
        }
    }

    // Deep copy GameMap beserta seluruh metadata.
    private GameMap copyMap(GameMap source) {

        GameMap copy = new GameMap(
            source.getWidth(),
            source.getHeight()
        );

        try {
            for (int row = 1; row <= source.getHeight(); row++) {
                for (int col = 1; col <= source.getWidth(); col++) {

                    Position position = new Position(row, col);
                    Tile original = source.getTile(position);

                    if (original == null) {
                        continue;
                    }

                    Tile cloned = TileFactory.fromSymbol(
                        original.getSymbol(),
                        position
                    );

                    copy.setTile(position, cloned);
                }
            }
        } catch (InvalidMapException e) {
            throw new IllegalStateException(
                "Failed to copy map: " + e.getMessage(),
                e
            );
        }

        copy.setPlayerSpawn(source.getPlayerSpawn());

        for (Position enemy : source.getEnemySpawns()) {
            copy.addEnemySpawn(enemy);
        }

        copy.setBossSpawn(source.getBossSpawn());
        copy.setExit(source.getExit());

        for (Map.Entry<Position, PowerUpType> entry
                : source.getPowerUpSpawns().entrySet()) {

            copy.addPowerUpSpawn(
                entry.getKey(),
                entry.getValue()
            );
        }

        copy.connectSwitchesAndGates();

        return copy;
    }
}
