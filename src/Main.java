import java.awt.Dimension;
import java.awt.Insets;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import core.GameManager;
import view.GuiRenderer;
import view.cli.CliApplication;

public class Main {

    public static void main(String[] args) {
        // GUI tetap menjadi frontend utama. CLI dapat dijalankan secara eksplisit
        // melalui argumen --cli dari terminal (termasuk VS Code Integrated Terminal).
        if (args.length > 0 && "--cli".equalsIgnoreCase(args[0])) {
            boolean openGui = new CliApplication().run();
            if (openGui) {
                launchGui();
            }
            return;
        }

        // Default dan argumen --gui menjalankan GUI Swing.
        launchGui();
    }

    private static void launchGui() {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Nangor Blast");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            GameManager gameManager = GameManager.getInstance();
            GuiRenderer renderer = new GuiRenderer(gameManager, window::dispose);
            window.setContentPane(renderer);

            window.pack();
            Dimension minimum = renderer.getMinimumSize();
            Insets frame = window.getInsets();
            window.setMinimumSize(new Dimension(minimum.width + frame.left + frame.right,
                minimum.height + frame.top + frame.bottom));
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
