package core.command;

import core.GameWorld;
import util.Direction;

public final class MoveCommand implements Command {

    private final Direction direction;

    public MoveCommand(Direction direction) {
        this.direction = direction;
    }

    // Kalo playernya bisa pindah, maka playernya bakal pindah. Kalo ga bisa, ya ga bakal pindah.
    @Override
    public void execute(GameWorld world) {
        world.movePlayer(direction);
    }
}
