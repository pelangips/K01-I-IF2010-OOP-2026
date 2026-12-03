package core;

import java.util.List;

import model.bomb.BombType;
import util.Position;
import util.TileMotion;

// Salinan untuk Swing, diambil bareng supaya HUD dan map nunjukin kondisi yang sama.
public record WorldSnapshot(
    char[][] terrainSymbols,
    List<SpriteView> sprites,
    char[][] bossEffects,
    Position playerPosition,
    int lives,
    int score,
    int remainingSeconds,
    BombType selectedBombType,
    int availableBombs,
    int bombCapacity,
    int remainingEnemies,
    int bossHealth,
    boolean bossVulnerable,
    String message,
    TileMotion playerMotion,
    List<SpriteView> projectiles,
    boolean playerInvulnerable,
    SoundEvents soundEvents
) {
    // Jumlah kumulatif per sesi supaya GUI bisa mendeteksi kejadian baru di antara dua frame.
    public record SoundEvents(int steps, int livesLost, int detonations, int bombsPlaced, int powerUpsCollected) {
    }

    public record SpriteView(char symbol, Position position, TileMotion motion) {
        public SpriteView(char symbol, Position position) {
            this(symbol, position, null);
        }
    }

    public char[][] mapSymbols() {
        char[][] symbols = new char[terrainSymbols.length][];
        for (int row = 0; row < symbols.length; row++) {
            symbols[row] = terrainSymbols[row].clone();
        }
        for (SpriteView sprite : sprites) {
            Position position = sprite.position();
            // Peta simbol lama menampilkan kedua tipe musuh sebagai E.
            symbols[position.row() - 1][position.col() - 1] = sprite.symbol() == 'C' ? 'E' : sprite.symbol();
        }
        return symbols;
    }
}
