package model.enemy.boss.attack;

import java.util.LinkedHashSet;
import java.util.Set;
import util.Position;

public class TsunamiAttack implements AttackPattern {
    public static final double PHASE1_DURATION = 1.5;
    public static final double PHASE2_DURATION = PHASE1_DURATION;

    private void addFullRow(Set<Position> targets, int row, AttackContext context) {
        if(row < 1 || row > context.mapRows()) {
            return;
        }
        for(int col = 1; col <= context.mapCols(); col++) {
            Position pos = new Position(row, col);
            addIfTarget(targets, pos, context);
        }
    }

    private void addFullCol(Set<Position> targets, int col, AttackContext context) {
        if(col < 1 || col > context.mapCols()) {
            return;
        }
        for(int row = 1; row <= context.mapRows(); row++) {
            Position pos = new Position(row, col);
            addIfTarget(targets, pos, context);
        }
    }

    // Serangan boss tidak mengenai/merusak Block (F05.3.1 no. 8), jadi tile Block (termasuk tembok pinggir) dilewati.
    private void addIfTarget(Set<Position> targets, Position pos, AttackContext context) {
        boolean isBlock = context.blocksAttack() != null && context.blocksAttack().test(pos);
        if (!isBlock && !pos.equals(context.bossPos())) {
            targets.add(pos);
        }
    }

    // Untuk fase kedua, pilih jalur di sisi dalam arena saat target berada dekat tepi.
    private int pickAdjacentIndex(int index, int maxLimit) {
        if(index + 1 < maxLimit) {
            return index + 1;
        }
        return index - 1;
    }

    @Override
    public String getName() {
        return "Tsunami";
    }

    @Override
    public boolean isUsable(AttackContext context) {
        return context != null && context.bossPos() != null && context.playerPos() != null;
    }

    @Override
    public Set<Position> computeTargets(AttackContext context) {
        Set<Position> targets = new LinkedHashSet<>();
        if(!isUsable(context)) {
            return targets;
        }

        Position bossPos = context.bossPos();
        Position playerPos = context.playerPos();
        int dr = Math.abs(playerPos.row() - bossPos.row());
        int dc = Math.abs(playerPos.col() - bossPos.col());

        if(dr >= dc) {
            addFullCol(targets, playerPos.col(), context);
            if (context.phase() >= 2) {
                int secondCol = pickAdjacentIndex(playerPos.col(), context.mapCols());
                addFullCol(targets, secondCol, context);
            }
        } else {
            addFullRow(targets, playerPos.row(), context);
            if (context.phase() >= 2) {
                int secondRow = pickAdjacentIndex(playerPos.row(), context.mapRows());
                addFullRow(targets, secondRow, context);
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