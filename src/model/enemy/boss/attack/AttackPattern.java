package model.enemy.boss.attack;

import java.util.Set;
import util.Position;

public interface AttackPattern {
    String getName();

    boolean isUsable(AttackContext context);

    Set<Position> computeTargets(AttackContext context);

    double getDuration(int phase);

    boolean makeBossVulnerable();
}
