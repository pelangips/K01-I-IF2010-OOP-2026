package view;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;

import javax.swing.JPanel;

import core.WorldSnapshot;
import model.bomb.BombType;
import model.enemy.boss.Leviathan;
import model.entity.Player;

// HUD atas: papan kayu + "chip" berisi ikon (nyawa, skor, waktu, bom, musuh, HP boss)
final class HudBar extends JPanel {

    private static final int HEIGHT = 58;
    private static final int CHIP_HEIGHT = 46;
    private static final int MAX_LIVES = Player.MAX_LIVES;

    private WorldSnapshot world;

    HudBar(WorldSnapshot first) {
        setOpaque(false);
        setPreferredSize(new Dimension(800, HEIGHT));
        getAccessibleContext().setAccessibleName("Game status");
        updateWorld(first);
    }

    void updateWorld(WorldSnapshot next) {
        if (world != null && world.lives() == next.lives() && world.score() == next.score()
                && world.remainingSeconds() == next.remainingSeconds() && world.selectedBombType() == next.selectedBombType()
                && world.availableBombs() == next.availableBombs() && world.bombCapacity() == next.bombCapacity()
                && world.remainingEnemies() == next.remainingEnemies() && world.bossHealth() == next.bossHealth()
                && world.bossVulnerable() == next.bossVulnerable()) {
            return;
        }
        world = next;
        getAccessibleContext().setAccessibleDescription("Lives " + world.lives() + ", score " + world.score()
            + ", time remaining " + world.remainingSeconds() + " seconds, " + world.selectedBombType() + " bomb "
            + world.availableBombs() + " of " + world.bombCapacity() + ", enemies " + world.remainingEnemies()
            + ", Leviathan health " + world.bossHealth() + (world.bossVulnerable() ? ", vulnerable" : ""));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.smooth(g);

        // lebar asli semua chip, kalau ga muat layar dikecilin rata
        int natural = chipsWidth(g);
        double scale = Math.min(1.0, (getWidth() - 8) / (double) natural);
        int x = (int) ((getWidth() - natural * scale) / 2);
        g.translate(x, 4);
        g.scale(scale, scale);
        drawChips(g);
        g.dispose();

    }

    // ===== ukuran chip =====
    private static final int PAD = 12;
    private static final int ICON = 30;
    private static final int GAP = 10;

    private int chipsWidth(Graphics2D g) {
        FontMetrics metrics = g.getFontMetrics(UiTheme.bold(20f));
        int total = 0;
        total += livesWidth() + GAP;
        total += PAD * 2 + ICON + 8 + metrics.stringWidth(String.format("%05d", world.score())) + GAP;
        total += PAD * 2 + ICON + 8 + metrics.stringWidth("8:88") + GAP;
        total += bombWidth(g) + GAP;
        total += PAD * 2 + ICON + 6 + metrics.stringWidth("x8") + GAP;
        total += bossWidth();
        return total;
    }

    private int livesWidth() {
        return PAD * 2 + MAX_LIVES * 26;
    }

    private int bombWidth(Graphics2D g) {
        FontMetrics big = g.getFontMetrics(UiTheme.bold(18f));
        return PAD * 2 + ICON + 8 + Math.max(big.stringWidth(world.availableBombs() + "/" + world.bombCapacity()), 52);
    }

    private int bossWidth() {
        return PAD * 2 + ICON + 8 + Leviathan.DEFAULT_MAX_HEALTH * 13 + 4;
    }

