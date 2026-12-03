package model.block;

import model.bomb.Explosion;
import util.Position;

public class DestructibleBlock extends Block {

    public DestructibleBlock(Position position) {
        super(position);
    }

    @Override
    public boolean onExplosionHit(Explosion explosion) {
        if (!active || explosion == null) {
            return false;
        }

        deactivate();
        return true;
    }

    // Blok yang sudah hancur digambar sebagai lantai sampai map mengganti tile-nya.
    @Override
    public char getSymbol() {
        return active ? 'D' : '.';
    }
}
