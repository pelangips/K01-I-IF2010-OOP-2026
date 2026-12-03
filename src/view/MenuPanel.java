package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

// menu utama: logo, tombol, dan karakter yang gerak-gerak di pantai
final class MenuPanel extends JPanel {

    private final Timer animation;

    MenuPanel(JLabel feedback, GameButton... buttons) {
        super(new BorderLayout(0, 10));
        setOpaque(false);
        add(new Logo(), BorderLayout.NORTH);

        JPanel column = new JPanel(new GridLayout(0, 1, 0, 14));
        column.setOpaque(false);
        for (GameButton button : buttons) {
            column.add(button);
        }
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(0, 0, 28, 0));
        JPanel controls = new JPanel(new BorderLayout(0, 10));
        controls.setOpaque(false);
        controls.add(column, BorderLayout.CENTER);
        controls.add(feedback, BorderLayout.SOUTH);
        center.add(controls);
        add(center, BorderLayout.CENTER);

        // repaint terus biar karakternya bisa animasi naik-turun
        animation = new Timer(16, event -> repaint());
    }

    @Override
    public void addNotify() {
        super.addNotify();
        animation.start();
    }

    @Override
    public void removeNotify() {
        animation.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        UiTheme.smooth(g);
        double t = System.nanoTime() / 1e9;
        int size = Math.max(64, Math.min(120, getHeight() / 6));
        int ground = getHeight() - size - 4;

        // Kai di kiri, musuh-musuh di kanan, Leviathan nongol di laut
        drawBobbing(g, 'P', (int) (getWidth() * 0.08), ground, size, t, 0.0, false);
        drawBobbing(g, 'E', (int) (getWidth() * 0.74), ground + size / 6,
            (int) (size * 0.8), t, 1.3, true);
        drawBobbing(g, 'C', (int) (getWidth() * 0.86), ground - size / 3,
            (int) (size * 0.75), t, 2.1, false);
        drawBobbing(g, 'L', (int) (getWidth() * 0.80), (int) (getHeight() * 0.47),
            size, t * 0.6, 0.5, true);
        g.dispose();
    }

    private void drawBobbing(Graphics2D g, char sprite, int x, int y, int size,
                             double t, double phase, boolean flip) {
        double bob = (Math.cos(t * 3 + phase) - 1) * size * 0.06;
        // bayangan di pasir
        g.setColor(new java.awt.Color(0, 0, 0, 45));
        g.fillOval(x + size / 6, y + size - 6, size * 2 / 3, size / 8);
        UiTheme.drawSprite(g, sprite, x, y + bob, size, flip);
    }

    // logo NANGOR BLAST, ukurannya ngikutin lebar jendela
    private static final class Logo extends JLabel {

        Logo() {
            setPreferredSize(new Dimension(600, 250));
            getAccessibleContext().setAccessibleName("Nangor Blast: Blue Resort");
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            BufferedImage logo = GuiAssets.LOGO;
            Graphics2D g = (Graphics2D) graphics.create();
            UiTheme.smooth(g);
            double scale = Math.min(getWidth() * 0.75 / logo.getWidth(), getHeight() / (double) logo.getHeight());
            int w = (int) (logo.getWidth() * scale);
            int h = (int) (logo.getHeight() * scale);
            // logo goyang dikit biar hidup
            double wobble = Math.sin(System.nanoTime() / 1e9 * 1.5) * 0.015;
            g.rotate(wobble, getWidth() / 2.0, h / 2.0);
            g.drawImage(logo, (getWidth() - w) / 2, 0, w, h, null);
            g.dispose();
        }
    }
}
