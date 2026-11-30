package model.map;

import model.tile.Tile;
import util.Position;

/**
 * Represents the complete game map.
 */
public class GameMap {

    private final int width;
    private final int height;
    private final Grid<Tile> tiles;

    public GameMap(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                "Map dimensions must be positive."
            );
        }

        this.width = width;
        this.height = height;
        this.tiles = new Grid<>(width, height);
    }

    public Tile getTile(Position position) {
        return tiles.get(position);
    }

    public void setTile(Position position, Tile tile) {
        if (tile == null) {
            throw new IllegalArgumentException(
                "Tile cannot be null."
            );
        }

        if (!position.equals(tile.getPosition())) {
            throw new IllegalArgumentException(
                "Tile position does not match grid position."
            );
        }

        tiles.set(position, tile);
    }

    public boolean isInside(Position position) {
        return tiles.isInside(position);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Grid<Tile> getTiles() {
        return tiles;
    }
}
