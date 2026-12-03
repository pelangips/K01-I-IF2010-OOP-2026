package core.command;

import core.GameWorld;

public final class PlaceBombCommand implements Command {

    @Override
    public void execute(GameWorld world) {
        world.placeBomb();
    }
}
