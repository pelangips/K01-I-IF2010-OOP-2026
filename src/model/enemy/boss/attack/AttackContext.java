package model.enemy.boss.attack;

import java.util.function.Predicate;
import util.Direction;
import util.Position;

public record AttackContext (Position bossPos, Direction bossDirection, int phase, Position playerPos, Predicate<Position> blocksAttack, int mapRows, int mapCols) {
    public boolean isInBounds(Position pos) {
        // Koordinat serangan sama dengan GameMap, mulai dari (1, 1).
        return pos != null && pos.row() >= 1 && pos.row() <= mapRows
                           && pos.col() >= 1 && pos.col() <= mapCols;
    }
}
