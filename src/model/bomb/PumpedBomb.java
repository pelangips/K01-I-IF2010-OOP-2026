package model.bomb;

import model.entity.Player;
import util.Position;

// bom gede: meledak 4,5 detik, range +2 (maks 7), bisa ngancurin reinforced block
public class PumpedBomb extends Bomb {
    public static final double FUSE_TIME = 4.5;
    public static final int EXTRA_RANGE = 2;
    public static final int MAX_RANGE = 7;
    public static final int BOSS_DAMAGE = 2;

    public PumpedBomb(Position position, Player owner, int playerBlastRange) {
        super(position, owner, FUSE_TIME, Math.min(playerBlastRange + EXTRA_RANGE, MAX_RANGE));
    }

    @Override
    public BombType getType() { return BombType.PUMPED; }

    @Override
    public int getBossDamage() { return BOSS_DAMAGE; }

    @Override
    public boolean canBreakReinforced() { return true; }

    @Override
    public char getSymbol() { return 'O'; }
}