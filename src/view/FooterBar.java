package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.BorderLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JPanel;

// footer bawah: tombol pause + petunjuk tombol keyboard bergaya "keycap"
final class FooterBar extends JPanel {

    private static final String[][] HINTS = {
        {"W A S D", "Move"},
        {"B", "Bomb"},
        {"1 2 3", "Bomb type"},
        {"Q", "Detonate"},
        {"Esc", "Pause"},
    };

    FooterBar(GameButton pauseButton) {
        super(new BorderLayout(12, 0));
        setOpaque(false);
        add(pauseButton, BorderLayout.WEST);
        add(new KeyHints(), BorderLayout.CENTER);
    }

    private static final class KeyHints extends JPanel {

        KeyHints() {
            setOpaque(false);
            setPreferredSize(new Dimension(640, 46));
            getAccessibleContext().setAccessibleName("Controls: arrows or WASD to move, B to bomb, 1/2/3 to select, Q to detonate, Esc to pause");
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            UiTheme.smooth(g);
            int w = getWidth() - 4;
            UiTheme.cartoonBox(g, 2, 2, w, 38, 38, new Color(255, 246, 224, 235), 4);

            // isi keycap dihitung dulu biar bisa ditaruh di tengah
            FontMetrics keyFont = g.getFontMetrics(UiTheme.bold(13f));
            FontMetrics labelFont = g.getFontMetrics(UiTheme.medium(13f));
            int total = 0;
            for (String[] hint : HINTS) {
                total += keyWidth(hint[0], keyFont) + 6 + labelFont.stringWidth(hint[1]) + 18;
            }
            double scale = Math.min(1.0, (w - 20) / (double) total);
            g.translate(2 + (w - total * scale) / 2, 0);
            g.scale(scale, scale);

            int x = 0;
            for (String[] hint : HINTS) {
                for (String key : hint[0].split(" ")) {
                    int kw = keyFont.stringWidth(key) + 14;
                    g.setColor(UiTheme.OUTLINE);
                    g.fillRoundRect(x, 11, kw, 24, 8, 8);
                    g.setColor(Color.WHITE);
                    g.fillRoundRect(x, 8, kw, 23, 8, 8);
                    g.setColor(UiTheme.OUTLINE);
                    g.setStroke(new BasicStroke(2f));
                    g.drawRoundRect(x, 8, kw, 23, 8, 8);
                    g.setFont(UiTheme.bold(13f));
                    g.drawString(key, x + 7, 25);
                    x += kw + 3;
                }
                x += 3;
                g.setFont(UiTheme.medium(13f));
                g.setColor(UiTheme.OUTLINE);
                g.drawString(hint[1], x, 26);
                x += labelFont.stringWidth(hint[1]) + 18;
            }
            g.dispose();
        }

        private int keyWidth(String keys, FontMetrics metrics) {
            int width = 0;
            for (String key : keys.split(" ")) {
                width += metrics.stringWidth(key) + 14 + 3;
            }
            return width;
        }
    }
}
