package model.map;

import exception.InvalidMapException;
import model.block.DestructibleBlock;
import model.block.IndestructibleBlock;
import model.block.ReinforcedBlock;
import model.tile.ExitTile;
import model.tile.FloorTile;
import model.tile.GateState;
import model.tile.GateTile;
import model.tile.SwitchTile;
import model.tile.Tile;
import model.tile.WaterTile;
import util.Position;

public final class TileFactory {

    private TileFactory() {
        // Utility class: no instances needed.
    }

    public static Tile fromSymbol(
            char symbol,
            Position position) throws InvalidMapException {

        return switch (symbol) {

            // Blocks
            case '#' -> new IndestructibleBlock(position);
            case 'D' -> new DestructibleBlock(position);
            case 'R' -> new ReinforcedBlock(position);

            // Ordinary tiles
            case '.' -> new FloorTile(position);
            case 'X' -> new ExitTile(position);
            case 'W' -> new WaterTile(position);
            case 'S' -> new SwitchTile(position);

            // Gates
            case 'G' -> new GateTile(
                position,
                GateState.CLOSED
            );

            case 'g' -> new GateTile(
                position,
                GateState.OPEN
            );

            // Spawn markers
            case 'P', 'E', 'B' -> new FloorTile(position);

            // Power-Up markers.
            // Power-Up is metadata, not a separate Tile.
            case '+', 'f', 's', 'r', 'h' ->
                new FloorTile(position);

            default -> throw new InvalidMapException(
                "Unknown map symbol '" + symbol
                + "' at position " + position
            );
        };
    }
}
