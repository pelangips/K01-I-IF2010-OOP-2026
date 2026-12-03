package model.tile;

import util.Position;

public class ExitTile extends Tile {

    public ExitTile(Position position) {
        super(position);
    }

    // Secara fisik tile dapat dilewati. Syarat membuka pintu diperiksa oleh GameWorld.
    @Override
    public boolean isWalkable() {
        return true;
    }

    @Override
    public boolean blocksExplosion() {
        return false;
    }

    @Override
    public char getSymbol() {
        return 'X';
    }
}
