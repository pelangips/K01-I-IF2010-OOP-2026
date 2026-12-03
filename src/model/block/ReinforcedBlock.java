package model.block;

import model.bomb.Explosion;
import util.Position;

public class ReinforcedBlock extends Block {

    public ReinforcedBlock(Position position) {
        super(position);
    }

    @Override
    public boolean onExplosionHit(Explosion explosion) {
        if (!active || explosion == null) {
            return false;
        }

        // Cek kemampuan bom sumber supaya Normal dan Remote Bomb tetap tertahan.
        if (explosion.getSource() == null
                || !explosion.getSource().canBreakReinforced()) {
            return false;
        }

        deactivate();
        return true;
    }

    @Override
    public char getSymbol() {
        return active ? 'R' : '.';
    }
}
