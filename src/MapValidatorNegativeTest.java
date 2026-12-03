
import exception.InvalidMapException;
import model.map.GameMap;
import model.map.MapLoader;
import model.map.MapValidator;
import util.Position;

public class MapValidatorNegativeTest {

    private static final MapValidator validator =
        new MapValidator();

    private static final MapLoader loader =
        new MapLoader();

    public static void main(String[] args) throws Exception {

        // 1. Null map
        expectInvalid("Null map", null);

        // 2. Incorrect dimensions
        expectInvalid(
            "Incorrect dimensions",
            new GameMap(13, 10)
        );

        // 3. Missing tiles
        expectInvalid(
            "Missing tiles",
            new GameMap(14, 10)
        );

        // 4. Missing player spawn
        GameMap missingPlayer = loadValidMap();
        missingPlayer.setPlayerSpawn(null);
        expectInvalid("Missing player spawn", missingPlayer);

        // 5. Incorrect enemy count
        GameMap extraEnemy = loadValidMap();
        extraEnemy.addEnemySpawn(new Position(2, 2));
        expectInvalid("Incorrect enemy count", extraEnemy);

        // 6. Overlapping spawn positions
        GameMap overlapping = loadValidMap();
        overlapping.setBossSpawn(
            overlapping.getPlayerSpawn()
        );
        expectInvalid("Overlapping spawns", overlapping);

        // 7. Boss spawn on an indestructible wall
        GameMap blockedSpawn = loadValidMap();
        blockedSpawn.setBossSpawn(new Position(1, 1));
        expectInvalid("Boss spawn on wall", blockedSpawn);

        // 8. Sanity check: valid map must still pass
        GameMap valid = loadValidMap();
        validator.validate(valid);

        System.out.println();
        System.out.println(
            "ALL NEGATIVE TESTS PASSED!"
        );
    }

    private static GameMap loadValidMap() throws Exception {
        return loader.load("config/blue_resort.txt");
    }

    private static void expectInvalid(
            String testName,
            GameMap map) {

        try {
            validator.validate(map);

            throw new AssertionError(
                testName + " was incorrectly accepted!"
            );

        } catch (InvalidMapException expected) {

            System.out.println(
                "[PASS] " + testName
                + " rejected: " + expected.getMessage()
            );
        }
    }
}
