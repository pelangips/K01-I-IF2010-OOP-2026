package core;

import model.bomb.BombType;
import util.Position;

// Salinan untuk Swing, diambil bareng supaya HUD dan map nunjukin kondisi yang sama.
public record WorldSnapshot(
    char[][] mapSymbols,
    char[][] bossEffects,
    Position playerPosition,
    int lives,
    int score,
    int remainingSeconds,
    BombType selectedBombType,
    int availableBombs,
    int bombCapacity,
    int bossHealth,
    boolean bossVulnerable,
    String message
) {
}
