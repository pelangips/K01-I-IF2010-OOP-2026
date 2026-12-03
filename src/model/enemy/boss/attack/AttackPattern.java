package model.enemy.boss.attack;

import java.util.Set;
import util.Position;

public interface AttackPattern {
    String getName();

    boolean isUsable(AttackContext context);

    Set<Position> computeTargets(AttackContext context);

    // Pakai tile target sebagai peringatan dasar. Proyektil bisa memperingatkan lintasannya juga.
    default Set<Position> warningTiles(AttackContext context, Set<Position> targets) {
        return targets;
    }

    double getDuration(int phase);

    boolean makeBossVulnerable();
}
