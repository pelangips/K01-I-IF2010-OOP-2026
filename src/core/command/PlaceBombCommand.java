package core.command;

import core.GameWorld;

public final class PlaceBombCommand implements Command {

    // Pemasangan memakai posisi dan jenis bom saat perintah diproses oleh GameWorld.
    @Override
    public void execute(GameWorld world) {
        world.placeBomb();
    }
}
