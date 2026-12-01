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

    protected NormalEnemy(Position position, double speed, List<Position> patrolRoute ) {
        super(position, speed, DEFAULT_HEALTH, DEFAULT_SCORE);
        if(patrolRoute == null || patrolRoute.isEmpty()) {
            throw new IllegalArgumentException("Patrol Route tidak boleh kosong");
        }
        this.patrolRoute = List.copyOf(patrolRoute);
        this.routeIndex = 0;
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

    protected void advanceRouteIndex() {
        routeIndex = (routeIndex + 1) % patrolRoute.size();
    }

    public List<Position> getPatrolRoute() {
        return Collections.unmodifiableList(patrolRoute);
    }

    @Override 
    public char getSymbol() {
        return 'E';
    }

    public boolean moveAlongRoute(Predicate<Position> canEnter) {
        if (!isAlive() || patrolRoute.size() <= 1) {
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

        boolean moved = tryMove(stepDir, canEnter);
        if(moved && position.equals(target)) {
            advanceRouteIndex();
        }
        return moved;
    }
}
