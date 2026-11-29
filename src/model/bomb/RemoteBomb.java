package model.bomb;

import model.entity.Player;
import util.Position;

// bom remote: ga meledak sendiri, nunggu player pencet DETONATE
public class RemoteBomb extends Bomb {
    public static final int BOSS_DAMAGE = 1;

    public RemoteBomb(Position position, Player owner, int blastRange) {
        super(position, owner, 0, blastRange);
    }

    @Override
    protected boolean hasFuse() { return false; }

    @Override
    public BombType getType() { return BombType.REMOTE; }

    @Override
    public int getBossDamage() { return BOSS_DAMAGE; }

    @Override
    public char getSymbol() { return 'r'; }
}