import java.awt.Dimension;
import java.awt.Insets;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import core.GameManager;
import view.GuiRenderer;

public class Main {

    public static void main(String[] args) {
        
        // Jendela dan komponen Swing dibuat di Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Nangor Blast");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            GameManager gameManager = GameManager.getInstance();
            GuiRenderer renderer = new GuiRenderer(gameManager, window::dispose);
            window.setContentPane(renderer);

            window.pack();
            // Tambahkan ukuran bingkai agar ruang minimum untuk papan dan HUD tetap cukup.
            Dimension minimum = renderer.getMinimumSize();
            Insets frame = window.getInsets();
            window.setMinimumSize(new Dimension(minimum.width + frame.left + frame.right,
                minimum.height + frame.top + frame.bottom));
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
