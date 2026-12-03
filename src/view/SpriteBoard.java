package view;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.StringJoiner;

import javax.swing.JPanel;

import core.WorldSnapshot;
import core.WorldSnapshot.SpriteView;
import util.Position;
import util.TileMotion;

final class SpriteBoard extends JPanel {

    private static final int FRAME = 9;
    private static final Color FRAME_COLOR = new Color(0x172E49);
    private static final Color FRAME_TRIM = new Color(0x567AA1);
    private static final Color WATER_ATTACK = new Color(35, 139, 237, 140);
    private static final Color REINFORCEMENT = new Color(51, 62, 77, 180);

    private WorldSnapshot world;
    private char[][] cachedTerrain;
    private BufferedImage terrainImage;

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
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int frameWidth = board.width + 2 * FRAME;
        int frameHeight = board.height + 2 * FRAME;
        canvas.setColor(new Color(15, 39, 61, 65));
        canvas.fillRoundRect(board.x - FRAME, board.y - FRAME + 5, frameWidth, frameHeight, 16, 16);
        canvas.setColor(FRAME_COLOR);
        canvas.fillRoundRect(board.x - FRAME, board.y - FRAME, frameWidth, frameHeight, 16, 16);
        canvas.setColor(FRAME_TRIM);
        canvas.drawRoundRect(board.x - FRAME + 2, board.y - FRAME + 2, frameWidth - 5, frameHeight - 5, 12, 12);
        canvas.clip(board);

        char[][] terrain = world.terrainSymbols();
        int tile = board.width / terrain[0].length;
        canvas.drawImage(terrainImage(terrain, tile), board.x, board.y, null);
        long now = System.nanoTime();

        for (SpriteView sprite : world.sprites()) {
            if (sprite.symbol() == 'L' && world.bossVulnerable()) {
                drawVulnerability(canvas, sprite.position(), board, tile, now);
            }
            drawAt(canvas, sprite.symbol(), sprite.position(), sprite.motion(), board, tile, now);
        }

        Position player = world.playerPosition();
        if (player != null) {
            drawAt(canvas, 'P', player, world.playerMotion(), board, tile, now);
        }

        char[][] effects = world.bossEffects();
        for (int row = 0; row < effects.length; row++) {
            for (int col = 0; col < effects[row].length; col++) {
                int x = board.x + col * tile;
                int y = board.y + row * tile;
                switch (effects[row][col]) {
                    case '!' -> drawSprite(canvas, '!', x, y, tile);
                    case '~' -> {
                        canvas.setColor(WATER_ATTACK);
                        canvas.fillRect(x, y, tile, tile);
                    }
                    default -> { }
                }
            }
        }
        for (SpriteView projectile : world.projectiles()) {
            drawAt(canvas, projectile.symbol(), projectile.position(), projectile.motion(), board, tile, now);
        }
        canvas.dispose();
    }

    private BufferedImage terrainImage(char[][] terrain, int tile) {
        int width = terrain[0].length * tile;
        int height = terrain.length * tile;
        if (terrainImage == null || terrainImage.getWidth() != width || terrainImage.getHeight() != height
                || !Arrays.deepEquals(terrain, cachedTerrain)) {
            terrainImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            cachedTerrain = terrain;
            Graphics2D canvas = terrainImage.createGraphics();
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for (int row = 0; row < terrain.length; row++) {
                for (int col = 0; col < terrain[row].length; col++) {
                    char symbol = terrain[row][col];
                    drawSprite(canvas, symbol, col * tile, row * tile, tile);
                    if (symbol == 'R') {
                        canvas.setColor(REINFORCEMENT);
                        canvas.drawRect(col * tile + 3, row * tile + 3, tile - 7, tile - 7);
                    }
                }
            }
            canvas.dispose();
        }
        return terrainImage;
    }

    private Rectangle boardBounds() {
        char[][] terrain = world.terrainSymbols();
        int tile = Math.min((getWidth() - 2 * FRAME) / terrain[0].length,
            (getHeight() - 2 * FRAME) / terrain.length);
        int width = tile * terrain[0].length;
        int height = tile * terrain.length;
        return new Rectangle((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
    }

    private void drawAt(Graphics2D canvas, char symbol, Position position, TileMotion motion,
                        Rectangle board, int tile, long now) {
        double col = position.col();
        double row = position.row();
        if (motion != null) {
            double elapsed = (now - motion.startedAtNanos()) / (motion.seconds() * 1e9);
            double progress = Math.max(0, Math.min(1, elapsed));
            col += (1 - progress) * (motion.origin().col() - col);
            row += (1 - progress) * (motion.origin().row() - row);
        }
        BufferedImage sprite = GuiAssets.spriteImage(symbol);
        AffineTransform transform = AffineTransform.getTranslateInstance(board.x + (col - 1) * tile,
            board.y + (row - 1) * tile);
        transform.scale((double) tile / sprite.getWidth(), (double) tile / sprite.getHeight());
        canvas.drawImage(sprite, transform, null);
    }

    private void drawVulnerability(Graphics2D canvas, Position position, Rectangle board, int tile, long now) {
        int x = board.x + (position.col() - 1) * tile;
        int y = board.y + (position.row() - 1) * tile;
        int glow = 130 + (int) (55 * Math.sin(now / 140_000_000.0));
        canvas.setColor(new Color(255, 203, 64, glow));
        canvas.fillOval(x + 2, y + 2, tile - 4, tile - 4);
        canvas.setColor(new Color(172, 95, 18));
        canvas.drawOval(x + 2, y + 2, tile - 4, tile - 4);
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
