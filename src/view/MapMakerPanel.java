package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import exception.InvalidMapException;
import model.map.MapEditor;
import model.map.MapSaver;
import model.map.MapValidator;
import model.powerup.PowerUpType;
import model.tile.Tile;
import util.Position;

public final class MapMakerPanel extends JPanel {

    private static final String SAVE_PATH = "config/custom_map.txt";

    private static final int ROWS = MapEditor.DEFAULT_HEIGHT;
    private static final int COLS = MapEditor.DEFAULT_WIDTH;

    private final MapEditor editor;
    private final Runnable onBack;
    private final Consumer<String> onPlay;

    private final JButton[][] cells = new JButton[ROWS][COLS];

    private final JLabel status = new JLabel(
        "Select a tool, then click a tile to edit."
    );

    private Tool selectedTool;

    private final List<Tool> tools = List.of(
        new Tool("Floor (.)", '.', null),
        new Tool("Wall (#)", '#', null),
        new Tool("Breakable (D)", 'D', null),
        new Tool("Reinforced (R)", 'R', null),
        new Tool("Water (W)", 'W', null),
        new Tool("Switch (S)", 'S', null),
        new Tool("Closed Gate (G)", 'G', null),
        new Tool("Open Gate (g)", 'g', null),

        new Tool("Player Spawn (P)", 'P', null),
        new Tool("Enemy Spawn (E)", 'E', null),
        new Tool("Boss Spawn (B)", 'B', null),
        new Tool("Exit (X)", 'X', null),

        new Tool("Bomb Up (+)", '\0', PowerUpType.BOMB_UP),
        new Tool("Fire Up (f)", '\0', PowerUpType.FIRE_UP),
        new Tool("Speed Up (s)", '\0', PowerUpType.SPEED_UP),
        new Tool("Remote Detonator (r)", '\0',
            PowerUpType.REMOTE_DETONATOR),
        new Tool("Heart (h)", '\0', PowerUpType.HEART)
    );

    public MapMakerPanel(
            MapEditor editor,
            Runnable onBack,
            Consumer<String> onPlay) {

        super(new BorderLayout(12, 12));

        if (editor == null || onBack == null || onPlay == null) {
            throw new IllegalArgumentException(
                "MapMakerPanel dependencies cannot be null."
            );
        }

        this.editor = editor;
        this.onBack = onBack;
        this.onPlay = onPlay;
        this.selectedTool = tools.get(0);

        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        buildHeader();
        buildBoard();
        buildFooter();

        refreshBoard();
    }

    // =====================================================
    // HEADER
    // =====================================================

    private void buildHeader() {

        JPanel header = new JPanel(new BorderLayout(0, 5));
        header.setOpaque(false);

        JLabel title = new JLabel("MAP MAKER");
        title.setFont(UiTheme.bold(30f));
        title.setForeground(UiTheme.OUTLINE);

        JLabel subtitle = new JLabel(
            "Create your own battlefield - 14 x 10 tiles"
        );
        subtitle.setFont(UiTheme.medium(13f));
        subtitle.setForeground(UiTheme.OUTLINE);

        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        add(header, BorderLayout.NORTH);
    }

    // =====================================================
    // BOARD
    // =====================================================

    private void buildBoard() {

        JPanel board = new JPanel(
            new GridLayout(ROWS, COLS, 2, 2)
        );

        board.setBackground(UiTheme.OUTLINE);
        board.setBorder(
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        );

        for (int row = 0; row < ROWS; row++) {

            for (int col = 0; col < COLS; col++) {

                final Position position =
                    new Position(row + 1, col + 1);

                JButton cell = new JButton();

                cell.setPreferredSize(
                    new Dimension(40, 39)
                );

                cell.setMargin(
                    new Insets(0, 0, 0, 0)
                );

                cell.setFont(
                    UiTheme.bold(15f)
                );

                cell.setFocusPainted(false);
                cell.setBorder(
                    BorderFactory.createLineBorder(
                        new Color(30, 45, 60), 1
                    )
                );

                cell.addActionListener(event ->
                    paintTile(position)
                );

                cells[row][col] = cell;
                board.add(cell);
            }
        }

        JScrollPane boardScroll = new JScrollPane(board);

        boardScroll.setBorder(
            BorderFactory.createEmptyBorder()
        );

        boardScroll.setOpaque(false);
        boardScroll.getViewport().setOpaque(false);

        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setOpaque(false);

        center.add(boardScroll, BorderLayout.CENTER);
        center.add(buildToolPalette(), BorderLayout.EAST);

        add(center, BorderLayout.CENTER);
    }

