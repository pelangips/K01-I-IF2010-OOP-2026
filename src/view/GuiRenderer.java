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

        // Esc diproses pas dilepas supaya ditahan sekali ga bolak-balik pause/resume.
        movementKeys.put(KeyStroke.getKeyStroke("released ESCAPE"), "togglePause");
        getActionMap().put("togglePause", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                togglePause();
            }
        });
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
        GameState state = gameManager.getState();
        switch (state) {
            case MENU -> showMenu();
            case PLAYING -> showWorld(gameManager.getWorld());
            case PAUSED -> showPauseMenu();
            case WIN, LOSE -> showGameOver(state);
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
        JButton startButton = new JButton("Start Game");
        startButton.addActionListener(event -> startGame());

        JButton helpButton = new JButton("How to Play");
        helpButton.addActionListener(event -> showHowToPlay());

        JButton exitButton = new JButton("Exit");
        exitButton.addActionListener(event -> onExit.run());

        showOptions("Nangor Blast", "", startButton, helpButton, exitButton);
    }

    private void showPauseMenu() {
        JButton resumeButton = new JButton("Resume");
        resumeButton.addActionListener(event -> togglePause());

        int remainingSeconds = gameManager.getWorld().getRemainingSeconds();
        String timeLeft = "Time left " + formatTime(remainingSeconds);
        showOptions("Paused", timeLeft, resumeButton, restartButton(), mainMenuButton());
    }

    private void showGameOver(GameState result) {
        GameWorld world = gameManager.getWorld();
        String details = "Final score " + world.getFinalScore(result);
        if (result == GameState.WIN) {
            showOptions("You Win", details, restartButton(), mainMenuButton());
        } else {
            String reason = world.getRemainingSeconds() == 0 ? "Time's up." : "No lives left.";
            showOptions("Game Over", reason + " " + details, restartButton(), mainMenuButton());
        }
    }

    private void showOptions(String title, String details, JButton... buttons) {
        JPanel menu = new JPanel(new BorderLayout(0, 16));
        menu.setOpaque(false);
        menu.add(heading(title), BorderLayout.NORTH);

        JPanel options = new JPanel(new GridLayout(0, 1, 0, 8));
        options.setOpaque(false);

        if (!details.isEmpty()) {
            JLabel description = new JLabel(details, SwingConstants.CENTER);
            description.setForeground(TEXT);
            options.add(description);
        }

        for (JButton button : buttons) {
            options.add(buttonRow(button, FlowLayout.CENTER));
        }

        menu.add(options, BorderLayout.CENTER);
        showCentered(menu);

        // Panel perlu terpasang dulu supaya tombol pertama bisa nerima fokus keyboard.
        SwingUtilities.invokeLater(buttons[0]::requestFocusInWindow);
    }

    private void showHowToPlay() {
        removeAll();
        JPanel help = new JPanel(new BorderLayout(0, 16));
        help.setOpaque(false);
        help.add(heading("How to Play"), BorderLayout.NORTH);

        JPanel instructions = new JPanel(new GridLayout(0, 1, 0, 8));
        instructions.setOpaque(false);

        String[] lines = {
            "Defeat the enemies and boss, then reach the exit.",
            "Arrow keys or WASD  -  Move",
            "B  -  Place a bomb",
            "1 / 2 / 3  -  Select Normal / Pumped / Remote Bomb",
            "Q  -  Detonate your active Remote Bombs",
            "Esc  -  Pause or resume",
            "Collect a Remote Detonator to unlock Remote Bomb."
        };

        for (String line : lines) {
            JLabel instruction = new JLabel(line);
            instruction.setForeground(TEXT);
            instructions.add(instruction);
        }

        JButton backButton = mainMenuButton();
        help.add(instructions, BorderLayout.CENTER);
        help.add(buttonRow(backButton, FlowLayout.CENTER), BorderLayout.SOUTH);
        showCentered(help);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(backButton::requestFocusInWindow);
    }

    private JLabel heading(String text) {
        JLabel title = new JLabel(text, SwingConstants.CENTER);
        title.setForeground(TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 42f));
        return title;
    }

    private void showCentered(JPanel panel) {
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(panel);
        add(center, BorderLayout.CENTER);
    }

    private JButton restartButton() {
        JButton button = new JButton("Restart");
        button.addActionListener(event -> {
            try {
                gameManager.restart();
                render();
            } catch (InvalidMapException exception) {
                showMapError("Cannot restart Blue Resort", exception);
            }
        });
        return button;
    }

    private JButton mainMenuButton() {
        JButton button = new JButton("Main Menu");
        button.addActionListener(event -> {
            gameManager.backToMenu();
            render();
        });
        return button;
    }

    private void togglePause() {
        GameState state = gameManager.getState();
        if (state == GameState.PLAYING) {
            gameManager.pause();
        } else if (state == GameState.PAUSED) {
            gameManager.resume();
        } else {
            return;
        }
        render();
    }

    private void startGame() {
        try {
            gameManager.startGame(MAP_PATH);
            render();
        } catch (InvalidMapException exception) {
            showMapError("Cannot start Blue Resort", exception);
        }
    }

    private void showMapError(String title, InvalidMapException exception) {
        JOptionPane.showMessageDialog(this, exception.getMessage(), title, JOptionPane.ERROR_MESSAGE);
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
        char[][] effects = displayedWorld.bossEffects();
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
                updateCell(cell, symbols[row][col], effects[row][col], hasPlayer);
                cells[row][col] = cell;
                board.add(cell);
            }
        }
        add(board, BorderLayout.CENTER);


        JButton pauseButton = new JButton("Pause");
        pauseButton.addActionListener(event -> togglePause());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(pauseButton, BorderLayout.WEST);
        JLabel controls = new JLabel("Arrows/WASD: move   B: place   1/2/3: select   Q: detonate   Esc: pause");
        controls.setForeground(TEXT);
        footer.add(controls, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        pauseButton.requestFocusInWindow();

        boardTimer = new Timer(BOARD_REFRESH_MILLIS, event -> {
            if (gameManager.getState() != GameState.PLAYING) {
                render();
                return;
            }

            WorldSnapshot nextWorld = world.snapshot();
            updateBoard(cells, nextWorld);
            updateHud(hud, message, nextWorld);
            displayedWorld = nextWorld;
        });
        boardTimer.start();
    }

    private void updateHud(JLabel hud, JLabel message, WorldSnapshot world) {
        String statusText = String.format(
            "Lives %d    Score %d    Time %s    Bomb %s (%d/%d)",
            world.lives(), world.score(), formatTime(world.remainingSeconds()),
            world.selectedBombType(), world.availableBombs(), world.bombCapacity()
        );
        if (world.bossHealth() > 0) {
            statusText += "    Leviathan HP " + world.bossHealth();
            if (world.bossVulnerable()) {
                statusText += " (vulnerable)";
            }
        }
        hud.setText(statusText);
        message.setText(world.message().isEmpty() ? " " : world.message());
    }

    private String formatTime(int remainingSeconds) {
        int minutes = remainingSeconds / 60;
        int seconds = remainingSeconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    private void updateBoard(JLabel[][] cells, WorldSnapshot nextWorld) {
        char[][] displayedSymbols = displayedWorld.mapSymbols();
        char[][] nextSymbols = nextWorld.mapSymbols();
        char[][] displayedEffects = displayedWorld.bossEffects();
        char[][] nextEffects = nextWorld.bossEffects();

        // Gambar ulang kalau isi tile berubah atau player pindah dari/ke tile itu.
        for (int row = 0; row < nextSymbols.length; row++) {
            for (int col = 0; col < nextSymbols[row].length; col++) {
                char nextSymbol = nextSymbols[row][col];
                char nextEffect = nextEffects[row][col];
                boolean hadPlayer = playerAt(displayedWorld.playerPosition(), row, col);
                boolean hasPlayer = playerAt(nextWorld.playerPosition(), row, col);
                if (displayedSymbols[row][col] != nextSymbol
                        || displayedEffects[row][col] != nextEffect || hadPlayer != hasPlayer) {
                    updateCell(cells[row][col], nextSymbol, nextEffect, hasPlayer);
                }
            }
        }
    }

    private boolean playerAt(Position position, int row, int col) {
        return position != null && position.row() == row + 1 && position.col() == col + 1;
    }

    private void updateCell(JLabel cell, char symbol, char effect, boolean hasPlayer) {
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
            case 'E' -> new Color(0xF4BEA4);
            case 'L' -> new Color(0xEAB4C1);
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
            case 'E' -> "Enemy";
            case 'L' -> "Leviathan";
            case 'b' -> "Bomb Up";
            case 'f' -> "Fire Up";
            case 's' -> "Speed Up";
            case 'd' -> "Remote Detonator";
            case 'h' -> "Heart";
            default -> "Floor";
        };

        if (hasPlayer) {
            // Bom dan musuh masih bisa kelihatan di tile yang sama dengan player.
            if (symbol == 'o' || symbol == 'O' || symbol == 'r' || symbol == 'E') {
                cellText = "P " + symbol;
            } else {
                cellText = "P";
                if (symbol != '*') {
                    tileColor = new Color(0xA2DFB7);
                }
            }
            tileName = "Player on " + tileName;
        }

        // Warning ditumpuk di atas tile, jadi player dan bomnya masih kelihatan.
        if (effect == '!') {
            cellText += "!";
            tileColor = new Color(0xFFE28C);
            tileName += ", boss warning";
        } else if (effect == '~' || effect == 'u') {
            if (effect == 'u') {
                cellText += "u";
                tileName += ", bubble";
            } else {
                cellText += "~";
                tileName += ", boss attack";
            }
            tileColor = new Color(0x95C9E8);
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
