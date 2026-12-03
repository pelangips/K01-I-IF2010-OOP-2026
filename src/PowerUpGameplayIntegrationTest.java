
import core.GameManager;
import core.GameWorld;
import model.entity.Player;
import util.Direction;

public class PowerUpGameplayIntegrationTest {

    public static void main(String[] args) throws Exception {

        GameManager manager = GameManager.getInstance();

        try {
            manager.startGame("config/powerup_test.txt");

            GameWorld world = manager.getWorld();
            Player player = world.getPlayer();

            // Kondisi awal
            check(player.getBombCapacity() == 1,
                "Initial bomb capacity must be 1.");

            check(player.getBlastRange() == 1,
                "Initial blast range must be 1.");

            check(player.getLives() == 3,
                "Initial lives must be 3.");

            // 1. Bomb Up: (2,2) -> (2,3)
            move(world, Direction.RIGHT);

            check(player.getBombCapacity() == 2,
                "Bomb Up was not collected.");

            System.out.println("[PASS] Bomb Up collected in GameWorld.");

            // 2. Fire Up: (2,3) -> (2,4)
            move(world, Direction.RIGHT);

            check(player.getBlastRange() == 2,
                "Fire Up was not collected.");

            System.out.println("[PASS] Fire Up collected in GameWorld.");

            // Menuju Speed Up: (3,8)
            move(world, Direction.RIGHT); // (2,5)
            move(world, Direction.RIGHT); // (2,6) Water
            move(world, Direction.RIGHT); // (2,7)
            move(world, Direction.RIGHT); // (2,8)
            move(world, Direction.DOWN);  // (3,8)

            check(Math.abs(player.getSpeed() - 6.0) < 0.0001,
                "Speed Up was not collected.");

            System.out.println("[PASS] Speed Up collected in GameWorld.");

            // Kembali ke jalur Remote Detonator.
            move(world, Direction.UP);    // (2,8)
            move(world, Direction.LEFT);  // (2,7)
            move(world, Direction.LEFT);  // (2,6)
            move(world, Direction.LEFT);  // (2,5)
            move(world, Direction.LEFT);  // (2,4)
            move(world, Direction.LEFT);  // (2,3)
            move(world, Direction.LEFT);  // (2,2)
            move(world, Direction.DOWN);  // (3,2)
            move(world, Direction.DOWN);  // (4,2)

            check(player.isRemoteUnlocked(),
                "Remote Detonator was not collected.");

            System.out.println(
                "[PASS] Remote Detonator collected in GameWorld."
            );

            // 5. Heart: (4,2) -> (4,3)
            move(world, Direction.RIGHT);

            check(player.getLives() == 4,
                "Heart was not collected.");

            System.out.println("[PASS] Heart collected in GameWorld.");

            System.out.println();
            System.out.println(
                "ALL GAMEPLAY INTEGRATION TESTS PASSED!"
            );

        } finally {
            manager.backToMenu();
        }
    }

    private static void move(
            GameWorld world,
            Direction direction) throws InterruptedException {

        long deadline = System.currentTimeMillis() + 3000;

        while (System.currentTimeMillis() < deadline) {

            if (world.movePlayer(direction)) {
                return;
            }

            // Tunggu cooldown Player selesai.
            Thread.sleep(20);
        }

        throw new AssertionError(
            "Could not move Player in direction: " + direction
        );
    }

    private static void check(
            boolean condition,
            String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