    // =====================================================
    // TOOL PALETTE
    // =====================================================

    private JPanel buildToolPalette() {

        JPanel palette = new JPanel(
            new BorderLayout(0, 8)
        );

        palette.setOpaque(false);
        palette.setPreferredSize(
            new Dimension(205, 0)
        );

        JLabel title = new JLabel("TOOLS");
        title.setFont(UiTheme.bold(17f));
        title.setForeground(UiTheme.OUTLINE);

        JPanel toolList = new JPanel(
            new GridLayout(0, 1, 0, 5)
        );

        toolList.setOpaque(false);

        for (Tool tool : tools) {

            JButton button = new JButton(tool.label());

            button.setFont(
                UiTheme.medium(12f)
            );

            button.setForeground(UiTheme.OUTLINE);
            button.setBackground(new Color(255, 245, 220));
            button.setFocusPainted(false);

            button.setHorizontalAlignment(
                SwingConstants.LEFT
            );

            button.setBorder(
                BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(
                        new Color(40, 55, 70), 1
                    ),
                    BorderFactory.createEmptyBorder(5, 8, 5, 8)
                )
            );

            button.addActionListener(event -> {

                selectedTool = tool;

                status.setText(
                    "Selected: " + tool.label()
                );
            });

            toolList.add(button);
        }

        JScrollPane scroll = new JScrollPane(toolList);

        scroll.setBorder(
            BorderFactory.createEmptyBorder()
        );

        scroll.setPreferredSize(
            new Dimension(205, 350)
        );

        palette.add(title, BorderLayout.NORTH);
        palette.add(scroll, BorderLayout.CENTER);

