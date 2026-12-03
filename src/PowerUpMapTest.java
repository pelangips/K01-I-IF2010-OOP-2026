
import model.map.GameMap;
import model.map.MapLoader;
import model.map.MapSaver;
import model.map.MapValidator;
import model.powerup.PowerUpType;
import model.map.MapValidator;
import util.Position;

public class PowerUpMapTest {

    public static void main(String[] args) throws Exception {

        MapLoader loader = new MapLoader();

        // Load original map.
        GameMap map = loader.load(
            "config/blue_resort.txt"
        );

        // Bomb Up
map.addPowerUpSpawn(
    new Position(2, 3),
    PowerUpType.BOMB_UP
);

// Fire Up
map.addPowerUpSpawn(
    new Position(2, 4),
    PowerUpType.FIRE_UP
);

// Speed Up
map.addPowerUpSpawn(
    new Position(3, 8),
    PowerUpType.SPEED_UP
);

// Remote Detonator
map.addPowerUpSpawn(
    new Position(4, 2),
    PowerUpType.REMOTE_DETONATOR
);

// Heart
map.addPowerUpSpawn(
    new Position(4, 3),
    PowerUpType.HEART
);

        // Save.
        MapSaver saver = new MapSaver();

        saver.save(
            map,
            "config/powerup_test.txt"
        );

        // Load again.
        GameMap loaded = loader.load(
            "config/powerup_test.txt"
        );

        // Verify.
        System.out.println(
            "Power-Up count: "
            + loaded.getPowerUpSpawns().size()
        );

        System.out.println(
            "Power-Up data: "
            + loaded.getPowerUpSpawns()
        );

        if (!map.getPowerUpSpawns().equals(
                loaded.getPowerUpSpawns())) {

            throw new AssertionError(
                "Power-Up metadata does not match!"
            );
        }

        MapValidator validator = new MapValidator();

validator.validate(loaded);

System.out.println("Map validation successful!");

        System.out.println(
            "Save-Load test successful!"
        );
    }
}
