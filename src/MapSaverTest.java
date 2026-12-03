import model.map.GameMap;
import model.map.MapLoader;
import model.map.MapSaver;

public class MapSaverTest {

    public static void main(String[] args) throws Exception {

        MapLoader loader = new MapLoader();

        GameMap map = loader.load(
            "config/blue_resort.txt"
        );

        MapSaver saver = new MapSaver();

        saver.save(
            map,
            "config/blue_resort_copy.txt"
        );

        System.out.println("Map saved successfully!");
    }
}
