package core.command;

import core.GameWorld;
import util.Direction;

public final class MoveCommand implements Command {

    private final Direction direction;

    public MoveCommand(Direction direction) {
        this.direction = direction;
    }

    @Override
    public void execute(GameWorld world) {
        world.movePlayer(direction);
    }
}
