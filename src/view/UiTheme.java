package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

final class UiTheme {

    static final Color OUTLINE = new Color(0x1B2633);
    static final Color CREAM = new Color(0xFFF6E0);
    static final Color YELLOW = new Color(0xFFD23F);
    static final Color BLUE = new Color(0x2F7CF6);
    static final Color GREEN = new Color(0x3DBE6B);
    static final Color RED = new Color(0xE2483D);
    static final Color TEAL = new Color(0x1A8C8F);
    static final Color ORANGE = new Color(0xFF8A3D);
    private static final Color SHADOW = new Color(0, 0, 0, 60);

    private UiTheme() {}

    static Font bold(float size) {
        return GuiAssets.BOLD.deriveFont(size);
    }

    static Font medium(float size) {
        return GuiAssets.MEDIUM.deriveFont(size);
    }

    static void smooth(Graphics2D canvas) {
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    // Pakai lapisan bayangan, isi, dan garis tepi yang sama di panel, HUD, dan papan permainan.
    static void cartoonBox(Graphics2D canvas, int x, int y, int width, int height, int arc, Color fill, int depth) {
        canvas.setColor(SHADOW);
        canvas.fillRoundRect(x, y + depth, width, height, arc, arc);
        canvas.setColor(fill);
        canvas.fillRoundRect(x, y, width, height, arc, arc);
        canvas.setColor(OUTLINE);
        canvas.setStroke(new BasicStroke(2.5f));
        canvas.drawRoundRect(x, y, width, height, arc, arc);
    }

    static void outlinedText(Graphics2D canvas, String text, Font font, float x, float baseline, Color fill, float stroke) {
        Shape shape = font.createGlyphVector(canvas.getFontRenderContext(), text).getOutline(x, baseline);
        canvas.setColor(OUTLINE);
        canvas.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        canvas.draw(shape);
        canvas.setColor(fill);
        canvas.fill(shape);
    }

    static void drawSprite(Graphics2D canvas, char sprite, double x, double y, double size, boolean flipped) {
        BufferedImage image = GuiAssets.spriteImage(sprite);
        AffineTransform transform = AffineTransform.getTranslateInstance(flipped ? x + size : x, y);
        double xScale = size / image.getWidth();
        transform.scale(flipped ? -xScale : xScale, size / image.getHeight());
        canvas.drawImage(image, transform, null);
    }

    static Color lighter(Color color, double amount) {
        int r = (int) (color.getRed() + (255 - color.getRed()) * amount);
        int g = (int) (color.getGreen() + (255 - color.getGreen()) * amount);
        int b = (int) (color.getBlue() + (255 - color.getBlue()) * amount);
        return new Color(r, g, b);
    }
}
