package model.bomb;

import model.entity.Player;
import util.Position;

// factory pattern: yg mau bikin bom cukup kasih jenisnya, ga perlu tau kelas2 bomnya
public class BombFactory {

    private BombFactory() {} 

    public static Bomb create(BombType type, Player owner, Position position) {
        int range = owner.getBlastRange();
        return switch (type) {
            case NORMAL -> new NormalBomb(position, owner, range);
            case PUMPED -> new PumpedBomb(position, owner, range);
            case REMOTE -> new RemoteBomb(position, owner, range);
        };
    }
}