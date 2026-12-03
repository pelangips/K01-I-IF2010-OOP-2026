package model.enemy.boss;

import java.util.Collections;
import java.util.Set;
import model.enemy.boss.attack.AttackPattern;
import util.Direction;
import util.Position;

public class AttackInstance {
    private final AttackPattern pattern;
    private final Set<Position> targets;
    private final Set<Position> warningTiles;
    private final Direction direction; 
    private double remaining;
    private boolean playerAlreadyHit;

    public AttackInstance(AttackPattern pattern, Set<Position> targets, Direction direction, double duration) {
        this(pattern, targets, targets, direction, duration);
    }

    public AttackInstance(AttackPattern pattern, Set<Position> targets, Set<Position> warningTiles,
                          Direction direction, double duration) {
        if(pattern == null) {
            throw new IllegalArgumentException("AttackPattern tidak boleh null");
        }
        if(duration <= 0) {
            throw new IllegalArgumentException("Durasi serangan harus lebih dari 0");
        }
        this.pattern = pattern;
        // Salin tile target dan peringatan saat serangan disiapkan agar keduanya tetap terkunci.
        this.targets = (targets == null) ? Set.of() : Set.copyOf(targets);
        this.warningTiles = (warningTiles == null) ? Set.of() : Set.copyOf(warningTiles);
        this.direction = direction;
        this.remaining = duration;
        this.playerAlreadyHit = false;
    }

    public void tick(double deltaTime) {
        if (remaining > 0) {
            remaining = Math.max(0, remaining - deltaTime);
        }
    }

    public boolean isFinished() {
        return remaining <= 0;
    }

    public boolean isHit(Position pos) {
        return pos != null && targets.contains(pos);
    }

    public void markPlayerHit() {
        playerAlreadyHit = true;
    }

    public boolean hasHitPlayer() {
        return playerAlreadyHit;
    }

    public AttackPattern getPattern() {
        return pattern;
    }

    public Set<Position> getTargets() {
        return Collections.unmodifiableSet(targets);
    }

    public Set<Position> getWarningTiles() {
        return warningTiles;
    }

    public Direction getDirection() {
        return direction;
    }

    public double getRemaining() {
        return remaining;
    }
}
