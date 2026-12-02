package model.block;

import model.bomb.Explosion;
import util.Position;

public class IndestructibleBlock extends Block {

    public IndestructibleBlock(Position position) {
        super(position);
    }

    @Override
    public boolean onExplosionHit(Explosion explosion) {
        return false;
    }

    @Override
    public char getSymbol() {
        return '#';
    }
}
