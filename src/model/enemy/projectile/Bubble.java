package model.enemy.projectile;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;

import util.Direction;
import util.Position;

public class Bubble extends Projectile {
    public static final double DEFAULT_SPEED = 6.0;
    public static final double DEFAULT_DURATION = 0.75;
    public static final int DEFAULT_DAMAGE = 1;

    private final Position targetPosition;
    private boolean reachedTarget;

    public Bubble(Position startPosition, Position targetPosition) {
        this(startPosition, targetPosition, DEFAULT_SPEED, DEFAULT_DURATION);
    }

    public Bubble(Position startPosition, Position targetPosition, double speed, double duration) {
        super(startPosition, findDirectionToward(startPosition, targetPosition), speed, duration, DEFAULT_DAMAGE);
        if(targetPosition == null) {
            throw new IllegalArgumentException("Target Bubble tidak boleh null");
        }
        this.targetPosition = targetPosition;
        this.reachedTarget = startPosition.equals(targetPosition);
    }

    private static int manhattanDistance(Position a, Position b) {
        return Math.abs(a.row() - b.row()) + Math.abs(a.col() - b.col());
    }

    private static Direction findDirectionToward(Position from, Position to) {
        if(from == null || to == null || from.equals(to)) {
            return null;
        }
        Direction bestDir = null;
        int bestDist = manhattanDistance(from, to);
        for (Direction d : Direction.values()) {
            Position candidate = from.translate(d);
            int dist = manhattanDistance(candidate, to);
            if(dist < bestDist) {
                bestDist = dist;
                bestDir = d;
            }
        }
        return bestDir;
    }

    @Override 
    protected Position computeNexPosition() {
        if(reachedTarget) {
            return null;
        }
        Direction nextDir = findDirectionToward(position, targetPosition);
        if(nextDir == null) {
            return null;
        }
        this.direction = nextDir;
        return position.translate(nextDir);
    }

    @Override 
    protected void onMoved() {
        if(position.equals(targetPosition)) {
            reachedTarget = true;
        }
    }

    public Position getTargetPosition() {
        return targetPosition;
    }

    // Hitung lintasan peringatan dengan aturan gerak yang sama tanpa memindahkan gelembung.
    public Set<Position> previewPath(Predicate<Position> blocksMovement) {
        Set<Position> tiles = new LinkedHashSet<>();
        Position tile = position;
        for (int step = 1; step / speed < remainingDuration && !tile.equals(targetPosition); step++) {
            tile = tile.translate(findDirectionToward(tile, targetPosition));
            if (blocksMovement != null && blocksMovement.test(tile)) {
                break;
            }
            tiles.add(tile);
        }
        return tiles;
    }

    @Override 
    public char getSymbol() {
        return 'U';
    }
}
