package model.powerup;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import util.Position;

// nentuin power-up yg muncul pas destructible block hancur
public class PowerUpSpawner {
    public static final double DROP_CHANCE = 0.3;

    private final Random random;
    private final Map<Position, PowerUpType> guaranteedDrops = new HashMap<>();

    public PowerUpSpawner() {
        this(new Random());
    }

    public PowerUpSpawner(Random random) {
        this.random = random;
    }

    public void addGuaranteedDrop(Position blockPosition, PowerUpType type) {
        guaranteedDrops.put(blockPosition, type);
    }

    // dipanggil pas block di posisi p hancur
    public Optional<PowerUp> rollDrop(Position p) {
        PowerUpType guaranteed = guaranteedDrops.remove(p);
        if (guaranteed != null) return Optional.of(new PowerUp(p, guaranteed));
        if (random.nextDouble() < DROP_CHANCE) {
            PowerUpType[] types = PowerUpType.values();
            return Optional.of(new PowerUp(p, types[random.nextInt(types.length)]));
        }
        return Optional.empty();
    }

    public boolean hasGuaranteedDrop(Position p) {
        return guaranteedDrops.containsKey(p);
    }
}