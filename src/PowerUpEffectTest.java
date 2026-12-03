
import model.entity.Player;
import model.powerup.PowerUp;
import model.powerup.PowerUpType;
import util.Position;

public class PowerUpEffectTest {

    public static void main(String[] args) {

        testBombUp();
        testFireUp();
        testSpeedUp();
        testRemoteDetonator();
        testHeart();

        System.out.println();
        System.out.println("==============================");
        System.out.println("ALL POWER-UP TESTS PASSED!");
        System.out.println("==============================");
    }

    private static void testBombUp() {

        Player player = new Player(new Position(2, 2));

        PowerUp powerUp = new PowerUp(
            new Position(2, 3),
            PowerUpType.BOMB_UP
        );

        powerUp.applyTo(player);

        assertEquals(2, player.getBombCapacity(),
            "Bomb Up should increase capacity.");

        assertFalse(powerUp.isActive(),
            "Collected Power-Up should deactivate.");

        // Tidak boleh memberikan efek dua kali.
        powerUp.applyTo(player);

        assertEquals(2, player.getBombCapacity(),
            "Bomb Up must not be applied twice.");

        // Uji batas maksimum.
        for (int i = 0; i < 10; i++) {
            player.applyPowerUp(PowerUpType.BOMB_UP);
        }

        assertEquals(Player.MAX_BOMB_CAPACITY,
            player.getBombCapacity(),
            "Bomb capacity exceeded maximum.");

        System.out.println("[PASS] Bomb Up");
    }

    private static void testFireUp() {

        Player player = new Player(new Position(2, 2));

        PowerUp powerUp = new PowerUp(
            new Position(2, 3),
            PowerUpType.FIRE_UP
        );

        powerUp.applyTo(player);

        assertEquals(2, player.getBlastRange(),
            "Fire Up should increase blast range.");

        for (int i = 0; i < 10; i++) {
            player.applyPowerUp(PowerUpType.FIRE_UP);
        }

        assertEquals(Player.MAX_BLAST_RANGE,
            player.getBlastRange(),
            "Blast range exceeded maximum.");

        System.out.println("[PASS] Fire Up");
    }

    private static void testSpeedUp() {

        Player player = new Player(new Position(2, 2));

        PowerUp powerUp = new PowerUp(
            new Position(2, 3),
            PowerUpType.SPEED_UP
        );

        powerUp.applyTo(player);

        assertDoubleEquals(6.0, player.getSpeed(),
            "Speed Up should increase speed from 4 to 6.");

        for (int i = 0; i < 10; i++) {
            player.applyPowerUp(PowerUpType.SPEED_UP);
        }

        assertDoubleEquals(8.0, player.getSpeed(),
            "Speed exceeded maximum bonus.");

        System.out.println("[PASS] Speed Up");
    }

    private static void testRemoteDetonator() {

        Player player = new Player(new Position(2, 2));

        assertFalse(player.isRemoteUnlocked(),
            "Remote should initially be locked.");

        PowerUp powerUp = new PowerUp(
            new Position(2, 3),
            PowerUpType.REMOTE_DETONATOR
        );

        powerUp.applyTo(player);

        assertTrue(player.isRemoteUnlocked(),
            "Remote Detonator should unlock remote bombs.");

        System.out.println("[PASS] Remote Detonator");
    }

    private static void testHeart() {

        Player player = new Player(new Position(2, 2));

        PowerUp powerUp = new PowerUp(
            new Position(2, 3),
            PowerUpType.HEART
        );

        powerUp.applyTo(player);

        assertEquals(4, player.getLives(),
            "Heart should increase lives.");

        for (int i = 0; i < 10; i++) {
            player.applyPowerUp(PowerUpType.HEART);
        }

        assertEquals(Player.MAX_LIVES, player.getLives(),
            "Lives exceeded maximum.");

        System.out.println("[PASS] Heart");
    }

    private static void assertEquals(
            int expected,
            int actual,
            String message) {

        if (expected != actual) {
            throw new AssertionError(
                message + " Expected: " + expected
                + ", Actual: " + actual
            );
        }
    }

    private static void assertDoubleEquals(
            double expected,
            double actual,
            String message) {

        if (Math.abs(expected - actual) > 0.0001) {
            throw new AssertionError(
                message + " Expected: " + expected
                + ", Actual: " + actual
            );
        }
    }

    private static void assertTrue(
            boolean condition,
            String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertFalse(
            boolean condition,
            String message) {

        if (condition) {
            throw new AssertionError(message);
        }
    }
}
