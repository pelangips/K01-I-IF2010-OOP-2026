package model.enemy;

import java.util.List;
import java.util.function.Predicate;
import util.Position;

public class PatrolEnemy extends NormalEnemy {
    public PatrolEnemy (Position position, double speed, List<Position> patrolRoute) {
        super(position, speed, patrolRoute);        
    }

    // Pakai rute tetap dari NormalEnemy agar pergerakan bisa diprediksi player.
    public void act(Predicate<Position> canEnter) {
        if (!isAlive()) {
            return;
        }
        moveAlongRoute(canEnter);
    }
}
