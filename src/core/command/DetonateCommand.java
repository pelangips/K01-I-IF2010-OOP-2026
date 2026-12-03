package core.command;

import core.GameWorld;

public final class DetonateCommand implements Command {

    @Override
    public void execute(GameWorld world) {
        world.detonateRemoteBombs();
    }
}
