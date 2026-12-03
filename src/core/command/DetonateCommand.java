package core.command;

import core.GameWorld;

public final class DetonateCommand implements Command {

    // Satu perintah memicu semua Remote Bomb aktif milik player tanpa mengecek jenis bom yang sedang dipilih.
    @Override
    public void execute(GameWorld world) {
        world.detonateRemoteBombs();
    }
}
