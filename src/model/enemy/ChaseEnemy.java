package model.enemy;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import util.Direction;
import util.Position;

public class ChaseEnemy extends NormalEnemy {
    public static final int DEFAULT_DETECTION_RANGE = 3;

    private EnemyMode mode;
    private final int detectionRange;

    public ChaseEnemy(Position position, double speed, List<Position> patrolRoute) {
        this(position, speed, patrolRoute, DEFAULT_DETECTION_RANGE);
    }

    public ChaseEnemy(Position position, double speed, List<Position> patrolRoute, int detectionRange) {
        super(position, speed, patrolRoute);
        if (detectionRange < 0) {
            throw new IllegalArgumentException("Detection Range tidak boleh negatif");
        }
        this.mode = EnemyMode.PATROL;
        this.detectionRange = detectionRange;
    }

    private boolean detects(Position playerPos) {
        return playerPos != null && position.manhattan(playerPos) <= detectionRange;
    }

    public Position getPathTarget(Position playerPos, double elapsedSeconds) {
        if (!isAlive() || moveCooldown > elapsedSeconds) {
            return null;
        }
        if (detects(playerPos)) {
            return playerPos;
        }
        // Cari jalan kembali jika player keluar dari radius deteksi saat musuh berada di luar rute.
        Position target = getCurrentPatrolTarget();
        boolean nearRoute = position.equals(target) || findAdjacentDirection(position, target) != null;
        return nearRoute ? null : target;
    }

    public void updateMode (Position playerPos) {
        mode = detects(playerPos) ? EnemyMode.CHASE : EnemyMode.PATROL;
    }

    public void act (Position playerPos, Predicate<Position> canEnter) {
        act(playerPos, canEnter, (from, to) -> Pathfinder.nextStep(from, to, canEnter));
    }

    public void act(Position playerPos, Predicate<Position> canEnter,
            BiFunction<Position, Position, Optional<Position>> nextStep) {
        if (!isAlive()) {
            return;
        }
        updateMode(playerPos);
        Position target = getPathTarget(playerPos, 0);
        if (target == null) {
            moveAlongRoute(canEnter);
            return;
        }
        nextStep.apply(position, target).ifPresent(step -> {
            Direction direction = findAdjacentDirection(position, step);
            if (direction != null) {
                tryMove(direction, canEnter);
            }
        });
    }

    public EnemyMode getMode() {
        return mode;
    }

    public int getDetectionRange() {
        return detectionRange;
    }

}
