
import core.GameManager;
import core.GameWorld;
import core.WorldSnapshot;
import util.Direction;

public class MapMakerIntegrationTest {

    public static void main(String[] args) throws Exception {

        GameManager manager = GameManager.getInstance();

        try {
            // Start game menggunakan map hasil Map Maker.
            manager.startGame("config/powerup_test.txt");

            GameWorld world = manager.getWorld();

            // Ambil kondisi map saat permainan dimulai.
            WorldSnapshot snapshot = world.snapshot();
            char[][] symbols = snapshot.mapSymbols();

            // Periksa semua Power-Up.
            check(symbols, 2, 3, 'b', "Bomb Up");
            check(symbols, 2, 4, 'f', "Fire Up");
            check(symbols, 3, 8, 's', "Speed Up");
            check(symbols, 4, 2, 'd', "Remote Detonator");
            check(symbols, 4, 3, 'h', "Heart");

            System.out.println(
                "All Power-Ups loaded into GameWorld!"
            );

            // Player berjalan ke Bomb Up.
            boolean moved = world.movePlayer(Direction.RIGHT);

            if (!moved) {
                throw new AssertionError(
                    "Player failed to move to Bomb Up."
                );
            }

            if (world.getPlayer().getBombCapacity() != 2) {
                throw new AssertionError(
                    "Bomb Up was not applied to Player."
                );
            }

            System.out.println(
                "Bomb Up successfully applied to Player!"
            );

            System.out.println(
                "Map Maker integration successful!"
            );

        } finally {
            manager.backToMenu();
        }
    }

    private static void check(
            char[][] symbols,
            int row,
            int col,
            char expected,
            String name) {

        char actual = symbols[row - 1][col - 1];

        if (actual != expected) {
            throw new AssertionError(
                name + " missing at (" + row + ", " + col
                + "). Expected " + expected
                + ", found " + actual
            );
        }

        System.out.println(
            name + " loaded successfully."
        );
    }
}
