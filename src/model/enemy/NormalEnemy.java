package model.enemy;

import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import util.Direction;
import util.Position;

public abstract class NormalEnemy extends Enemy {
    public static final int DEFAULT_HEALTH = 1;
    public static final int DEFAULT_SCORE = 100;
    protected final List<Position> patrolRoute;
    protected int routeIndex;
    protected int routeStep;

    protected NormalEnemy(Position position, double speed, List<Position> patrolRoute ) {
        super(position, speed, DEFAULT_HEALTH, DEFAULT_SCORE);
        if(patrolRoute == null || patrolRoute.isEmpty()) {
            throw new IllegalArgumentException("Patrol Route tidak boleh kosong");
        }
        this.patrolRoute = List.copyOf(patrolRoute);
        this.routeIndex = 0;
        this.routeStep = 1;
    }

    protected Direction findAdjacentDirection(Position from, Position to) {
        for (Direction d : Direction.values()) {
            if (from.translate(d).equals(to)) {
                return d;
            }
        }
        return null;
    }

    protected Position getCurrentPatrolTarget() {
        return patrolRoute.get(routeIndex);
    }

    // Ulangi rute jika ujungnya terhubung. Kalau buntu, balik arah supaya langkah tetap bersebelahan.
    private int computeNextIndex(int fromIndex) {
        int size = patrolRoute.size();
        int candidate = fromIndex + routeStep;

        if (candidate >= 0 && candidate < size) {
            return candidate;
        }

        int wrapped = (candidate + size) % size;
        if(findAdjacentDirection(patrolRoute.get(fromIndex), patrolRoute.get(wrapped)) != null) {
            return wrapped;
        }

        routeStep = -routeStep;
        return fromIndex + routeStep;
    }

    protected void advanceRouteIndex() {
        routeIndex = computeNextIndex(routeIndex);
    }

    protected boolean reverseRoute() {
        int currentPosIdx = patrolRoute.indexOf(position);
        if (currentPosIdx == -1) {
            return false;
        }
        routeStep = -routeStep;
        routeIndex = computeNextIndex(currentPosIdx);
        return true;
    }

    public List<Position> getPatrolRoute() {
        return Collections.unmodifiableList(patrolRoute);
    }

    @Override 
    public char getSymbol() {
        return 'E';
    }

    public boolean moveAlongRoute(Predicate<Position> canEnter) {
        if (!isAlive() || patrolRoute.size() <= 1 || moveCooldown > 0) {
            return false;
        }

        if (position.equals(getCurrentPatrolTarget())) {
            advanceRouteIndex();
        }

        Position target = getCurrentPatrolTarget();
        Direction stepDir = findAdjacentDirection (position, target);
        if (stepDir == null) {
            return false;
        }

        if(!canEnter.test(target)) {
            if(!reverseRoute()) {
                return false;
            }
            target = getCurrentPatrolTarget();
            stepDir = findAdjacentDirection(position, target);
            if(stepDir == null) {
                return false;
            }
        }

        boolean moved = tryMove(stepDir, canEnter);
        if(moved && position.equals(target)) {
            advanceRouteIndex();
        }
        return moved;
    }
}
