package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.InputMap;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import core.GameManager;
import core.GameState;
import core.GameWorld;
import core.command.MoveCommand;
import exception.InvalidMapException;
import model.entity.Player;
import util.Direction;

public final class GuiRenderer extends JPanel {

    private static final String MAP_PATH = "config/blue_resort.txt";
    private static final int BOARD_REFRESH_MILLIS = 33;
    private static final Color BACKGROUND = new Color(0xE8F3F3);
    private static final Color TEXT = new Color(0x173744);

    private final GameManager gameManager;
    private final Runnable onExit;
    private Timer boardTimer;

    public GuiRenderer(GameManager gameManager, Runnable onExit) {
        super(new BorderLayout(0, 16));
        this.gameManager = gameManager;
        this.onExit = onExit;

        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        setPreferredSize(new Dimension(660, 560));
        bindMovementKeys();
        render();
    }

    private void bindMovementKeys() {
        // Tombol gerak tetep kebaca walaupun fokusnya lagi di tombol Main Menu.
        InputMap movementKeys = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        for (Direction direction : Direction.values()) {
            String key = direction.name();
            movementKeys.put(KeyStroke.getKeyStroke(key), key);
            getActionMap().put(key, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    gameManager.enqueueCommand(new MoveCommand(direction));
                }
            });
        }

        movementKeys.put(KeyStroke.getKeyStroke("W"), Direction.UP.name());
        movementKeys.put(KeyStroke.getKeyStroke("A"), Direction.LEFT.name());
        movementKeys.put(KeyStroke.getKeyStroke("S"), Direction.DOWN.name());
        movementKeys.put(KeyStroke.getKeyStroke("D"), Direction.RIGHT.name());
    }

    private void render() {
        stopBoardTimer();
        removeAll();
        if (gameManager.getState() == GameState.MENU) {
            showMenu();
        } else {
            showWorld(gameManager.getWorld());
        }

        revalidate();
        repaint();
    }

    private void stopBoardTimer() {
        if (boardTimer != null) {
            boardTimer.stop();
            boardTimer = null;
        }
    }

    @Override
    public void removeNotify() {
        stopBoardTimer();
        super.removeNotify();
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


        char[][] displayedSymbols = world.copyMapSymbols();
        int height = displayedSymbols.length;
        int width = displayedSymbols[0].length;
        JLabel[][] cells = new JLabel[height][width];
        JPanel board = new JPanel(new GridLayout(height, width, 2, 2));
        board.setBackground(BACKGROUND);

        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                JLabel cell = new JLabel("", SwingConstants.CENTER);
                cell.setOpaque(true);
                cell.setForeground(TEXT);
                cell.setFont(cell.getFont().deriveFont(Font.BOLD, 15f));
                updateCell(cell, displayedSymbols[row][col]);
                cells[row][col] = cell;
                board.add(cell);
            }
        }
        add(board, BorderLayout.CENTER);


        // Tombol Main Menu ditampilkan di bawah gamemap, supaya pemain bisa balik ke menu utama kapan aja
        JButton menuButton = new JButton("Main Menu");
        menuButton.addActionListener(event -> {
            gameManager.backToMenu();
            render();
        });
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(menuButton, BorderLayout.WEST);
        JLabel controls = new JLabel("Arrow keys or WASD to move");
        controls.setForeground(TEXT);
        footer.add(controls, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        menuButton.requestFocusInWindow();

        boardTimer = new Timer(BOARD_REFRESH_MILLIS, event -> {
            char[][] nextSymbols = world.copyMapSymbols();
            updateBoard(cells, displayedSymbols, nextSymbols);
        });
        boardTimer.start();
    }

    private void updateBoard(JLabel[][] cells, char[][] displayedSymbols, char[][] nextSymbols) {
        // Cuma tile yang berubah yang digambar ulang, misalnya posisi player atau gate.
        for (int row = 0; row < nextSymbols.length; row++) {
            for (int col = 0; col < nextSymbols[row].length; col++) {
                char nextSymbol = nextSymbols[row][col];
                if (displayedSymbols[row][col] != nextSymbol) {
                    updateCell(cells[row][col], nextSymbol);
                    displayedSymbols[row][col] = nextSymbol;
                }
            }
        }
    }

    private void updateCell(JLabel cell, char symbol) {
        // Lantai sama tembok cukup dibedain dari warnanya.
        String cellText = String.valueOf(symbol);
        if (symbol == '.' || symbol == '#') {
            cellText = "";
        }
        cell.setText(cellText);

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
    }

    private JPanel buttonRow(JButton button, int alignment) {
        JPanel row = new JPanel(new FlowLayout(alignment, 0, 0));
        row.setOpaque(false);
        row.add(button);
        return row;
    }
}
