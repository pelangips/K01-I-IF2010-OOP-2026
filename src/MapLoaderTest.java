import exception.InvalidMapException;
import model.map.GameMap;
import model.map.MapLoader;
import model.map.MapValidator;

public class MapLoaderTest {

    public static void main(String[] args)
            throws InvalidMapException {

        MapLoader loader = new MapLoader();
        MapValidator validator = new MapValidator();

        // Step 1: Load map
        GameMap map = loader.load("config/blue_resort.txt");

        System.out.println("=== MAP LOADING ===");
        System.out.println("Map loaded successfully!");

        System.out.println("Width: " + map.getWidth());
        System.out.println("Height: " + map.getHeight());

        System.out.println("Player: " + map.getPlayerSpawn());
        System.out.println("Enemies: " + map.getEnemySpawns().size());
        System.out.println("Boss: " + map.getBossSpawn());
        System.out.println("Exit: " + map.getExit());

        System.out.println("Gates: " + map.getGates().size());
        System.out.println("Switches: " + map.getSwitches().size());

        // Step 2: Validate map
        System.out.println("\n=== MAP VALIDATION ===");

        validator.validate(map);

        System.out.println("Map validation successful!");
        System.out.println("All map requirements passed.");
    }
}
