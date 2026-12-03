package core.command;

import core.GameWorld;

public interface Command {
    void execute(GameWorld world);
}