    private void drawChips(Graphics2D g) {
        int x = 0;
        Font number = UiTheme.bold(20f);

        // nyawa: hati penuh sesuai jumlah nyawa, sisanya hati kosong
        int w = livesWidth();
        chip(g, x, w, new Color(0xFFE3E0));
        BufferedImage heart = GuiAssets.spriteImage('h');
        for (int i = 0; i < MAX_LIVES; i++) {
            int hx = x + PAD + i * 26;
            if (i < world.lives()) {
                drawIcon(g, heart, hx - 3, 7, 32);
            } else {
                g.setComposite(AlphaComposite.SrcOver.derive(.25f));
                drawIcon(g, heart, hx - 3, 7, 32);
                g.setComposite(AlphaComposite.SrcOver);
            }
        }
        x += w + GAP;

        // skor
        String score = String.format("%05d", world.score());
        w = PAD * 2 + ICON + 8 + g.getFontMetrics(number).stringWidth(score);
        chip(g, x, w, UiTheme.CREAM);
        drawStar(g, x + PAD + ICON / 2, CHIP_HEIGHT / 2, 15);
        text(g, score, number, x + PAD + ICON + 8, UiTheme.OUTLINE);
        x += w + GAP;

        // waktu, jadi merah kalau tinggal < 30 detik
        int seconds = world.remainingSeconds();
        String time = String.format("%d:%02d", seconds / 60, seconds % 60);
        boolean hurry = seconds <= 30;
        w = PAD * 2 + ICON + 8 + g.getFontMetrics(number).stringWidth("8:88");
        chip(g, x, w, hurry ? new Color(0xFFD7D3) : UiTheme.CREAM);
        drawClock(g, x + PAD + ICON / 2, CHIP_HEIGHT / 2, 14, hurry);
        text(g, time, number, x + PAD + ICON + 8, hurry ? new Color(0xA6292D) : UiTheme.OUTLINE);
        x += w + GAP;

        // bom yang lagi dipilih + sisa kapasitas
        w = bombWidth(g);
        chip(g, x, w, new Color(0xDDEBFF));
        drawIcon(g, GuiAssets.spriteImage(bombSymbol(world.selectedBombType())), x + PAD - 4, 4, 38);
        g.setFont(UiTheme.bold(11f));
        g.setColor(UiTheme.OUTLINE);
        g.drawString(world.selectedBombType().name(), x + PAD + ICON + 8, 17);
        g.setFont(UiTheme.bold(18f));
        g.drawString(world.availableBombs() + "/" + world.bombCapacity(), x + PAD + ICON + 8, 37);
        x += w + GAP;

        // sisa normal enemy
        String enemies = "x" + world.remainingEnemies();
        w = PAD * 2 + ICON + 6 + g.getFontMetrics(number).stringWidth("x8");
        chip(g, x, w, UiTheme.CREAM);
        drawIcon(g, GuiAssets.spriteImage('E'), x + PAD - 3, 6, 36);
        text(g, enemies, number, x + PAD + ICON + 6, UiTheme.OUTLINE);
        x += w + GAP;

        // HP boss: kotak-kotak merah, kuning kedip pas boss lagi rentan
        w = bossWidth();
        boolean vulnerable = world.bossVulnerable();
        chip(g, x, w, vulnerable ? new Color(0xFFF1A8) : new Color(0xCFEFEF));
        drawIcon(g, GuiAssets.spriteImage('L'), x + PAD - 4, 5, 38);
        int barX = x + PAD + ICON + 8;
        for (int i = 0; i < Leviathan.DEFAULT_MAX_HEALTH; i++) {
            Color fill = i < world.bossHealth() ? (vulnerable ? UiTheme.YELLOW : UiTheme.RED) : new Color(0, 0, 0, 35);
            g.setColor(fill);
            g.fillRoundRect(barX + i * 13, 15, 10, 16, 5, 5);
            g.setColor(UiTheme.OUTLINE);
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(barX + i * 13, 15, 10, 16, 5, 5);
        }
    }

    private static char bombSymbol(BombType type) {
        return switch (type) {
            case PUMPED -> 'O';
            case REMOTE -> 'r';
            default -> 'o';
        };
    }

    private void chip(Graphics2D g, int x, int w, Color fill) {
        UiTheme.cartoonBox(g, x, 0, w, CHIP_HEIGHT, 22, fill, 4);
    }

    private void text(Graphics2D g, String value, Font font, int x, Color color) {
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(color);
        g.drawString(value, x, (CHIP_HEIGHT - metrics.getHeight()) / 2 + metrics.getAscent() + 1);
    }

    private void drawIcon(Graphics2D g, BufferedImage image, int x, int y, int size) {
        g.drawImage(image, x, y, size, size, null);
    }

    private void drawStar(Graphics2D g, int cx, int cy, int r) {
        Polygon star = new Polygon();
        for (int i = 0; i < 10; i++) {
            double angle = Math.toRadians(-90 + i * 36);
            double radius = (i % 2 == 0) ? r : r * 0.48;
            star.addPoint((int) Math.round(cx + Math.cos(angle) * radius), (int) Math.round(cy + Math.sin(angle) * radius));
        }
        g.setColor(UiTheme.YELLOW);
        g.fillPolygon(star);
        g.setColor(UiTheme.OUTLINE);
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolygon(star);
    }

    private void drawClock(Graphics2D g, int cx, int cy, int r, boolean hurry) {
        g.setColor(hurry ? UiTheme.RED : UiTheme.BLUE);
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.setColor(Color.WHITE);
        g.fillOval(cx - r + 4, cy - r + 4, r * 2 - 8, r * 2 - 8);
        g.setColor(UiTheme.OUTLINE);
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawOval(cx - r, cy - r, r * 2, r * 2);
        // jarum detik muter beneran ngikutin sisa waktu
        double angle = Math.toRadians(world.remainingSeconds() * 6 - 90);
        g.drawLine(cx, cy, cx, cy - r + 6);
        g.drawLine(cx, cy, (int) (cx + Math.cos(angle) * (r - 5)), (int) (cy + Math.sin(angle) * (r - 5)));
    }
}
