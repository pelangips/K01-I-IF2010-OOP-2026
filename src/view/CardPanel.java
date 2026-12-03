package view;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

// papan krem bergaris tepi buat menu pause, game over, menang, dan cara main
final class CardPanel extends JPanel {

    private final Color accent;

    CardPanel(LayoutManager layout, Color accent) {
        super(layout);
        this.accent = accent;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(34, 44, 34, 44));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.smooth(g);
        int w = getWidth() - 8;
        int h = getHeight() - 10;
        UiTheme.cartoonBox(g, 4, 2, w, h, 36, UiTheme.CREAM, 8);
        // pita warna di bagian atas kartu
        Graphics2D ribbon = (Graphics2D) g.create();
        ribbon.clip(new java.awt.geom.RoundRectangle2D.Float(4, 2, w, h, 36, 36));
        ribbon.setColor(accent);
        ribbon.fillRect(4, 2, w, 16);
        ribbon.dispose();
        g.setColor(UiTheme.OUTLINE);
        g.setStroke(new java.awt.BasicStroke(3f));
        g.drawLine(4, 18, 4 + w, 18);
        g.drawRoundRect(4, 2, w, h, 36, 36);
        g.dispose();
    }
}
