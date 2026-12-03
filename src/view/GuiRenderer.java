package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeListener;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.ImageIcon;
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

public final class GuiRenderer extends JPanel {

    private static final String MAP_PATH = "config/blue_resort.txt";
    private static final int BOARD_REFRESH_MILLIS = 33;
    private static final Color TEXT = new Color(0x173744);
    private static final Color MUTED_TEXT = new Color(0x45606B);
    private static final Color CREAM = new Color(0xFFF5DD);
    private static final Color GOLD = new Color(0xFFD34A);
    private static final Color FOCUS = new Color(0x145A85);

    private final GameManager gameManager;
    private final Runnable onExit;
    private final ImageIcon logo;
    private final Map<Integer, Direction> heldKeys = new LinkedHashMap<>();
    private final KeyEventDispatcher movementRelease = event -> {
        if (event.getID() == KeyEvent.KEY_RELEASED) {
            releaseMovement(event.getKeyCode());
        }
        return false;
    };
    private final PropertyChangeListener windowFocus = event -> {
        if (event.getOldValue() == SwingUtilities.getWindowAncestor(this)) {
            clearMovement();
        }
    };
    private Timer boardTimer;

    public GuiRenderer(GameManager gameManager, Runnable onExit) {
        super(new BorderLayout(0, 12));
        this.gameManager = gameManager;
        this.onExit = onExit;
        BufferedImage logoImage = new BufferedImage(525, 221, BufferedImage.TYPE_INT_ARGB);
        Graphics2D canvas = logoImage.createGraphics();
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        canvas.drawImage(GuiAssets.LOGO, 0, 0, logoImage.getWidth(), logoImage.getHeight(), null);
        canvas.dispose();
        logo = new ImageIcon(logoImage, "Nangor Blast: Blue Resort");

        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        setPreferredSize(new Dimension(960, 720));
        setMinimumSize(new Dimension(780, 615));
        bindGameKeys();
        render();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        BufferedImage background = GuiAssets.BACKGROUND;
        double scale = Math.max((double) getWidth() / background.getWidth(),
            (double) getHeight() / background.getHeight());
        int width = (int) Math.ceil(background.getWidth() * scale);
        int height = (int) Math.ceil(background.getHeight() * scale);
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        canvas.drawImage(background, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
        canvas.dispose();
    }

    private void bindGameKeys() {
        for (Direction direction : Direction.values()) {
            bindMovement(direction.name(), direction);
        }

        bindMovement("W", Direction.UP);
        bindMovement("A", Direction.LEFT);
        bindMovement("S", Direction.DOWN);
        bindMovement("D", Direction.RIGHT);

        bindCommand("B", new PlaceBombCommand());
        bindCommand("1", new SelectBombCommand(BombType.NORMAL));
        bindCommand("2", new SelectBombCommand(BombType.PUMPED));
        bindCommand("3", new SelectBombCommand(BombType.REMOTE));
        bindCommand("Q", new DetonateCommand());

        // Esc diproses pas dilepas supaya ditahan sekali ga bolak-balik pause/resume.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released ESCAPE"), "togglePause");
        getActionMap().put("togglePause", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                togglePause();
            }
        });
    }

    private void bindMovement(String key, Direction direction) {
        KeyStroke press = KeyStroke.getKeyStroke(key);
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(press, key);
        Command step = new MoveCommand(direction);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (gameManager.getState() == GameState.PLAYING
                        && heldKeys.putIfAbsent(press.getKeyCode(), direction) == null) {
                    // Antrekan langkah pertama agar ketukan yang sangat pendek tetap dibaca.
                    gameManager.enqueueCommand(step);
                    gameManager.setHeldDirection(direction);
                }
            }
        });
    }

    private void releaseMovement(int keyCode) {
        if (heldKeys.remove(keyCode) == null) {
            return;
        }
        Direction current = null;
        for (Direction held : heldKeys.values()) {
            current = held;
        }
        gameManager.setHeldDirection(current);
    }

    private void clearMovement() {
        heldKeys.clear();
        gameManager.setHeldDirection(null);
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
        clearMovement();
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
    public void addNotify() {
        super.addNotify();
        KeyboardFocusManager focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        focus.addKeyEventDispatcher(movementRelease);
        focus.addPropertyChangeListener("focusedWindow", windowFocus);
    }

    @Override
    public void removeNotify() {
        KeyboardFocusManager focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        focus.removeKeyEventDispatcher(movementRelease);
        focus.removePropertyChangeListener("focusedWindow", windowFocus);
        clearMovement();
        stopBoardTimer();
        super.removeNotify();
    }

    private void showMenu() {
        JButton startButton = button("Start Game", true, 218);
        startButton.addActionListener(event -> startGame());

        JButton helpButton = button("How to Play", false, 218);
        helpButton.addActionListener(event -> showHowToPlay());

        JButton exitButton = button("Exit", false, 218);
        exitButton.addActionListener(event -> onExit.run());

        JPanel menu = new JPanel(new BorderLayout(0, 20));
        menu.setOpaque(false);
        menu.add(new JLabel(logo, SwingConstants.CENTER), BorderLayout.NORTH);
        menu.add(buttonRows(startButton, helpButton, exitButton), BorderLayout.CENTER);
        JLabel feedback = label(" ", 13f, true);
        feedback.setHorizontalAlignment(SwingConstants.CENTER);
        feedback.setBackground(CREAM);
        feedback.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        menu.add(feedback, BorderLayout.SOUTH);
        bindMenuKeys(feedback, startButton, helpButton, exitButton);
        showCentered(menu);
        SwingUtilities.invokeLater(startButton::requestFocusInWindow);
    }

    private void bindMenuKeys(JLabel feedback, JButton... options) {
        for (int index = 0; index < options.length; index++) {
            JButton button = options[index];
            JButton previous = options[(index + options.length - 1) % options.length];
            JButton next = options[(index + 1) % options.length];
            button.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent event) {
                    if (event.isAltDown() || event.isControlDown() || event.isMetaDown()) {
                        return;
                    }
                    switch (event.getKeyCode()) {
                        case KeyEvent.VK_UP -> previous.requestFocusInWindow();
                        case KeyEvent.VK_DOWN -> next.requestFocusInWindow();
                        case KeyEvent.VK_ENTER -> button.doClick(0);
                        case KeyEvent.VK_SPACE, KeyEvent.VK_TAB, KeyEvent.VK_SHIFT, KeyEvent.VK_CONTROL,
                             KeyEvent.VK_ALT, KeyEvent.VK_META -> { return; }
                        default -> {
                            feedback.setText("Invalid key. Use the arrow keys or Tab, then press Enter.");
                            feedback.setOpaque(true);
                            event.consume();
                            return;
                        }
                    }
                    feedback.setText(" ");
                    feedback.setOpaque(false);
                    event.consume();
                }
            });
        }
    }

    private void showPauseMenu() {
        JButton resumeButton = button("Resume", true, 218);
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
        JPanel menu = surface(new BorderLayout(0, 18), 26, 38);
        JPanel titleBlock = new JPanel(new BorderLayout(0, 2));
        titleBlock.setOpaque(false);
        titleBlock.add(heading(title), BorderLayout.NORTH);
        JLabel description = label(details, 15f, false);
        description.setHorizontalAlignment(SwingConstants.CENTER);
        titleBlock.add(description, BorderLayout.CENTER);
        menu.add(titleBlock, BorderLayout.NORTH);
        menu.add(buttonRows(buttons), BorderLayout.CENTER);
        showCentered(menu);

        // Panel perlu terpasang dulu supaya tombol pertama bisa nerima fokus keyboard.
        SwingUtilities.invokeLater(buttons[0]::requestFocusInWindow);
    }

    private void showHowToPlay() {
        removeAll();
        JPanel help = surface(new BorderLayout(0, 16), 24, 32);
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
            instructions.add(label(line, 14f, false));
        }

        JButton backButton = mainMenuButton();
        help.add(instructions, BorderLayout.CENTER);
        help.add(buttonRows(backButton), BorderLayout.SOUTH);
        showCentered(help);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(backButton::requestFocusInWindow);
    }

    private JLabel heading(String text) {
        JLabel title = label(text, 36f, true);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        return title;
    }

    private void showCentered(JPanel panel) {
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(panel);
        add(center, BorderLayout.CENTER);
    }

    private JButton restartButton() {
        JButton button = button("Restart", false, 218);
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
        JButton button = button("Main Menu", false, 218);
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
        WorldSnapshot snapshot = world.snapshot();
        SpriteBoard board = new SpriteBoard(snapshot);
        add(board, BorderLayout.CENTER);

        JPanel header = surface(new BorderLayout(0, 6), 9, 16);
        JPanel titleRow = new JPanel(new BorderLayout(16, 0));
        titleRow.setOpaque(false);
        titleRow.add(label("Blue Resort", 21f, true), BorderLayout.WEST);
        JLabel message = label("", 13f, false);
        message.setHorizontalAlignment(SwingConstants.RIGHT);
        titleRow.add(message, BorderLayout.CENTER);
        header.add(titleRow, BorderLayout.NORTH);

        JPanel metrics = new JPanel(new GridLayout(1, 0, 12, 0));
        metrics.setOpaque(false);
        JLabel lives = addMetric(metrics, "Lives");
        JLabel score = addMetric(metrics, "Score");
        JLabel time = addMetric(metrics, "Time left");
        JLabel bomb = addMetric(metrics, "Selected bomb");
        JLabel enemies = addMetric(metrics, "Enemies left");
        JLabel boss = addMetric(metrics, "Leviathan");
        header.add(metrics, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        JButton pause = button("Pause", false, 105);
        pause.addActionListener(event -> togglePause());
        JPanel footer = surface(new BorderLayout(18, 0), 5, 9);
        footer.add(pause, BorderLayout.WEST);
        JLabel controls = label("Arrows/WASD  Move     B  Place     1/2/3  Select     Q  Detonate     Esc  Pause", 13f, false);
        footer.add(controls, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        SwingUtilities.invokeLater(pause::requestFocusInWindow);

        updateHud(snapshot, lives, score, time, bomb, enemies, boss, message);
        boardTimer = new Timer(BOARD_REFRESH_MILLIS, event -> {
            if (gameManager.getState() != GameState.PLAYING) {
                render();
                return;
            }

            WorldSnapshot next = world.snapshot();
            board.updateWorld(next);
            updateHud(next, lives, score, time, bomb, enemies, boss, message);
        });
        boardTimer.start();
    }

    private JLabel addMetric(JPanel metrics, String title) {
        JPanel metric = new JPanel(new BorderLayout());
        metric.setOpaque(false);
        JLabel caption = label(title, 11f, false);
        caption.setForeground(MUTED_TEXT);
        JLabel value = label("", 14f, true);
        caption.setLabelFor(value);
        metric.add(caption, BorderLayout.NORTH);
        metric.add(value, BorderLayout.CENTER);
        metrics.add(metric);
        return value;
    }

    private void updateHud(WorldSnapshot snapshot, JLabel lives, JLabel score, JLabel time, JLabel bomb,
                           JLabel enemies, JLabel boss, JLabel message) {
        lives.setText(Integer.toString(snapshot.lives()));
        score.setText(Integer.toString(snapshot.score()));
        time.setText(formatTime(snapshot.remainingSeconds()));
        String bombName = switch (snapshot.selectedBombType()) {
            case NORMAL -> "Normal";
            case PUMPED -> "Pumped";
            case REMOTE -> "Remote";
        };
        bomb.setText(String.format("%s %d/%d", bombName, snapshot.availableBombs(), snapshot.bombCapacity()));
        enemies.setText(Integer.toString(snapshot.remainingEnemies()));
        boss.setText(snapshot.bossHealth() > 0 ? snapshot.bossHealth() + " HP" : "Defeated");
        String status = snapshot.message();
        if (snapshot.bossVulnerable()) {
            status = ("Leviathan is vulnerable. " + status).stripTrailing();
        }
        message.setText(status);
        message.setToolTipText(status.isEmpty() ? null : status);
    }

    private String formatTime(int remainingSeconds) {
        int minutes = remainingSeconds / 60;
        int seconds = remainingSeconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    private JLabel label(String text, float size, boolean bold) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont((bold ? GuiAssets.BOLD : GuiAssets.MEDIUM).deriveFont(size));
        return label;
    }

    private JPanel buttonRows(JButton... buttons) {
        JPanel rows = new JPanel(new GridLayout(0, 1, 0, 8));
        rows.setOpaque(false);
        for (JButton button : buttons) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            row.setOpaque(false);
            row.add(button);
            rows.add(row);
        }
        return rows;
    }

    private JPanel surface(LayoutManager layout, int vertical, int horizontal) {
        JPanel surface = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D canvas = (Graphics2D) graphics.create();
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                canvas.setColor(CREAM);
                canvas.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                canvas.dispose();
            }
        };
        surface.setOpaque(false);
        surface.setBorder(BorderFactory.createEmptyBorder(vertical, horizontal, vertical, horizontal));
        return surface;
    }

    private JButton button(String text, boolean primary, int width) {
        Color fill = primary ? GOLD : Color.WHITE;
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D canvas = (Graphics2D) graphics.create();
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color color = fill;
                if (getModel().isArmed()) {
                    color = primary ? new Color(0xEEB82E) : new Color(0xC9EAF4);
                } else if (getModel().isRollover()) {
                    color = primary ? new Color(0xFFE484) : new Color(0xE7F6FA);
                }
                canvas.setColor(color);
                canvas.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 13, 13);
                canvas.setColor(TEXT);
                canvas.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 13, 13);
                if (hasFocus()) {
                    canvas.setColor(FOCUS);
                    canvas.drawRoundRect(4, 4, getWidth() - 9, getHeight() - 9, 8, 8);
                }
                canvas.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(GuiAssets.BOLD.deriveFont(15f));
        button.setForeground(TEXT);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setPreferredSize(new Dimension(width, 42));
        return button;
    }
}
