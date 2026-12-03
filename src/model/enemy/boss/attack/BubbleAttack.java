package model.enemy.boss.attack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import model.enemy.projectile.Bubble;
import util.Direction;
import util.Position;

public class BubbleAttack implements AttackPattern {
    public static final double DURATION = Bubble.DEFAULT_DURATION;

    private boolean isValidBubbleTarget(Position pos, AttackContext context) {
        if(pos == null || !context.isInBounds(pos) || pos.equals(context.bossPos())) {
            return false;
        }
        return context.bossPos().manhattan(pos) / Bubble.DEFAULT_SPEED < DURATION
            && (context.blocksAttack() == null || !context.blocksAttack().test(pos))
            && !new Bubble(context.bossPos(), pos).previewPath(context.blocksAttack()).isEmpty();
    }

    private Position findSecondaryTarget(Position primary, AttackContext context) {
        for(Direction d : Direction.values()) {
            Position adjacent = primary.translate(d);
            if(isValidBubbleTarget(adjacent, context)) {
                return adjacent;
            }
        }
        return null;
    }

    /**
     * Membuat proyektil Bubble untuk setiap tile target yang sudah dikunci saat WARNING.
     */
    public List<Bubble> spawnBubbles(Position bossPos, Set<Position> targets) {
        List<Bubble> bubbles = new ArrayList<>();
        if(bossPos == null || targets == null) {
            return bubbles;
        }
        for(Position target : targets) {
            bubbles.add(new Bubble(bossPos, target));
        }
        return bubbles;
    }

    @Override
    public String getName() {
        return "Bubble Attack";
    }

    @Override
    public boolean isUsable(AttackContext context) {
        return context != null && context.bossPos() != null && isValidBubbleTarget(context.playerPos(), context);
    }

    @Override
    public Set<Position> computeTargets(AttackContext context) {
        Set<Position> targets = new LinkedHashSet<>();
        if(!isUsable(context)) {
            return targets;
        }

        Position primary = context.playerPos();
        targets.add(primary);

        // Di fase kedua, cari target tambahan yang terpisah dan masih dalam jangkauan gelembung.
        if(context.phase() >= 2) {
            Position secondary = findSecondaryTarget(primary, context);
            if(secondary != null) {
                targets.add(secondary);
            }
        }
        return targets;
    }

    @Override
    public Set<Position> warningTiles(AttackContext context, Set<Position> targets) {
        Set<Position> tiles = new LinkedHashSet<>();
        for (Bubble bubble : spawnBubbles(context.bossPos(), targets)) {
            tiles.addAll(bubble.previewPath(context.blocksAttack()));
        }
        return tiles;
    }

    @Override
    public double getDuration(int phase) {
        return DURATION;
    }

    @Override
    public boolean makeBossVulnerable() {
        return false;
    }
}
