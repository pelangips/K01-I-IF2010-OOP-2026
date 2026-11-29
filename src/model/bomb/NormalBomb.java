package model.bomb;

import model.entity.Player;
import util.Position;

// bom biasa: meledak 3 detik, range ngikut blastRange player
public class NormalBomb extends Bomb {
    public static final double FUSE_TIME = 3.0;
    public static final int BOSS_DAMAGE = 1;

    public NormalBomb(Position position, Player owner, int blastRange) {
        super(position, owner, FUSE_TIME, blastRange);
    }

    @Override
    public BombType getType() { return BombType.NORMAL; }

    @Override
    public int getBossDamage() { return BOSS_DAMAGE; }

    @Override
    public char getSymbol() { return 'o'; }
}