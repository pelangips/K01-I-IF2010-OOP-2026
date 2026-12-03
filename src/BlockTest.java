import model.block.Block;
import model.block.DestructibleBlock;
import model.block.IndestructibleBlock;
import model.block.ReinforcedBlock;
import model.bomb.Explosion;
import model.bomb.NormalBomb;
import model.bomb.PumpedBomb;
import model.entity.Player;
import util.Position;

public class BlockTest {

    public static void main(String[] args) {

        Position position = new Position(3, 3);
        Player player = new Player(new Position(2, 2));

        NormalBomb normalBomb =
            new NormalBomb(position, player, 1);

        PumpedBomb pumpedBomb =
            new PumpedBomb(position, player, 1);

        Explosion normalExplosion = new Explosion(normalBomb);
        Explosion pumpedExplosion = new Explosion(pumpedBomb);

        System.out.println("=== BLOCK TESTING ===");

        // Test 1: Indestructible Block
        Block indestructible =
            new IndestructibleBlock(position);

        boolean result1 =
            indestructible.onExplosionHit(normalExplosion);

        check(
            "Indestructible survives normal explosion",
            !result1 && indestructible.isActive()
                && !indestructible.isWalkable()
        );

        check(
            "Indestructible survives pumped explosion",
            !indestructible.onExplosionHit(pumpedExplosion)
                && indestructible.isActive()
        );

        // Test 2: Destructible Block
        Block destructible =
            new DestructibleBlock(position);

        boolean result2 =
            destructible.onExplosionHit(normalExplosion);

        check(
            "Destructible destroyed by normal explosion",
            result2 && !destructible.isActive()
                && destructible.isWalkable()
        );

        // Test 3: Reinforced Block + Normal Bomb
        Block reinforcedNormal =
            new ReinforcedBlock(position);

        boolean result3 =
            reinforcedNormal.onExplosionHit(normalExplosion);

        check(
            "Reinforced survives normal explosion",
            !result3 && reinforcedNormal.isActive()
        );

        // Test 4: Reinforced Block + Pumped Bomb
        Block reinforcedPumped =
            new ReinforcedBlock(position);

        boolean result4 =
            reinforcedPumped.onExplosionHit(pumpedExplosion);

        check(
            "Reinforced destroyed by pumped explosion",
            result4 && !reinforcedPumped.isActive()
                && reinforcedPumped.isWalkable()
        );

        System.out.println("\nBlock testing completed.");
    }

    private static void check(String description, boolean result) {

        if (result) {
            System.out.println("[PASS] " + description);
        } else {
            System.out.println("[FAIL] " + description);
        }
    }
}
