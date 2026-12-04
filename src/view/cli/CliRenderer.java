package view.cli;

import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.TerminalSize;
import core.GameState;
import core.GameWorld;
import core.WorldSnapshot;
import util.Position;

/** Renders the game and menus in a terminal using Lanterna. */
final class CliRenderer {

    private static final int MIN_COLUMNS = 62;
    private static final int MIN_ROWS = 21;

    void drawMenu(Screen screen, String message) throws java.io.IOException {
        screen.clear();
        TextGraphics g = screen.newTextGraphics();
        TerminalSize size = screen.getTerminalSize();
        int center = size.getColumns() / 2;

        centered(g, center, 3, "NANGOR BLAST", TextColor.ANSI.CYAN);
        centered(g, center, 5, "A Bomberman-style adventure", TextColor.ANSI.WHITE);
        centered(g, center, 8, "[1] Start Blue Resort", TextColor.ANSI.GREEN);
        centered(g, center, 9, "[2] Start Custom Map (config/custom_map.txt)", TextColor.ANSI.GREEN);
        centered(g, center, 10, "[H] How to Play", TextColor.ANSI.YELLOW);
        centered(g, center, 11, "[G] Open GUI (Map Maker is available there)", TextColor.ANSI.MAGENTA);
        centered(g, center, 12, "[Q] Exit", TextColor.ANSI.RED);
        centered(g, center, 16, "Defeat every enemy and Leviathan, then reach the exit.", TextColor.ANSI.WHITE);
        if (message != null && !message.isBlank()) {
            centered(g, center, 19, message, TextColor.ANSI.RED);
        }
        centered(g, center, size.getRows() - 2, "Nangor Blast | IF2010 OOP 2026", TextColor.ANSI.WHITE);
        screen.setCursorPosition(null);
        screen.refresh();
    }

    void drawHelp(Screen screen) throws java.io.IOException {
        screen.clear();
        TextGraphics g = screen.newTextGraphics();
        int center = screen.getTerminalSize().getColumns() / 2;
        centered(g, center, 2, "HOW TO PLAY", TextColor.ANSI.CYAN);
        centered(g, center, 5, "W / A / S / D or Arrow Keys : Move Deeper", TextColor.ANSI.WHITE);
        centered(g, center, 7, "B : Place a bomb", TextColor.ANSI.WHITE);
        centered(g, center, 8, "1 / 2 / 3 : Select Normal / Pumped / Remote Bomb", TextColor.ANSI.WHITE);
        centered(g, center, 9, "Q : Detonate active Remote Bombs", TextColor.ANSI.WHITE);
        centered(g, center, 10, "Walk into a stationary bomb to kick it", TextColor.ANSI.WHITE);
        centered(g, center, 12, "ESC : Pause / Resume", TextColor.ANSI.WHITE);
        centered(g, center, 14, "Step on Switches to toggle Gates. Water slows movement.", TextColor.ANSI.WHITE);
        centered(g, center, 16, "Defeat all five Normal Enemies and Leviathan, then reach Exit.", TextColor.ANSI.WHITE);
        centered(g, center, 20, "Press ESC or ENTER to return to the menu.", TextColor.ANSI.YELLOW);
        screen.setCursorPosition(null);
        screen.refresh();
    }

