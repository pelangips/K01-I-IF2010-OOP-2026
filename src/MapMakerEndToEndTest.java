
import core.GameManager;
import core.GameWorld;
import core.WorldSnapshot;

import model.map.GameMap;
import model.map.MapEditor;
import model.map.MapLoader;
import model.map.MapSaver;
import model.map.MapValidator;

import model.powerup.PowerUpType;
import util.Position;

public class MapMakerEndToEndTest {

    private static final String OUTPUT =
        "config/mapmaker_e2e.txt";

    public static void main(String[] args) throws Exception {

        MapLoader loader = new MapLoader();
        MapValidator validator = new MapValidator();
        MapSaver saver = new MapSaver();

        // 1. Load existing map.
        GameMap original = loader.load(
            "config/blue_resort.txt"
        );

        // 2. Open it using MapEditor.
        MapEditor editor = new MapEditor(original);

        // 3. Add five Power-Ups.
        editor.addPowerUp(
            new Position(2, 3),
            PowerUpType.BOMB_UP
        );

        editor.addPowerUp(
            new Position(2, 4),
            PowerUpType.FIRE_UP
        );

        editor.addPowerUp(
            new Position(3, 8),
            PowerUpType.SPEED_UP
        );

        editor.addPowerUp(
            new Position(4, 2),
            PowerUpType.REMOTE_DETONATOR
        );

        editor.addPowerUp(
            new Position(4, 3),
            PowerUpType.HEART
        );

        System.out.println(
            "[1] MapEditor modification successful."
        );

        // 4. Create independent snapshot.
        GameMap editedMap = editor.createSnapshot();

        // Original map should remain unchanged.
        if (!original.getPowerUpSpawns().isEmpty()) {
            throw new AssertionError(
                "Original map was modified by MapEditor."
            );
        }

        System.out.println(
            "[2] Snapshot created successfully."
        );

        // 5. Validate edited map.
        validator.validate(editedMap);

        System.out.println(
            "[3] Map validation successful."
        );

        // 6. Save map.
        saver.save(editedMap, OUTPUT);

        System.out.println(
            "[4] Map saved successfully."
        );

        // 7. Load saved map.
        GameMap loadedMap = loader.load(OUTPUT);

        if (!editedMap.getPowerUpSpawns().equals(
                loadedMap.getPowerUpSpawns())) {

            throw new AssertionError(
                "Power-Up metadata mismatch after reload."
            );
        }

        validator.validate(loadedMap);

        System.out.println(
            "[5] Save-Load round trip successful."
        );

        // 8. Start actual game.
        GameManager manager = GameManager.getInstance();

        try {

            manager.startGame(OUTPUT);

            GameWorld world = manager.getWorld();

            WorldSnapshot snapshot = world.snapshot();

            char[][] symbols = snapshot.mapSymbols();

            // Runtime Power-Up symbols.
            check(symbols, 2, 3, 'b');
            check(symbols, 2, 4, 'f');
            check(symbols, 3, 8, 's');
            check(symbols, 4, 2, 'd');
            check(symbols, 4, 3, 'h');

            System.out.println(
                "[6] GameWorld loaded all custom Power-Ups."
            );

        } finally {
            manager.backToMenu();
        }

        System.out.println();
        System.out.println(
            "=================================="
        );
        System.out.println(
            "MAP MAKER END-TO-END TEST PASSED!"
        );
        System.out.println(
            "=================================="
        );
    }

    private static void check(
            char[][] symbols,
            int row,
            int col,
            char expected) {

        char actual = symbols[row - 1][col - 1];

        if (actual != expected) {
            throw new AssertionError(
                "Expected '" + expected
                + "' at (" + row + ", " + col
                + "), found '" + actual + "'."
            );
        }
    }
}
