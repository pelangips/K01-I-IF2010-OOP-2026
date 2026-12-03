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
import core.WorldSnapshot;
import core.command.Command;
import core.command.DetonateCommand;
import core.command.MoveCommand;
import core.command.PlaceBombCommand;
import core.command.SelectBombCommand;
import exception.InvalidMapException;
import model.bomb.BombType;
import util.Direction;
import util.Position;

public final class GuiRenderer extends JPanel {

    private static final String MAP_PATH = "config/blue_resort.txt";
    private static final int BOARD_REFRESH_MILLIS = 33;
    private static final Color BACKGROUND = new Color(0xE8F3F3);
    private static final Color TEXT = new Color(0x173744);

    private final GameManager gameManager;
    private final Runnable onExit;
    private Timer boardTimer;
    private WorldSnapshot displayedWorld;

    public GuiRenderer(GameManager gameManager, Runnable onExit) {
        super(new BorderLayout(0, 16));
        this.gameManager = gameManager;
        this.onExit = onExit;

        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        setPreferredSize(new Dimension(660, 560));
        bindGameKeys();
        render();
    }

    private void bindGameKeys() {
        // Tombol gerak tetep kebaca walaupun fokusnya lagi di tombol Main Menu.
        InputMap movementKeys = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        for (Direction direction : Direction.values()) {
            bindCommand(direction.name(), new MoveCommand(direction));
        }

        movementKeys.put(KeyStroke.getKeyStroke("W"), Direction.UP.name());
        movementKeys.put(KeyStroke.getKeyStroke("A"), Direction.LEFT.name());
        movementKeys.put(KeyStroke.getKeyStroke("S"), Direction.DOWN.name());
        movementKeys.put(KeyStroke.getKeyStroke("D"), Direction.RIGHT.name());

        bindCommand("B", new PlaceBombCommand());
        bindCommand("1", new SelectBombCommand(BombType.NORMAL));
        bindCommand("2", new SelectBombCommand(BombType.PUMPED));
        bindCommand("3", new SelectBombCommand(BombType.REMOTE));
        bindCommand("Q", new DetonateCommand());
    }

    private void bindCommand(String key, Command command) {
        InputMap inputMap = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        inputMap.put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                gameManager.enqueueCommand(command);
            }
        });
    }

    private void render() {
        stopBoardTimer();
        displayedWorld = null;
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


        displayedWorld = world.snapshot();
        JLabel hud = new JLabel();
        hud.setForeground(TEXT);
        header.add(hud, BorderLayout.CENTER);

        JLabel message = new JLabel();
        message.setForeground(TEXT);
        header.add(message, BorderLayout.SOUTH);
        updateHud(hud, message, displayedWorld);
        add(header, BorderLayout.NORTH);

        char[][] symbols = displayedWorld.mapSymbols();
        int height = symbols.length;
        int width = symbols[0].length;
        JLabel[][] cells = new JLabel[height][width];
        JPanel board = new JPanel(new GridLayout(height, width, 2, 2));
        board.setBackground(BACKGROUND);

        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                JLabel cell = new JLabel("", SwingConstants.CENTER);
                cell.setOpaque(true);
                cell.setForeground(TEXT);
                cell.setFont(cell.getFont().deriveFont(Font.BOLD, 15f));
                boolean hasPlayer = playerAt(displayedWorld.playerPosition(), row, col);
                updateCell(cell, symbols[row][col], hasPlayer);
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
        JLabel controls = new JLabel("Arrows/WASD: move   B: place   1/2/3: select   Q: detonate");
        controls.setForeground(TEXT);
        footer.add(controls, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        menuButton.requestFocusInWindow();

        boardTimer = new Timer(BOARD_REFRESH_MILLIS, event -> {
            WorldSnapshot nextWorld = world.snapshot();
            updateBoard(cells, nextWorld);
            updateHud(hud, message, nextWorld);
            displayedWorld = nextWorld;
        });
        boardTimer.start();
    }

    private void updateHud(JLabel hud, JLabel message, WorldSnapshot world) {
        int minutes = world.remainingSeconds() / 60;
        int seconds = world.remainingSeconds() % 60;
        String statusText = String.format(
            "Lives %d    Score %d    Time %d:%02d    Bomb %s (%d/%d)",
            world.lives(), world.score(), minutes, seconds,
            world.selectedBombType(), world.availableBombs(), world.bombCapacity()
        );
        hud.setText(statusText);
        message.setText(world.message().isEmpty() ? " " : world.message());
    }

    private void updateBoard(JLabel[][] cells, WorldSnapshot nextWorld) {
        char[][] displayedSymbols = displayedWorld.mapSymbols();
        char[][] nextSymbols = nextWorld.mapSymbols();

        // Gambar ulang kalau isi tile berubah atau player pindah dari/ke tile itu.
        for (int row = 0; row < nextSymbols.length; row++) {
            for (int col = 0; col < nextSymbols[row].length; col++) {
                char nextSymbol = nextSymbols[row][col];
                boolean hadPlayer = playerAt(displayedWorld.playerPosition(), row, col);
                boolean hasPlayer = playerAt(nextWorld.playerPosition(), row, col);
                if (displayedSymbols[row][col] != nextSymbol || hadPlayer != hasPlayer) {
                    updateCell(cells[row][col], nextSymbol, hasPlayer);
                }
            }
        }
    }

    private boolean playerAt(Position position, int row, int col) {
        return position != null && position.row() == row + 1 && position.col() == col + 1;
    }

    private void updateCell(JLabel cell, char symbol, boolean hasPlayer) {
        // Lantai sama tembok cukup dibedain dari warnanya.
        String cellText = String.valueOf(symbol);
        if (symbol == '.' || symbol == '#') {
            cellText = "";
        }
        Color tileColor = switch (symbol) {
            case '#' -> new Color(0x244759);
            case 'W' -> new Color(0x9BD8E8);
            case 'D', 'R' -> new Color(0xDBC0A0);
            case 'G', 'g', 'S' -> new Color(0xF3D878);
            case 'X' -> new Color(0xA2DFB7);
            case 'o' -> new Color(0xC6CFEA);
            case 'O' -> new Color(0xE9B8A6);
            case 'r' -> new Color(0xC8B4E2);
            case '*' -> new Color(0xFFC785);
            case 'b', 'f', 's', 'd', 'h' -> new Color(0xB7E2AE);
            default -> new Color(0xF9FCFC);
        };

        String tileName = switch (symbol) {
            case '#' -> "Wall";
            case 'D' -> "Destructible block";
            case 'R' -> "Reinforced block";
            case 'W' -> "Water";
            case 'G' -> "Closed gate";
            case 'g' -> "Open gate";
            case 'S' -> "Switch";
            case 'X' -> "Exit";
            case 'o' -> "Normal Bomb";
            case 'O' -> "Pumped Bomb";
            case 'r' -> "Remote Bomb";
            case '*' -> "Explosion";
            case 'b' -> "Bomb Up";
            case 'f' -> "Fire Up";
            case 's' -> "Speed Up";
            case 'd' -> "Remote Detonator";
            case 'h' -> "Heart";
            default -> "Floor";
        };

        if (hasPlayer) {
            // Simbol bom tetep kelihatan pas baru dipasang di bawah player.
            if (symbol == 'o' || symbol == 'O' || symbol == 'r') {
                cellText = "P " + symbol;
            } else {
                cellText = "P";
                if (symbol != '*') {
                    tileColor = new Color(0xA2DFB7);
                }
            }
            tileName = "Player on " + tileName;
        }

        cell.setText(cellText);
        cell.setBackground(tileColor);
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
