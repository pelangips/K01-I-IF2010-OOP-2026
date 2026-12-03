package model.tile;

import model.entity.Player;
import model.map.GameMap;
import util.Position;

public abstract class Tile {
    protected final Position position;

    protected Tile(Position position) {
        if (position == null) {
            throw new IllegalArgumentException(
                "Position cannot be null."
            );
        }
        this.position = position;
    }

    public Position getPosition() {
        return position;
    }

    public abstract boolean isWalkable();

    public abstract boolean blocksExplosion();

    public abstract char getSymbol();

    // Efek kecepatan medan direset saat masuk tile biasa, misalnya setelah keluar dari air.
    public void onEnter(Player player, GameMap map) {
        if (player != null) {
            player.setTerrainMultiplier(1.0);
        }
    }
}
