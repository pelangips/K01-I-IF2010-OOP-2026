package view;

import java.awt.BorderLayout;
import java.awt.BasicStroke;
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
import java.awt.geom.RoundRectangle2D;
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
    private static final int BOARD_REFRESH_MILLIS = 16;
    private static final Color TEXT = new Color(0x19334B);
    private static final Color CREAM = new Color(0xFFF8E8);
    private static final Color GOLD = new Color(0xFFE091);
    private static final Color SHADOW = new Color(16, 39, 64, 70);

    private enum ButtonTone {
        GREEN(0x65CF9A, 0x153C32), BLUE(0x2759B7, 0xFFFFFF), RED(0xB93449, 0xFFFFFF),
        ORANGE(0xF3A65C, 0x49290E), TEAL(0x17677E, 0xFFFFFF);

        final Color fill;
        final Color text;
        final Color hover;

        ButtonTone(int fill, int text) {
            this.fill = new Color(fill);
            this.text = new Color(text);
            hover = new Color(Math.min(255, this.fill.getRed() + 11), Math.min(255, this.fill.getGreen() + 11),
                Math.min(255, this.fill.getBlue() + 11));
        }
    }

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
    private BufferedImage backdrop;
    private boolean shadeBackdrop;
    private boolean menuScenery;

    public GuiRenderer(GameManager gameManager, Runnable onExit) {
        super(new BorderLayout(0, 12));
        this.gameManager = gameManager;
        this.onExit = onExit;
        logo = scaledIcon(GuiAssets.LOGO, 525, 221, "Nangor Blast: Blue Resort");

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
            graphics.setColor(new Color(12, 34, 64, 86));
            graphics.fillRect(0, 0, panelWidth, panelHeight);
        } else if (menuScenery) {
            Graphics2D canvas = (Graphics2D) graphics.create();
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            canvas.drawImage(GuiAssets.spriteImage('P'), panelWidth / 8, panelHeight - 122, 72, 72, null);
            canvas.drawImage(GuiAssets.spriteImage('E'), panelWidth * 7 / 8 - 42, panelHeight - 92, 63, 63, null);
            canvas.dispose();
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
        menuScenery = state == GameState.MENU;
        shadeBackdrop = !menuScenery && state != GameState.PLAYING;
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
        JButton startButton = button("Start Game", ButtonTone.GREEN, 218);
        startButton.addActionListener(event -> startGame());

        JButton helpButton = button("How to Play", ButtonTone.BLUE, 218);
        helpButton.addActionListener(event -> showHowToPlay());

        JButton exitButton = button("Exit", ButtonTone.RED, 218);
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
        JButton resumeButton = button("Resume", ButtonTone.GREEN, 218);
        resumeButton.addActionListener(event -> togglePause());

        int remainingSeconds = gameManager.getWorld().getRemainingSeconds();
        String timeLeft = "Time left " + formatTime(remainingSeconds);
        showOptions("Paused", timeLeft, ButtonTone.BLUE, '\0', resumeButton, restartButton(), mainMenuButton());
    }

    private void showGameOver(GameState result) {
        GameWorld world = gameManager.getWorld();
        String details = "Final score " + world.getFinalScore(result);
        if (result == GameState.WIN) {
            showOptions("You Win", details, ButtonTone.GREEN, 'P', restartButton(), mainMenuButton());
        } else {
            String reason = world.getRemainingSeconds() == 0 ? "Time's up." : "No lives left.";
            showOptions("Game Over", reason + " " + details, ButtonTone.RED, 'E', restartButton(), mainMenuButton());
        }
    }

    private void showOptions(String title, String details, ButtonTone tone, char mascot, JButton... buttons) {
        JPanel menu = surface(new BorderLayout(0, 18), 28, 42, tone.fill);
        JPanel titleBlock = new JPanel(new BorderLayout(0, 2));
        titleBlock.setOpaque(false);
        JLabel heading = heading(title);
        heading.setForeground(tone == ButtonTone.GREEN ? tone.text : tone.fill);
        if (mascot != '\0') {
            JLabel illustration = new JLabel(scaledIcon(GuiAssets.spriteImage(mascot), 68, 68, ""));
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
        menuScenery = false;
        shadeBackdrop = true;
        JPanel help = surface(new BorderLayout(0, 16), 26, 34, ButtonTone.BLUE.fill);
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
        JButton button = button("Restart", ButtonTone.ORANGE, 218);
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
        JButton button = button("Main Menu", ButtonTone.TEAL, 218);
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

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        HudBar hud = new HudBar(snapshot);
        header.add(hud, BorderLayout.NORTH);

        JLabel message = label(" ", 12f, true);
        message.setBackground(GOLD);
        message.setBorder(BorderFactory.createEmptyBorder(2, 12, 2, 12));
        JPanel messageRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        messageRow.setOpaque(false);
        messageRow.add(message);
        header.add(messageRow, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        JButton pause = button("Pause", ButtonTone.BLUE, 104);
        pause.addActionListener(event -> togglePause());
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.add(pause, BorderLayout.WEST);
        JPanel controls = surface(new FlowLayout(FlowLayout.CENTER, 10, 2), 5, 8, null);
        controls.add(control("Move", "W", "A", "S", "D"));
        controls.add(control("Bomb", "B"));
        controls.add(control("Bomb type", "1", "2", "3"));
        controls.add(control("Detonate", "Q"));
        controls.add(control("Pause", "Esc"));
        footer.add(controls, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        SwingUtilities.invokeLater(pause::requestFocusInWindow);

        updateStatus(snapshot, message);
        boardTimer = new Timer(BOARD_REFRESH_MILLIS, event -> {
            if (gameManager.getState() != GameState.PLAYING) {
                render();
                return;
            }

            WorldSnapshot next = world.snapshot();
            board.updateWorld(next);
            hud.updateWorld(next);
            updateStatus(next, message);
        });
        boardTimer.start();
    }

    private JPanel control(String action, String... keys) {
        JPanel group = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
        group.setOpaque(false);
        for (String key : keys) {
            JLabel cap = label(key, 11f, true);
            cap.setHorizontalAlignment(SwingConstants.CENTER);
            cap.setOpaque(true);
            cap.setBackground(Color.WHITE);
            cap.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(TEXT),
                BorderFactory.createEmptyBorder(1, 4, 0, 4)));
            group.add(cap);
        }
        JLabel hint = label(action, 11f, true);
        hint.setBorder(BorderFactory.createEmptyBorder(0, 3, 0, 0));
        group.add(hint);
        return group;
    }

    private void updateStatus(WorldSnapshot snapshot, JLabel message) {
        String status = snapshot.message();
        if (snapshot.bossVulnerable()) {
            status = ("Leviathan is vulnerable. " + status).stripTrailing();
        }
        String text = status.isEmpty() ? " " : status;
        if (!message.getText().equals(text)) {
            message.setOpaque(!status.isEmpty());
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
        label.setFont((bold ? GuiAssets.BOLD : GuiAssets.MEDIUM).deriveFont(size));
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

    private JPanel surface(LayoutManager layout, int vertical, int horizontal, Color accent) {
        JPanel surface = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D canvas = (Graphics2D) graphics.create();
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int width = getWidth() - 3;
                int height = getHeight() - 6;
                RoundRectangle2D card = new RoundRectangle2D.Double(1.5, 1.5, width, height, 16, 16);
                canvas.setColor(SHADOW);
                canvas.fillRoundRect(1, 6, width, height, 16, 16);
                canvas.setColor(CREAM);
                canvas.fill(card);
                if (accent != null) {
                    Graphics2D strip = (Graphics2D) canvas.create();
                    strip.clip(card);
                    strip.setColor(accent);
                    strip.fillRect(0, 0, getWidth(), 11);
                    strip.dispose();
                }
                canvas.setColor(TEXT);
                canvas.setStroke(new BasicStroke(1.6f));
                canvas.draw(card);
                canvas.dispose();
            }
        };
        surface.setOpaque(false);
        surface.setBorder(BorderFactory.createEmptyBorder(vertical, horizontal, vertical + 4, horizontal));
        return surface;
    }

    private JButton button(String text, ButtonTone tone, int width) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D canvas = (Graphics2D) graphics.create();
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int face = getModel().isPressed() && getModel().isArmed() ? 3 : 1;
                int pillWidth = getWidth() - 4;
                int pillHeight = getHeight() - 6;
                canvas.setColor(TEXT);
                canvas.fillRoundRect(2, 5, pillWidth, pillHeight, 25, 25);
                canvas.setColor(getModel().isRollover() && face == 1 ? tone.hover : tone.fill);
                canvas.fillRoundRect(2, face, pillWidth, pillHeight, 25, 25);
                canvas.setColor(TEXT);
                canvas.setStroke(new BasicStroke(1.6f));
                canvas.drawRoundRect(2, face, pillWidth, pillHeight, 25, 25);
                canvas.setColor(new Color(255, 255, 255, 125));
                canvas.drawLine(17, face + 4, pillWidth - 13, face + 4);
                if (hasFocus()) {
                    canvas.setColor(tone.text);
                    canvas.drawRoundRect(6, face + 4, pillWidth - 8, pillHeight - 8, 20, 20);
                }
                canvas.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(GuiAssets.BOLD.deriveFont(15f));
        button.setForeground(tone.text);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setPreferredSize(new Dimension(width, 44));
        return button;
    }
}