        return palette;
    }

    // =====================================================
    // TILE EDITING
    // =====================================================

    private void paintTile(Position position) {

        try {

            PowerUpType powerUpType =
                selectedTool.powerUpType();

            if (powerUpType != null) {

                editor.addPowerUp(
                    position,
                    powerUpType
                );

            } else {

                char symbol = selectedTool.symbol();

                // Floor tool also removes an existing Power-Up.
                if (symbol == '.') {
                    editor.removePowerUp(position);
                }

                editor.setTile(
                    position,
                    symbol
                );
            }

            status.setText(
                "Updated tile at row "
                + position.row()
                + ", column "
                + position.col()
            );

            refreshBoard();

        } catch (InvalidMapException | IllegalArgumentException e) {

            status.setText("Cannot edit tile: " + e.getMessage());
        }
    }

    // =====================================================
    // BOARD REFRESH
    // =====================================================

    private void refreshBoard() {

        for (int row = 1; row <= ROWS; row++) {

            for (int col = 1; col <= COLS; col++) {

                Position position =
                    new Position(row, col);

                JButton button =
                    cells[row - 1][col - 1];

                char symbol = getDisplaySymbol(position);

                button.setText(
                    String.valueOf(symbol)
                );

                button.setBackground(
                    getTileColor(symbol)
                );

                button.setForeground(
                    symbol == '#' || symbol == 'R' || symbol == 'G'
                        ? Color.WHITE
                        : UiTheme.OUTLINE
                );

                button.setToolTipText(
                    "Row " + row + ", Column " + col
                    + " - " + getTileName(symbol)
                );
            }
        }

        repaint();
    }

    private char getDisplaySymbol(Position position) {

        if (position.equals(editor.getPlayerSpawn())) {
            return 'P';
        }

        if (editor.getEnemySpawns().contains(position)) {
            return 'E';
        }

        if (position.equals(editor.getBossSpawn())) {
            return 'B';
        }

        if (position.equals(editor.getExit())) {
            return 'X';
        }

        PowerUpType type =
            editor.getPowerUpSpawns().get(position);

        if (type != null) {
            return getPowerUpSymbol(type);
        }

        Tile tile = editor.getTile(position);

        return tile == null ? '?' : tile.getSymbol();
    }

    private char getPowerUpSymbol(PowerUpType type) {

        return switch (type) {
            case BOMB_UP -> '+';
            case FIRE_UP -> 'f';
            case SPEED_UP -> 's';
            case REMOTE_DETONATOR -> 'r';
            case HEART -> 'h';
        };
    }

    private Color getTileColor(char symbol) {

        return switch (symbol) {

            case '#' -> new Color(75, 90, 105);
            case 'D' -> new Color(190, 125, 75);
            case 'R' -> new Color(125, 85, 60);

            case '.' -> new Color(245, 220, 165);
            case 'W' -> new Color(105, 190, 230);

            case 'S' -> new Color(120, 200, 135);
            case 'G' -> new Color(65, 105, 125);
            case 'g' -> new Color(160, 220, 185);

            case 'P' -> new Color(100, 160, 245);
            case 'E' -> new Color(245, 125, 100);
            case 'B' -> new Color(180, 130, 230);
            case 'X' -> new Color(255, 215, 80);

            case '+', 'f', 's', 'r', 'h' ->
                new Color(255, 190, 100);

            default -> Color.WHITE;
        };
    }

    private String getTileName(char symbol) {

        return switch (symbol) {
            case '#' -> "Indestructible Block";
            case 'D' -> "Destructible Block";
            case 'R' -> "Reinforced Block";
            case '.' -> "Floor";
            case 'W' -> "Water";
            case 'S' -> "Switch";
            case 'G' -> "Closed Gate";
            case 'g' -> "Open Gate";
            case 'P' -> "Player Spawn";
            case 'E' -> "Enemy Spawn";
            case 'B' -> "Boss Spawn";
            case 'X' -> "Exit";
            case '+' -> "Bomb Up";
            case 'f' -> "Fire Up";
            case 's' -> "Speed Up";
            case 'r' -> "Remote Detonator";
            case 'h' -> "Heart";
            default -> "Unknown";
        };
    }

    // =====================================================
    // FOOTER / ACTIONS
    // =====================================================

    private void buildFooter() {

        JPanel footer = new JPanel(
            new BorderLayout(8, 8)
        );

        footer.setOpaque(false);

        status.setFont(
            UiTheme.medium(12f)
        );

        status.setForeground(UiTheme.OUTLINE);

        JPanel buttons = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );

        buttons.setOpaque(false);

        JButton back = createActionButton(
            "Back",
            UiTheme.TEAL
        );

        JButton validate = createActionButton(
            "Validate",
            UiTheme.BLUE
        );

        JButton save = createActionButton(
            "Save",
            UiTheme.ORANGE
        );

        JButton play = createActionButton(
            "Play Map",
            UiTheme.GREEN
        );

        back.addActionListener(event ->
            onBack.run()
        );

        validate.addActionListener(event ->
            validateMap()
        );

        save.addActionListener(event ->
            saveMap()
        );

        play.addActionListener(event ->
            playMap()
        );

        buttons.add(back);
        buttons.add(validate);
        buttons.add(save);
        buttons.add(play);

        footer.add(status, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.SOUTH);

        add(footer, BorderLayout.SOUTH);
    }

    private JButton createActionButton(
            String text,
            Color color) {

        JButton button = new JButton(text);

        button.setFont(
            UiTheme.bold(13f)
        );

        button.setBackground(color);
        button.setForeground(UiTheme.OUTLINE);

        button.setFocusPainted(false);
        button.setOpaque(true);

        button.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                    UiTheme.OUTLINE, 2
                ),
                BorderFactory.createEmptyBorder(
                    7, 12, 7, 12
                )
            )
        );

        return button;
    }

    // =====================================================
    // VALIDATION
    // =====================================================

    private boolean validateMap() {

        try {

            new MapValidator().validate(
                editor.createSnapshot()
            );

            status.setText(
                "Map validation successful!"
            );

            return true;

        } catch (InvalidMapException e) {

            status.setText(
                "Validation failed: " + e.getMessage()
            );

            return false;
        }
    }

    // =====================================================
    // SAVE
    // =====================================================

    private boolean saveMap() {

        try {

            new MapSaver().save(
                editor,
                SAVE_PATH
            );

            status.setText(
                "Map saved to " + SAVE_PATH
            );

            return true;

        } catch (IOException | IllegalArgumentException e) {

            status.setText(
                "Save failed: " + e.getMessage()
            );

            return false;
        }
    }

    // =====================================================
    // PLAY CUSTOM MAP
    // =====================================================

    private void playMap() {

        if (!validateMap()) {
            return;
        }

        if (!saveMap()) {
            return;
        }

        onPlay.accept(SAVE_PATH);
    }

    private record Tool(
        String label,
        char symbol,
        PowerUpType powerUpType
    ) {
    }
}
