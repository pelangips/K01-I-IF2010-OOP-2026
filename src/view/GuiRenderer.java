package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeListener;
import java.util.LinkedHashMap;
import java.util.Map;
import model.map.MapEditor;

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
    private static final int BOARD_REFRESH_MILLIS = 16;
    private static final Color TEXT = UiTheme.OUTLINE;
    private static final Color DIM = new Color(10, 30, 50, 90);

    private final GameManager gameManager;
    private final Runnable onExit;
    private final GameAudio gameAudio = new GameAudio();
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
    private BufferedImage backdrop;
    private boolean shadeBackdrop;

    public GuiRenderer(GameManager gameManager, Runnable onExit) {
        super(new BorderLayout(0, 12));
        this.gameManager = gameManager;
        this.onExit = onExit;

        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        setPreferredSize(new Dimension(960, 720));
        setMinimumSize(new Dimension(780, 615));
        bindGameKeys();
        render();
    }

    private ImageIcon scaledIcon(BufferedImage image, int width, int height, String description) {
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D canvas = scaled.createGraphics();
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        canvas.drawImage(image, 0, 0, width, height, null);
        canvas.dispose();
        return new ImageIcon(scaled, description);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int panelWidth = getWidth();
        int panelHeight = getHeight();
        if (panelWidth <= 0 || panelHeight <= 0) {
            return;
        }
        if (backdrop == null || backdrop.getWidth() != panelWidth || backdrop.getHeight() != panelHeight) {
            backdrop = createBackdrop(panelWidth, panelHeight);
        }
        graphics.drawImage(backdrop, 0, 0, null);
        if (shadeBackdrop) {
            graphics.setColor(DIM);
            graphics.fillRect(0, 0, panelWidth, panelHeight);
        }
    }

    private BufferedImage createBackdrop(int panelWidth, int panelHeight) {
        BufferedImage image = new BufferedImage(panelWidth, panelHeight, BufferedImage.TYPE_INT_RGB);
        BufferedImage background = GuiAssets.BACKGROUND;
        double scale = Math.max((double) panelWidth / background.getWidth(), (double) panelHeight / background.getHeight());
        int width = (int) Math.ceil(background.getWidth() * scale);
        int height = (int) Math.ceil(background.getHeight() * scale);
        Graphics2D canvas = image.createGraphics();
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        canvas.drawImage(background, (panelWidth - width) / 2, (panelHeight - height) / 2, width, height, null);
        canvas.dispose();
        return image;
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
        shadeBackdrop = state != GameState.MENU && state != GameState.PLAYING;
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
        gameAudio.start();
    }

    @Override
    public void removeNotify() {
        KeyboardFocusManager focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        focus.removeKeyEventDispatcher(movementRelease);
        focus.removePropertyChangeListener("focusedWindow", windowFocus);
        clearMovement();
        stopBoardTimer();
        gameAudio.stop();
        super.removeNotify();
    }

    private void showMenu() {

        GameButton startButton = new GameButton("Start Game", UiTheme.GREEN);

        startButton.addActionListener(event -> startGame());

        GameButton mapMakerButton = new GameButton("Map Maker", UiTheme.ORANGE);

        mapMakerButton.addActionListener(event -> showMapMaker());

        GameButton helpButton = new GameButton("How to Play", UiTheme.BLUE);

        helpButton.addActionListener(event -> showHowToPlay());

        GameButton exitButton = new GameButton("Exit", UiTheme.RED);

        exitButton.addActionListener(event -> onExit.run());

        JLabel feedback = label(" ", 13f, true);

        feedback.setHorizontalAlignment(SwingConstants.CENTER);

        feedback.setBackground(UiTheme.CREAM);

        feedback.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));

        bindMenuKeys(
            feedback,
            startButton,
            mapMakerButton,
            helpButton,
            exitButton
        );

        add(
            new MenuPanel(
                feedback,
                startButton,
                mapMakerButton,
                helpButton,
                exitButton
            ),
            BorderLayout.CENTER
        );

        SwingUtilities.invokeLater(startButton::requestFocusInWindow);
    }

    private void showMapMaker() {

        stopBoardTimer();
        clearMovement();
        removeAll();

        shadeBackdrop = true;

        MapEditor editor = new MapEditor();

        MapMakerPanel mapMakerPanel =
            new MapMakerPanel(
                editor,

                // Kembali ke Main Menu.
                () -> render(),

                // Memulai permainan dengan custom map.
                this::startGameFromMap
            );

        add(
            mapMakerPanel,
            BorderLayout.CENTER
        );

        revalidate();
        repaint();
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
        JButton resumeButton = new GameButton("Resume", UiTheme.GREEN);
        resumeButton.addActionListener(event -> togglePause());

        int remainingSeconds = gameManager.getWorld().getRemainingSeconds();
        String timeLeft = "Time left " + formatTime(remainingSeconds);
        showOptions("Paused", timeLeft, UiTheme.BLUE, '\0', resumeButton, restartButton(), mainMenuButton());
    }

    private void showGameOver(GameState result) {
        GameWorld world = gameManager.getWorld();
        String details = "Final score " + world.getFinalScore(result);
        if (result == GameState.WIN) {
            showOptions("You Win", details, UiTheme.GREEN, 'P', restartButton(), mainMenuButton());
        } else {
            String reason = world.getRemainingSeconds() == 0 ? "Time's up." : "No lives left.";
            showOptions("Game Over", reason + " " + details, UiTheme.RED, 'E', restartButton(), mainMenuButton());
        }
    }

    private void showOptions(String title, String details, Color accent, char mascot, JButton... buttons) {
        JPanel menu = new CardPanel(new BorderLayout(0, 18), accent);
        JPanel titleBlock = new JPanel(new BorderLayout(0, 2));
        titleBlock.setOpaque(false);
        JLabel heading = heading(title, accent, 44f);
        if (mascot != '\0') {
            JLabel illustration = new JLabel(scaledIcon(GuiAssets.spriteImage(mascot), 78, 78, ""));
            titleBlock.add(illustration, BorderLayout.NORTH);
        }
        titleBlock.add(heading, BorderLayout.CENTER);
        JLabel description = label(details, 15f, false);
        description.setHorizontalAlignment(SwingConstants.CENTER);
        titleBlock.add(description, BorderLayout.SOUTH);
        menu.add(titleBlock, BorderLayout.NORTH);
        menu.add(buttonRows(buttons), BorderLayout.CENTER);
        showCentered(menu);

        // Panel perlu terpasang dulu supaya tombol pertama bisa nerima fokus keyboard.
        SwingUtilities.invokeLater(buttons[0]::requestFocusInWindow);
    }

    private void showHowToPlay() {
        removeAll();
        shadeBackdrop = true;
        JPanel help = new CardPanel(new BorderLayout(0, 14), UiTheme.BLUE);
        help.add(heading("How to Play", UiTheme.BLUE, 38f), BorderLayout.NORTH);

        JPanel instructions = new JPanel(new GridLayout(0, 1, 0, 4));
        instructions.setOpaque(false);
        char[] icons = {'X', 'P', 'o', 'd', 'W', 'S', '!', 'L', 'o'};
        String[] lines = {
            "Defeat every enemy and the boss, then reach the exit.",
            "Move with the arrow keys or WASD. Hold a key to keep walking.",
            "B places a bomb. 1 / 2 / 3 selects Normal, Pumped, or Remote.",
            "Collect a Remote Detonator to unlock Remote Bomb. Q detonates.",
            "You can walk through shallow water, but you move 50% slower.",
            "Step on a Switch to open or close every Gate.",
            "Move away from tiles marked ! before the attack lands.",
            "Bomb Leviathan while it glows after Tail Splash or Tsunami.",
            "Walk into a stationary bomb to kick it; it slides until blocked."
        };
        for (int i = 0; i < lines.length; i++) {
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.add(new JLabel(scaledIcon(GuiAssets.spriteImage(icons[i]), 30, 30, "")), BorderLayout.WEST);
            row.add(label(lines[i], 14f, false), BorderLayout.CENTER);
            instructions.add(row);
        }

        JButton backButton = mainMenuButton();
        help.add(instructions, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.setOpaque(false);
        if (gameAudio.hasDemoMusic()) {
            JLabel credit = label("Demo music: Gelato Beach from Super Mario Sunshine Original Soundtrack (Nintendo)", 12f, false);
            credit.setHorizontalAlignment(SwingConstants.CENTER);
            footer.add(credit, BorderLayout.NORTH);
        }
        footer.add(buttonRows(backButton), BorderLayout.CENTER);
        help.add(footer, BorderLayout.SOUTH);
        showCentered(help);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(backButton::requestFocusInWindow);
    }

    private JLabel heading(String text, Color fill, float size) {
        JLabel title = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D canvas = (Graphics2D) graphics.create();
                UiTheme.smooth(canvas);
                FontMetrics metrics = canvas.getFontMetrics(getFont());
                float x = (getWidth() - metrics.stringWidth(getText())) / 2f;
                float y = (getHeight() - metrics.getHeight()) / 2f + metrics.getAscent();
                UiTheme.outlinedText(canvas, getText(), getFont(), x, y + 2, fill, 6);
                canvas.dispose();
            }
        };
        title.setFont(UiTheme.bold(size));
        title.setBorder(BorderFactory.createEmptyBorder(2, 7, 5, 7));
        return title;
    }

    private void showCentered(JPanel panel) {
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(panel);
        add(center, BorderLayout.CENTER);
    }

    private JButton restartButton() {
        JButton button = new GameButton("Restart", UiTheme.ORANGE);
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
        JButton button = new GameButton("Main Menu", UiTheme.TEAL);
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
        startGame(MAP_PATH);
    }

    /**
     * Starts a saved custom map from the Map Maker screen.
     * Callers may invoke this from any thread; Swing rendering is moved
     * onto the Event Dispatch Thread.
     */
    public void startGameFromMap(String mapPath) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> startGameFromMap(mapPath));
            return;
        }
        startGame(mapPath);
    }

    private void startGame(String mapPath) {
        try {
            gameManager.startGame(mapPath);
            render();
        } catch (InvalidMapException exception) {
            showMapError("Cannot start selected map", exception);
        }
    }

    private void showMapError(String title, InvalidMapException exception) {
        JOptionPane.showMessageDialog(this, exception.getMessage(), title, JOptionPane.ERROR_MESSAGE);
    }

    private void showWorld(GameWorld world) {
        WorldSnapshot snapshot = world.snapshot();
        gameAudio.resetEvents(snapshot.soundEvents());
        SpriteBoard board = new SpriteBoard(snapshot);
        add(board, BorderLayout.CENTER);

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        HudBar hud = new HudBar(snapshot);
        header.add(hud, BorderLayout.NORTH);

        JLabel message = new JLabel(" ") {
            @Override
            protected void paintComponent(Graphics graphics) {
                if (!getText().isBlank()) {
                    Graphics2D canvas = (Graphics2D) graphics.create();
                    UiTheme.smooth(canvas);
                    UiTheme.cartoonBox(canvas, 2, 1, getWidth() - 4, getHeight() - 5,
                        getHeight(), UiTheme.YELLOW, 3);
                    canvas.dispose();
                }
                super.paintComponent(graphics);
            }
        };
        message.setFont(UiTheme.bold(13f));
        message.setForeground(TEXT);
        message.setBorder(BorderFactory.createEmptyBorder(3, 16, 5, 16));
        JPanel messageRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        messageRow.setOpaque(false);
        messageRow.add(message);
        header.add(messageRow, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        GameButton pause = new GameButton("Pause", UiTheme.BLUE).small();
        pause.addActionListener(event -> togglePause());
        add(new FooterBar(pause), BorderLayout.SOUTH);
        SwingUtilities.invokeLater(pause::requestFocusInWindow);

        updateStatus(snapshot, message);
        boardTimer = new Timer(BOARD_REFRESH_MILLIS, event -> {
            if (gameManager.getState() != GameState.PLAYING) {
                render();
                return;
            }

            WorldSnapshot next = world.snapshot();
            gameAudio.playEffects(next.soundEvents());
            board.updateWorld(next);
            hud.updateWorld(next);
            updateStatus(next, message);
        });
        boardTimer.start();
    }

    private void updateStatus(WorldSnapshot snapshot, JLabel message) {
        String status = snapshot.message();
        if (snapshot.bossVulnerable()) {
            status = ("Leviathan is vulnerable. " + status).stripTrailing();
        }
        String text = status.isEmpty() ? " " : status;
        if (!message.getText().equals(text)) {
            message.setText(text);
            message.setToolTipText(status.isEmpty() ? null : status);
        }
    }

    private String formatTime(int remainingSeconds) {
        int minutes = remainingSeconds / 60;
        int seconds = remainingSeconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    private JLabel label(String text, float size, boolean bold) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(bold ? UiTheme.bold(size) : UiTheme.medium(size));
        return label;
    }

    private JPanel buttonRows(JButton... buttons) {
        JPanel rows = new JPanel(new GridLayout(0, 1, 0, 9));
        rows.setOpaque(false);
        for (JButton button : buttons) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            row.setOpaque(false);
            row.add(button);
            rows.add(row);
        }
        return rows;
    }
}
