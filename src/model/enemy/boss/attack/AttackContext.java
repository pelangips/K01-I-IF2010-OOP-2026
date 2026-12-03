package model.enemy.boss.attack;

import java.util.function.Predicate;
import util.Direction;
import util.Position;

public record AttackContext (Position bossPos, Direction bossDirection, int phase, Position playerPos, Predicate<Position> blocksAttack, int mapRows, int mapCols) {
    public boolean isInBounds(Position pos) {
        return pos != null && pos.row() >= 0 && pos.row() < mapRows
                           && pos.col() >= 0 && pos.col() < mapCols;
    }
}
