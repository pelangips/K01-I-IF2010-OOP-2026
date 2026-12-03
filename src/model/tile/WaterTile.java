package model.tile;

import model.entity.Player;
import model.map.GameMap;
import util.Position;

public class WaterTile extends Tile {

    public static final double SPEED_MULTIPLIER = 0.5;

    public WaterTile(Position position) {
        super(position);
    }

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
        return 'W';
    }

    public double getSpeedMultiplier() {
        return SPEED_MULTIPLIER;
    }

    // Setengah kecepatan hanya berlaku saat player berada di tile air.
    @Override
    public void onEnter(Player player, GameMap map) {
        if (player != null) {
            player.setTerrainMultiplier(SPEED_MULTIPLIER);
        }
    }
}
