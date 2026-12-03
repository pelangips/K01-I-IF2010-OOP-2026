package model.enemy;

import java.util.List;
import java.util.Optional;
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

    private boolean moveTowards(Position target, Predicate<Position> canEnter) {
        Optional<Position> nextStep = Pathfinder.nextStep(position, target, canEnter);
        if(nextStep.isEmpty()) {
            return false;
        }

        Direction dir = findAdjacentDirection(position, nextStep.get());
        if (dir == null) {
            return false;
        }
        return tryMove(dir, canEnter);
    }

    // Cari jalan kembali jika player keluar dari radius deteksi saat musuh berada di luar rute.
    private void returnOrPatrol (Predicate<Position> canEnter) {
        Position target = getCurrentPatrolTarget();
        boolean nearRoute = position.equals(target) || findAdjacentDirection(position, target) != null;
        
        if(nearRoute) {
            moveAlongRoute(canEnter);
        } else {
            moveTowards(target, canEnter);
        }
    }

    public void updateMode (Position playerPos) {
        if (playerPos == null) {
            mode = EnemyMode.PATROL;
            return;
        }
        int distance = position.manhattan(playerPos);
        if (distance <= detectionRange) {
            mode = EnemyMode.CHASE;
        } else {
            mode = EnemyMode.PATROL;
        }
    }

    public void act (Position playerPos, Predicate<Position> canEnter) {
        if(!isAlive()) {
            return;
        }
        updateMode(playerPos);
        
        if(moveCooldown > 0) {
            return;
        }
        
        if(mode == EnemyMode.CHASE && playerPos != null) {
            moveTowards(playerPos, canEnter);
        } else {
            returnOrPatrol(canEnter);
        }
    }

    public EnemyMode getMode() {
        return mode;
    }

    public int getDetectionRange() {
        return detectionRange;
    }

}
