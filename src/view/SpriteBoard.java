package view;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.util.StringJoiner;

import javax.swing.JPanel;

import core.WorldSnapshot;
import core.WorldSnapshot.SpriteView;
import util.Position;

final class SpriteBoard extends JPanel {

    private static final int FRAME = 6;
    private static final Color FRAME_COLOR = new Color(0x173744);
    private static final Color WATER_ATTACK = new Color(35, 139, 237, 140);
    private static final Color REINFORCEMENT = new Color(51, 62, 77, 180);

    private WorldSnapshot world;

    SpriteBoard(WorldSnapshot world) {
        this.world = world;
        setOpaque(false);
        setToolTipText("Blue Resort");
        getAccessibleContext().setAccessibleName("Blue Resort game board");
    }

    void updateWorld(WorldSnapshot world) {
        this.world = world;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Rectangle board = boardBounds();
        if (board.isEmpty()) {
            return;
        }

        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        canvas.setColor(FRAME_COLOR);
        canvas.fillRect(board.x - FRAME, board.y - FRAME, board.width + 2 * FRAME, board.height + 2 * FRAME);

        char[][] terrain = world.terrainSymbols();
        int tile = board.width / terrain[0].length;
        for (int row = 0; row < terrain.length; row++) {
            for (int col = 0; col < terrain[row].length; col++) {
                int x = board.x + col * tile;
                int y = board.y + row * tile;
                char symbol = terrain[row][col];
                drawSprite(canvas, symbol, x, y, tile);
                if (symbol == 'R') {
                    canvas.setColor(REINFORCEMENT);
                    canvas.drawRect(x + 3, y + 3, tile - 7, tile - 7);
                }
            }
        }

        for (SpriteView sprite : world.sprites()) {
            drawAt(canvas, sprite.symbol(), sprite.position(), board, tile);
        }

        Position player = world.playerPosition();
        if (player != null) {
            drawAt(canvas, 'P', player, board, tile);
        }

        char[][] effects = world.bossEffects();
        for (int row = 0; row < effects.length; row++) {
            for (int col = 0; col < effects[row].length; col++) {
                int x = board.x + col * tile;
                int y = board.y + row * tile;
                switch (effects[row][col]) {
                    case 'U', '!' -> drawSprite(canvas, effects[row][col], x, y, tile);
                    case '~' -> {
                        canvas.setColor(WATER_ATTACK);
                        canvas.fillRect(x, y, tile, tile);
                    }
                    default -> { }
                }
            }
        }
        canvas.dispose();
    }

    private Rectangle boardBounds() {
        char[][] terrain = world.terrainSymbols();
        int tile = Math.min((getWidth() - 2 * FRAME) / terrain[0].length,
            (getHeight() - 2 * FRAME) / terrain.length);
        int width = tile * terrain[0].length;
        int height = tile * terrain.length;
        return new Rectangle((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
    }

    private void drawAt(Graphics2D canvas, char symbol, Position position, Rectangle board, int tile) {
        drawSprite(canvas, symbol, board.x + (position.col() - 1) * tile,
            board.y + (position.row() - 1) * tile, tile);
    }

    private void drawSprite(Graphics2D canvas, char symbol, int x, int y, int tile) {
        canvas.drawImage(GuiAssets.spriteImage(symbol), x, y, tile, tile, null);
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        Rectangle board = boardBounds();
        if (!board.contains(event.getPoint())) {
            return null;
        }

        char[][] terrain = world.terrainSymbols();
        int tile = board.width / terrain[0].length;
        int row = (event.getY() - board.y) / tile;
        int col = (event.getX() - board.x) / tile;
        Position position = new Position(row + 1, col + 1);
        StringJoiner names = new StringJoiner(", ");
        names.add(GuiAssets.spriteName(terrain[row][col]));
        for (SpriteView sprite : world.sprites()) {
            if (sprite.position().equals(position)) {
                names.add(GuiAssets.spriteName(sprite.symbol()));
            }
        }
        if (position.equals(world.playerPosition())) {
            names.add(GuiAssets.spriteName('P'));
        }
        char effect = world.bossEffects()[row][col];
        if (effect != '\0') {
            names.add(GuiAssets.spriteName(effect));
        }
        return names.toString();
    }
}
