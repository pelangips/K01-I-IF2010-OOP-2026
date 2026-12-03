package model.enemy.boss.attack;

import java.util.LinkedHashSet;
import java.util.Set;
import util.Position;

public class TailSplashAttack implements AttackPattern {
    public static final int PHASE1_RADIUS = 1;
    public static final int PHASE2_RADIUS = PHASE1_RADIUS;
    public static final double PHASE1_DURATION = 1.0;
    public static final double PHASE2_DURATION = 0.5;

    private int getRadius(int phase) {
        return (phase >= 2) ? PHASE2_RADIUS : PHASE1_RADIUS;
    }

    @Override
    public String getName() {
        return "Tail Splash";
    }

    @Override
    public boolean isUsable(AttackContext context) {
        return context != null && context.bossPos() != null;
    }

    @Override
    public Set<Position> computeTargets(AttackContext context) {
        Set<Position> targets = new LinkedHashSet<>();
        if(context == null || context.bossPos() == null) {
            return targets;
        }

        Position bossPos = context.bossPos();
        int radius = getRadius(context.phase());

        for(int dr = -radius; dr <= radius; dr++) {
            for(int dc = -radius; dc <= radius; dc++) {
                if(dr == 0 && dc == 0) {
                    continue;
                }
                Position candidate = new Position(bossPos.row() + dr, bossPos.col() + dc);
                if(!context.isInBounds(candidate)) {
                    continue;
                }
                if(context.blocksAttack() != null && context.blocksAttack().test(candidate)) {
                    continue;
                }
                targets.add(candidate);
            }
        }
        return targets;
    }

    @Override
    public double getDuration(int phase) {
        return (phase >= 2) ? PHASE2_DURATION : PHASE1_DURATION;
    }

    @Override
    public boolean makeBossVulnerable() {
        return true;
    }
}
