import model.entity.Player;
import model.map.GameMap;
import model.tile.FloorTile;
import model.tile.WaterTile;
import util.Position;

public class WaterTileTest {

    public static void main(String[] args) {

        Position spawn = new Position(2, 2);

        Player player = new Player(spawn);
        GameMap map = new GameMap(14, 10);

        WaterTile water = new WaterTile(new Position(2, 3));
        FloorTile floor = new FloorTile(new Position(2, 2));

        System.out.println("=== WATER TILE TEST ===");

        System.out.println("Initial speed: " + player.getSpeed());

        water.onEnter(player, map);

        System.out.println("Speed on water: " + player.getSpeed());

        if (player.getSpeed() == 2.0) {
            System.out.println("PASS: Water reduces speed by 50%.");
        } else {
            System.out.println("FAIL: Incorrect water speed.");
        }

        floor.onEnter(player, map);

        System.out.println("Speed on floor: " + player.getSpeed());

        if (player.getSpeed() == 4.0) {
            System.out.println("PASS: Normal speed restored.");
        } else {
            System.out.println("FAIL: Normal speed not restored.");
        }
    }
}