    void drawGame(Screen screen, GameWorld world, GameState state) throws java.io.IOException {
        screen.clear();
        TextGraphics g = screen.newTextGraphics();
        TerminalSize size = screen.getTerminalSize();

        if (size.getColumns() < MIN_COLUMNS || size.getRows() < MIN_ROWS) {
            centered(g, size.getColumns() / 2, Math.max(1, size.getRows() / 2 - 1),
                "Please enlarge the terminal to at least 62 x 21.", TextColor.ANSI.YELLOW);
            centered(g, size.getColumns() / 2, Math.max(2, size.getRows() / 2 + 1),
                "Current: " + size.getColumns() + " x " + size.getRows(), TextColor.ANSI.WHITE);
            screen.refresh();
            return;
        }

        WorldSnapshot snapshot = world.snapshot();
        centered(g, size.getColumns() / 2, 0, "NANGOR BLAST | GAME", TextColor.ANSI.CYAN);
        String hud = "Lives: " + snapshot.lives()
            + "   Score: " + snapshot.score()
            + "   Time: " + formatTime(snapshot.remainingSeconds());
        centered(g, size.getColumns() / 2, 2, hud, TextColor.ANSI.WHITE);
        String bombInfo = "Bomb: " + snapshot.selectedBombType()
            + "   Available: " + snapshot.availableBombs() + "/" + snapshot.bombCapacity()
            + "   Enemies: " + snapshot.remainingEnemies()
            + "   Leviathan HP: " + snapshot.bossHealth();
        centered(g, size.getColumns() / 2, 3, bombInfo, TextColor.ANSI.YELLOW);

        char[][] symbols = snapshot.mapSymbols();
        char[][] effects = snapshot.bossEffects();
        overlay(symbols, effects);
        for (WorldSnapshot.SpriteView projectile : snapshot.projectiles()) {
            writeSymbol(symbols, projectile.position(), projectile.symbol());
        }
        if (snapshot.playerPosition() != null) {
            writeSymbol(symbols, snapshot.playerPosition(), 'P');
        }

        int mapWidth = symbols.length == 0 ? 0 : symbols[0].length;
        int mapHeight = symbols.length;
        int xStart = Math.max(1, (size.getColumns() - mapWidth * 3) / 2);
        int yStart = 5;
        for (int row = 0; row < mapHeight; row++) {
            for (int col = 0; col < mapWidth; col++) {
                char symbol = symbols[row][col];
                g.setForegroundColor(colorFor(symbol));
                g.putString(xStart + col * 3, yStart + row, " " + symbol + " ");
            }
        }

        String message = snapshot.message();
        if (snapshot.bossVulnerable()) {
            message = ("LEVIATHAN VULNERABLE! " + message).trim();
        }
        centered(g, size.getColumns() / 2, yStart + mapHeight + 1,
            message == null || message.isBlank() ? " " : message, TextColor.ANSI.YELLOW);
        centered(g, size.getColumns() / 2, yStart + mapHeight + 3,
            "Move: WASD/Arrows | Bomb: B | Select: 1/2/3 | Detonate: Q | Pause: ESC",
            TextColor.ANSI.WHITE);

        if (state == GameState.PAUSED) {
            centered(g, size.getColumns() / 2, yStart + mapHeight + 5,
                "PAUSED  [ENTER/P] Resume  [R] Restart  [M] Main Menu", TextColor.ANSI.CYAN);
        } else if (state == GameState.WIN) {
            centered(g, size.getColumns() / 2, yStart + mapHeight + 5,
                "YOU WIN! Final Score: " + world.getFinalScore(GameState.WIN)
                    + "  [R] Restart  [M] Main Menu", TextColor.ANSI.GREEN);
        } else if (state == GameState.LOSE) {
            String reason = snapshot.remainingSeconds() == 0 ? "Time's up." : "No lives left.";
            centered(g, size.getColumns() / 2, yStart + mapHeight + 5,
                "GAME OVER - " + reason + " Final Score: " + world.getFinalScore(GameState.LOSE)
                    + "  [R] Restart  [M] Main Menu", TextColor.ANSI.RED);
        }

        screen.setCursorPosition(null);
        screen.refresh();
    }

    private void overlay(char[][] symbols, char[][] effects) {
        for (int row = 0; row < Math.min(symbols.length, effects.length); row++) {
            for (int col = 0; col < Math.min(symbols[row].length, effects[row].length); col++) {
                if (effects[row][col] != '\0') {
                    symbols[row][col] = effects[row][col];
                }
            }
        }
    }

    private void writeSymbol(char[][] symbols, Position position, char symbol) {
        if (position == null) return;
        int row = position.row() - 1;
        int col = position.col() - 1;
        if (row >= 0 && row < symbols.length && col >= 0 && col < symbols[row].length) {
            symbols[row][col] = symbol;
        }
    }

    private TextColor colorFor(char symbol) {
        return switch (symbol) {
            case '#' -> TextColor.ANSI.WHITE;
            case 'D', 'R' -> TextColor.ANSI.YELLOW;
            case 'W', 'U' -> TextColor.ANSI.CYAN;
            case 'S', 'g', 'b', 'f', 's', 'd', 'h' -> TextColor.ANSI.GREEN;
            case 'G', 'E', 'C', '!' -> TextColor.ANSI.RED;
            case 'B', 'L' -> TextColor.ANSI.MAGENTA;
            case 'o', 'O', 'r', '*', '~' -> TextColor.ANSI.YELLOW;
            case 'P' -> TextColor.ANSI.CYAN;
            default -> TextColor.ANSI.WHITE;
        };
    }

    private void centered(TextGraphics g, int center, int row, String text, TextColor color) {
        if (text == null) return;
        int x = Math.max(0, center - text.length() / 2);
        g.setForegroundColor(color);
        g.putString(x, Math.max(0, row), text);
    }

    private String formatTime(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
