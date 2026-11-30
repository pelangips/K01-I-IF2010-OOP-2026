package model.bomb;

import java.util.List;
import model.powerup.PowerUp;

// hasil 1x proses ledakan: ledakan baru + power-up yg muncul dari block yg hancur
public record ExplosionResult(List<Explosion> explosions, List<PowerUp> newPowerUps) {
}