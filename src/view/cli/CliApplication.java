package view.cli;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;
import core.GameManager;
import core.GameState;
import core.command.DetonateCommand;
import core.command.PlaceBombCommand;
import core.command.SelectBombCommand;
import core.command.MoveCommand;
import exception.InvalidMapException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import model.bomb.BombType;
import util.Direction;

/** Terminal controller. The game rules remain in the existing GameManager/GameWorld. */
public final class CliApplication {

    private static final String DEFAULT_MAP = "config/blue_resort.txt";
    private static final String CUSTOM_MAP = "config/custom_map.txt";

    private final GameManager gameManager = GameManager.getInstance();
    private final CliRenderer renderer = new CliRenderer();
    private boolean running = true;
    private boolean showHelp;
    private boolean launchGui;
    private String menuMessage = "";

    /** @return true when the user chooses the Swing GUI; Map Maker remains GUI-only. */
    public boolean run() {
        Screen screen = null;
        try {
            screen = new TerminalScreen(new DefaultTerminalFactory().createTerminal());
            screen.startScreen();
            while (running) {
                KeyStroke key = screen.pollInput();
                if (key != null) {
                    handleKey(key);
                }
                draw(screen);
                Thread.sleep(35L);
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } catch (IOException exception) {
            System.err.println("Unable to start CLI terminal: " + exception.getMessage());
        } finally {
            // Pastikan game loop tidak tertinggal saat pengguna keluar dari CLI atau pindah ke GUI.
            if (gameManager.getState() != GameState.MENU) {
                gameManager.backToMenu();
            }
            if (screen != null) {
                try {
                    screen.stopScreen();
                } catch (IOException exception) {
                    System.err.println("Unable to restore terminal: " + exception.getMessage());
                }
            }
        }
        return launchGui;
    }

    private void draw(Screen screen) throws IOException {
        if (showHelp) {
            renderer.drawHelp(screen);
            return;
        }
        GameState state = gameManager.getState();
        if (state == GameState.MENU) {
            renderer.drawMenu(screen, menuMessage);
        } else {
            renderer.drawGame(screen, gameManager.getWorld(), state);
        }
    }

    private void handleKey(KeyStroke key) {
        KeyType type = key.getKeyType();
        if (showHelp) {
            if (type == KeyType.Escape || type == KeyType.Enter) {
                showHelp = false;
            }
            return;
        }

        GameState state = gameManager.getState();
        if (state == GameState.MENU) {
            handleMenuKey(key);
        } else if (state == GameState.PLAYING) {
            handlePlayingKey(key);
        } else if (state == GameState.PAUSED) {
            handlePausedKey(key);
        } else if (state == GameState.WIN || state == GameState.LOSE) {
            handleFinishedKey(key);
        }
    }

    private void handleMenuKey(KeyStroke key) {
        Character character = character(key);
        if (character == null) return;
        switch (Character.toUpperCase(character)) {
            case '1' -> startMap(DEFAULT_MAP);
            case '2' -> {
                if (Files.isRegularFile(Path.of(CUSTOM_MAP))) {
                    startMap(CUSTOM_MAP);
                } else {
                    menuMessage = "Custom map not found. Create one from GUI Map Maker first.";
                }
            }
            case 'H', '?' -> showHelp = true;
            case 'G' -> {
                launchGui = true;
                running = false;
            }
            case 'Q' -> running = false;
            default -> menuMessage = "Invalid option. Choose 1, 2, H, G, or Q.";
        }
    }

    private void handlePlayingKey(KeyStroke key) {
        KeyType type = key.getKeyType();
        if (type == KeyType.Escape) {
            gameManager.pause();
            return;
        }
        if (type == KeyType.ArrowUp) {
            move(Direction.UP);
            return;
        }
        if (type == KeyType.ArrowDown) {
            move(Direction.DOWN);
            return;
        }
        if (type == KeyType.ArrowLeft) {
            move(Direction.LEFT);
            return;
        }
        if (type == KeyType.ArrowRight) {
            move(Direction.RIGHT);
            return;
        }

        Character character = character(key);
        if (character == null) return;
        switch (Character.toUpperCase(character)) {
            case 'W' -> move(Direction.UP);
            case 'A' -> move(Direction.LEFT);
            case 'S' -> move(Direction.DOWN);
            case 'D' -> move(Direction.RIGHT);
            case 'B' -> gameManager.enqueueCommand(new PlaceBombCommand());
            case '1' -> gameManager.enqueueCommand(new SelectBombCommand(BombType.NORMAL));
            case '2' -> gameManager.enqueueCommand(new SelectBombCommand(BombType.PUMPED));
            case '3' -> gameManager.enqueueCommand(new SelectBombCommand(BombType.REMOTE));
            case 'Q' -> gameManager.enqueueCommand(new DetonateCommand());
            default -> { /* Abaikan tombol yang tidak digunakan. */ }
        }
    }

    private void handlePausedKey(KeyStroke key) {
        Character character = character(key);
        if (key.getKeyType() == KeyType.Enter || key.getKeyType() == KeyType.Escape
                || (character != null && Character.toUpperCase(character) == 'P')) {
            gameManager.resume();
        } else if (character != null && Character.toUpperCase(character) == 'R') {
            restartGame();
        } else if (character != null && Character.toUpperCase(character) == 'M') {
            gameManager.backToMenu();
            menuMessage = "Returned to main menu.";
        }
    }

    private void handleFinishedKey(KeyStroke key) {
        Character character = character(key);
        if (character == null) return;
        switch (Character.toUpperCase(character)) {
            case 'R' -> restartGame();
            case 'M' -> {
                gameManager.backToMenu();
                menuMessage = "Returned to main menu.";
            }
            case 'Q' -> running = false;
            default -> { /* Abaikan tombol yang tidak digunakan. */ }
        }
    }

    private void move(Direction direction) {
        gameManager.enqueueCommand(new MoveCommand(direction));
    }

    private void startMap(String mapPath) {
        try {
            gameManager.startGame(mapPath);
            menuMessage = "";
        } catch (InvalidMapException exception) {
            menuMessage = "Cannot start map: " + exception.getMessage();
        }
    }

    private void restartGame() {
        try {
            gameManager.restart();
        } catch (InvalidMapException exception) {
            gameManager.backToMenu();
            menuMessage = "Cannot restart map: " + exception.getMessage();
        }
    }

    private Character character(KeyStroke key) {
        if (key.getKeyType() != KeyType.Character) return null;
        return key.getCharacter();
    }
}
