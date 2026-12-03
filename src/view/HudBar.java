package view;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

import javax.swing.JPanel;

import core.WorldSnapshot;
import model.enemy.boss.Leviathan;
import model.entity.Player;

final class HudBar extends JPanel {

    private static final int CARDS = 6;
    private static final int GAP = 7;
    private static final Color INK = new Color(0x19334B);
    private static final Color PAPER = new Color(0xFFF8E8);
    private static final Color SHADOW = new Color(15, 39, 65, 70);
    private static final Color BOSS_HEALTH = new Color(0xC83849);
    private static final Color EMPTY_HEALTH = new Color(0xDFD7CF);
    private static final Font NUMBER = GuiAssets.BOLD.deriveFont(15f);
    private static final Font CAPTION = GuiAssets.BOLD.deriveFont(10f);

    private WorldSnapshot world;

    HudBar(WorldSnapshot world) {
        setOpaque(false);
        setPreferredSize(new Dimension(0, 46));
        getAccessibleContext().setAccessibleName("Game status");
        updateWorld(world);
    }

    void updateWorld(WorldSnapshot world) {
        if (this.world != null && this.world.lives() == world.lives() && this.world.score() == world.score()
                && this.world.remainingSeconds() == world.remainingSeconds()
                && this.world.selectedBombType() == world.selectedBombType()
                && this.world.availableBombs() == world.availableBombs()
                && this.world.bombCapacity() == world.bombCapacity()
                && this.world.remainingEnemies() == world.remainingEnemies()
                && this.world.bossHealth() == world.bossHealth()) {
            return;
        }
        int time = world.remainingSeconds();
        getAccessibleContext().setAccessibleDescription("Lives " + world.lives() + ", score " + world.score()
            + ", time remaining " + time + " seconds, " + world.selectedBombType() + " bomb "
            + world.availableBombs() + " of " + world.bombCapacity() + ", enemies " + world.remainingEnemies()
            + ", Leviathan health " + world.bossHealth());
        this.world = world;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int width = (getWidth() - (CARDS - 1) * GAP) / CARDS;
        for (int index = 0; index < CARDS; index++) {
            int x = index * (width + GAP) + (getWidth() - CARDS * width - (CARDS - 1) * GAP) / 2;
            drawCard(canvas, x, width);
            drawMetric(canvas, index, x, width);
        }
        canvas.dispose();
    }

    private void drawCard(Graphics2D canvas, int x, int width) {
        int height = getHeight() - 4;
        canvas.setColor(SHADOW);
        canvas.fillRoundRect(x + 1, 3, width - 1, height, 13, 13);
        canvas.setColor(PAPER);
        canvas.fillRoundRect(x + 1, 0, width - 2, height, 13, 13);
        canvas.setColor(INK);
        canvas.setStroke(new BasicStroke(1.5f));
        canvas.drawRoundRect(x + 1, 1, width - 3, height - 2, 12, 12);
    }

    private void drawMetric(Graphics2D canvas, int index, int x, int width) {
        switch (index) {
            case 0 -> drawHearts(canvas, x, width);
            case 1 -> {
                drawStar(canvas, x + 20, 21);
                text(canvas, String.format("%05d", world.score()), NUMBER, x + 36, 27);
            }
            case 2 -> {
                drawClock(canvas, x + 11);
                int time = world.remainingSeconds();
                text(canvas, String.format("%d:%02d", time / 60, time % 60), NUMBER, x + 39, 27);
            }
            case 3 -> {
                char bomb = switch (world.selectedBombType()) {
                    case NORMAL -> 'o';
                    case PUMPED -> 'O';
                    case REMOTE -> 'r';
                };
                icon(canvas, bomb, x + 8, 7, 28);
                text(canvas, world.selectedBombType().name(), CAPTION, x + 39, 17);
                text(canvas, world.availableBombs() + " / " + world.bombCapacity(), NUMBER, x + 39, 33);
            }
            case 4 -> {
                icon(canvas, 'E', x + 10, 7, 28);
                text(canvas, "ENEMIES", CAPTION, x + 44, 17);
                text(canvas, Integer.toString(world.remainingEnemies()), NUMBER, x + 44, 33);
            }
            case 5 -> drawBossHealth(canvas, x, width);
        }
    }

    private void drawHearts(Graphics2D canvas, int x, int width) {
        int size = Math.min(21, (width - 12) / Player.MAX_LIVES);
        int left = x + (width - size * Player.MAX_LIVES) / 2;
        for (int i = 0; i < Player.MAX_LIVES; i++) {
            canvas.setComposite(i < world.lives() ? AlphaComposite.SrcOver : AlphaComposite.SrcOver.derive(.22f));
            icon(canvas, 'h', left + i * size, (42 - size) / 2, size);
        }
        canvas.setComposite(AlphaComposite.SrcOver);
    }

    private void drawBossHealth(Graphics2D canvas, int x, int width) {
        icon(canvas, 'L', x + 6, 8, 26);
        text(canvas, "LEVIATHAN", CAPTION, x + 35, 17);
        int segmentWidth = (width - 43) / Leviathan.DEFAULT_MAX_HEALTH;
        for (int i = 0; i < Leviathan.DEFAULT_MAX_HEALTH; i++) {
            canvas.setColor(i < world.bossHealth() ? BOSS_HEALTH : EMPTY_HEALTH);
            canvas.fillRoundRect(x + 35 + i * segmentWidth, 23, segmentWidth - 1, 10, 3, 3);
        }
    }

    private void drawStar(Graphics2D canvas, int x, int y) {
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            int radius = i % 2 == 0 ? 11 : 5;
            double px = x + Math.cos(angle) * radius;
            double py = y + Math.sin(angle) * radius;
            if (i == 0) {
                star.moveTo(px, py);
            } else {
                star.lineTo(px, py);
            }
        }
        star.closePath();
        canvas.setColor(new Color(0xFFCC44));
        canvas.fill(star);
        canvas.setColor(INK);
        canvas.draw(star);
    }

    private void drawClock(Graphics2D canvas, int x) {
        canvas.setColor(new Color(0xDFEBFF));
        canvas.fillOval(x, 11, 20, 20);
        canvas.setColor(INK);
        canvas.drawOval(x, 11, 20, 20);
        canvas.drawLine(x + 10, 16, x + 10, 21);
        canvas.drawLine(x + 10, 21, x + 14, 23);
    }

    private void icon(Graphics2D canvas, char symbol, int x, int y, int size) {
        canvas.drawImage(GuiAssets.spriteImage(symbol), x, y, size, size, null);
    }

    private void text(Graphics2D canvas, String value, Font font, int x, int y) {
        canvas.setFont(font);
        canvas.setColor(INK);
        canvas.drawString(value, x, y);
    }
}
