package model.block;

import model.bomb.Explosion;
import model.tile.Tile;
import util.Position;

public abstract class Block extends Tile {

    protected boolean active;

    protected Block(Position position) {
        super(position);
        this.active = true;
    }

    public boolean isActive() {
        return active;
    }

    protected void deactivate() {
        active = false;
    }

    @Override
    public boolean isWalkable() {
        return !active;
    }

    @Override
    public boolean blocksExplosion() {
        return active;
    }

    /**
     * Handles an explosion hitting this block.
     * Returns true if the block was destroyed.
     */
    // Setiap jenis blok menentukan sendiri apakah sumber ledakan bisa menghancurkannya.
    public abstract boolean onExplosionHit(Explosion explosion);
}
