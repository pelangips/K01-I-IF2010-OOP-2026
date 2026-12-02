package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import core.GameManager;
import core.GameState;
import core.GameWorld;
import exception.InvalidMapException;
import model.entity.Player;
import model.map.GameMap;
import model.tile.Tile;
import util.Position;

public final class GuiRenderer extends JPanel {

    private static final String MAP_PATH = "config/blue_resort.txt";
    private static final Color BACKGROUND = new Color(0xE8F3F3);
    private static final Color TEXT = new Color(0x173744);

    private final GameManager gameManager;
    private final Runnable onExit;

    public GuiRenderer(GameManager gameManager, Runnable onExit) {
        super(new BorderLayout(0, 16));
        this.gameManager = gameManager;
        this.onExit = onExit;

        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        setPreferredSize(new Dimension(660, 560));
        render();
    }

    private void render() {
        removeAll();
        if (gameManager.getState() == GameState.MENU) {
            showMenu();
        } else {
            showWorld(gameManager.getWorld());
        }

        revalidate();
        repaint();
    }

    private void showMenu() {
        // Menu utama game, ditampilkan pas game baru dibuka atau kalo pemain balik ke menu.
        JPanel menu = new JPanel(new GridLayout(3, 1, 0, 16));
        menu.setOpaque(false);

        // Judul game ditampilkan di atas menu.
        JLabel title = new JLabel("Nangor Blast", SwingConstants.CENTER);
        title.setForeground(TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 46f));
        menu.add(title);

        // Tombol Start Game dan Exit ditampilkan di bawah judul.
        JButton startButton = new JButton("Start Game");
        startButton.addActionListener(event -> startGame());
        menu.add(buttonRow(startButton, FlowLayout.CENTER));

        // Tombol Exit ditampilkan di bawah tombol Start Game.
        JButton exitButton = new JButton("Exit");
        exitButton.addActionListener(event -> onExit.run());
        menu.add(buttonRow(exitButton, FlowLayout.CENTER));

        // Menu ditempatkan di tengah panel utama supaya terlihat rapi.
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(menu);
        add(center, BorderLayout.CENTER);

        // Fokus diatur setelah panel terpasang supaya Start bisa dipilih lewat keyboard.
        SwingUtilities.invokeLater(startButton::requestFocusInWindow);
    }

    private void startGame() {
        try {
            // Game Start.
            gameManager.startGame(MAP_PATH);
            render();
        } catch (InvalidMapException exception) {

            // Kalo map ga valid, tampilkan pesan error dan balik ke menu.
            JOptionPane.showMessageDialog(
                this,
                exception.getMessage(),
                "Cannot start Blue Resort",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void showWorld(GameWorld world) {

        // Header menampilkan judul map, nyawa pemain, skor, dan waktu tersisa.
        JPanel header = new JPanel(new BorderLayout(0, 5));

        // set opaque false supaya background panel transparan, biar warna background utama keliatan.
        header.setOpaque(false);

        // Judul map ditampilkan di atas header.
        JLabel title = new JLabel("Blue Resort");
        title.setForeground(TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 25f));
        header.add(title, BorderLayout.NORTH);


        // Status pemain ditampilkan di bawah judul map.
        Player player = world.getPlayer();
        int remainingSeconds = world.getRemainingSeconds();
        int minutes = remainingSeconds / 60;
        int seconds = remainingSeconds % 60;
        String statusText = String.format(
            "Lives %d    Score %d    Time %d:%02d",
            player.getLives(), world.getScore(), minutes, seconds
        );

        // Label statusText diatur supaya teksnya berwarna sesuai tema, dan ditambahkan ke header di bawah judul map.
        JLabel hud = new JLabel(statusText);
        hud.setForeground(TEXT);
        header.add(hud, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);


        // gamemap ditampilkan di bawah header, dengan setiap tile diwakili oleh JLabel yang menampilkan simbol tile.
        GameMap map = world.getMap();
        JPanel board = new JPanel(new GridLayout(map.getHeight(), map.getWidth(), 2, 2));
        board.setBackground(BACKGROUND);

        // Grid map dibaca per baris, sesuai urutan pengisian GridLayout.
        map.forEachTile(tile -> board.add(createCell(tile, player)));
        add(board, BorderLayout.CENTER);


        // Tombol Main Menu ditampilkan di bawah gamemap, supaya pemain bisa balik ke menu utama kapan aja
        JButton menuButton = new JButton("Main Menu");
        menuButton.addActionListener(event -> {
            gameManager.backToMenu();
            render();
        });
        add(buttonRow(menuButton, FlowLayout.LEADING), BorderLayout.SOUTH);
        menuButton.requestFocusInWindow();
    }


    // Membuat JLabel untuk setiap tile di map, dengan simbol tile ditampilkan di tengah JLabel.
    private JLabel createCell(Tile tile, Player player) {
        Position position = tile.getPosition();
        char symbol = tile.getSymbol();

        // Simbol player ditampilkan di atas tile tanpa mengubah isi map.
        if (position.equals(player.getPosition())) {
            symbol = player.getSymbol();
        }

        // Kalo simbol tile adalah '.' atau '#', teks di JLabel dikosongin supaya keliatan kayak tile kosong.
        String cellText = String.valueOf(symbol);
        if (symbol == '.' || symbol == '#') {
            cellText = "";
        }

        JLabel cell = new JLabel(cellText, SwingConstants.CENTER);
        cell.setOpaque(true);
        cell.setForeground(TEXT);
        cell.setFont(cell.getFont().deriveFont(Font.BOLD, 15f));

        Color tileColor = switch (symbol) {
            case '#' -> new Color(0x244759);
            case 'W' -> new Color(0x9BD8E8);
            case 'D', 'R' -> new Color(0xDBC0A0);
            case 'G', 'g', 'S' -> new Color(0xF3D878);
            case 'P', 'X' -> new Color(0xA2DFB7);
            default -> new Color(0xF9FCFC);
        };
        cell.setBackground(tileColor);

        String tileName = switch (symbol) {
            case '#' -> "Wall";
            case 'D' -> "Destructible block";
            case 'R' -> "Reinforced block";
            case 'W' -> "Water";
            case 'G' -> "Closed gate";
            case 'g' -> "Open gate";
            case 'S' -> "Switch";
            case 'P' -> "Player";
            case 'X' -> "Exit";
            default -> "Floor";
        };
        cell.setToolTipText(tileName);
        cell.getAccessibleContext().setAccessibleName(tileName);

        return cell;
    }

    private JPanel buttonRow(JButton button, int alignment) {
        JPanel row = new JPanel(new FlowLayout(alignment, 0, 0));
        row.setOpaque(false);
        row.add(button);
        return row;
    }
}
