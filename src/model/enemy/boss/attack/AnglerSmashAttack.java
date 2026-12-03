package model.enemy.boss.attack;

import java.util.LinkedHashSet;
import java.util.Set;
import util.Direction;
import util.Position;

public class AnglerSmashAttack implements AttackPattern {
    public static final int PHASE1_RANGE = 3;
    public static final int PHASE2_RANGE = 4;
    public static final double PHASE1_DURATION = 1.0;
    public static final double PHASE2_DURATION = 1.0;

    private static int manhattanDistance(Position a, Position b) {
        return Math.abs(a.row() - b.row()) + Math.abs(a.col() - b.col());
    }

    public static Direction findDirectionToward(Position from, Position to, Direction fallback) {
        if(from == null || to == null || from.equals(to)) {
            return fallback;
        }
        Direction bestDir = fallback;
        int bestDist = manhattanDistance(from, to);
        for(Direction d : Direction.values()) {
            Position candidate = from.translate(d);
            int dist = manhattanDistance(candidate, to);
            if(dist < bestDist) {
                bestDist = dist;
                bestDir = d;
            }
        }
        return bestDir;
    }

    private int getRange(int phase) {
        return (phase >= 2) ? PHASE2_RANGE : PHASE1_RANGE;
    }

    @Override
    public String getName() {
        return "Angler Smash";
    }

    @Override
    public boolean isUsable(AttackContext context) {
        return context != null && computeTargets(context).contains(context.playerPos());
    }

    @Override
    public Set<Position> computeTargets(AttackContext context) {
        Set<Position> targets = new LinkedHashSet<>();
        if(context == null || context.bossPos() == null) {
            return targets;
        }

        Direction smashDir = findDirectionToward(
                context.bossPos(),
                context.playerPos(),
                context.bossDirection());
        if(smashDir == null) {
            return targets;
        }

        int range = getRange(context.phase());
        Position current = context.bossPos();

        // Telusuri satu arah dari Leviathan sampai jarak habis atau serangan terbentur blok.
        for(int step = 0; step < range; step++) {
            current = current.translate(smashDir);
            if(!context.isInBounds(current)) {
                break;
            }
            if(context.blocksAttack() != null && context.blocksAttack().test(current)) {
                break;
            }
            targets.add(current);
        }
        return targets;
    }

    @Override
    public double getDuration(int phase) {
        return (phase >= 2) ? PHASE2_DURATION : PHASE1_DURATION;
    }

    @Override
    public boolean makeBossVulnerable() {
        return false;
    }
}
