package core.command;

import core.GameWorld;
import model.bomb.BombType;

public final class SelectBombCommand implements Command {

    // Simpan pilihan dari keyboard karena perintahnya bisa diproses pada tick berikutnya.
    private final BombType bombType;

    public SelectBombCommand(BombType bombType) {
        this.bombType = bombType;
    }

    @Override
    public void execute(GameWorld world) {
        world.selectBomb(bombType);
    }
}
