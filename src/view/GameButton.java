package view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JButton;

// tombol gaya kartun: tebel, ada "bayangan bawah", naik dikit pas di-hover, ketekan pas diklik
final class GameButton extends JButton {

    private final Color base;

    GameButton(String text, Color base) {
        super(text);
        this.base = base;
        setFont(UiTheme.bold(20f));
        setForeground(Color.WHITE);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(260, 62));
        setRolloverEnabled(true);
    }

    GameButton small() {
        setFont(UiTheme.bold(15f));
        setPreferredSize(new Dimension(110, 42));
        return this;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.smooth(g);
        int w = getWidth() - 6;
        int depth = Math.max(4, getHeight() / 10);
        int h = getHeight() - depth - 6;
        boolean pressed = getModel().isArmed() && getModel().isPressed();
        int lift = pressed ? depth : (getModel().isRollover() ? -1 : 0);
        int x = 3;
        int y = 3 + lift;
        int arc = h;

        // sisi bawah (efek 3D)
        g.setColor(UiTheme.OUTLINE);
        g.fillRoundRect(x, 3 + depth, w, h, arc, arc);
        // badan tombol
        Color fill = getModel().isRollover() || isFocusOwner() ? UiTheme.lighter(base, 0.15) : base;
        g.setColor(fill);
        g.fillRoundRect(x, y, w, h, arc, arc);
        // kilau atas
        g.setColor(new Color(255, 255, 255, 70));
        g.fillRoundRect(x + h / 4, y + 5, w - h / 2, h / 3, h / 3, h / 3);
        g.setColor(UiTheme.OUTLINE);
        g.setStroke(new java.awt.BasicStroke(3f));
        g.drawRoundRect(x, y, w, h, arc, arc);
        if (isFocusOwner()) {
            // tanda fokus keyboard
            g.setColor(UiTheme.YELLOW);
            g.setStroke(new java.awt.BasicStroke(3f));
            g.drawRoundRect(x + 4, y + 4, w - 8, h - 8, arc - 8, arc - 8);
        }

        FontMetrics metrics = g.getFontMetrics(getFont());
        float textX = x + (w - metrics.stringWidth(getText())) / 2f;
        float textY = y + (h - metrics.getHeight()) / 2f + metrics.getAscent();
        UiTheme.outlinedText(g, getText(), getFont(), textX, textY, Color.WHITE, 4f);
        g.dispose();
    }
}
