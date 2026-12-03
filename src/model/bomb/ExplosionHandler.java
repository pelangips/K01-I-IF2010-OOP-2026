package model.bomb;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import model.entity.Damageable;
import model.entity.Entity;
import model.powerup.PowerUp;
import model.powerup.PowerUpSpawner;

// ngurus semua bom yg meledak dalam 1 tick, termasuk chain reaction
public class ExplosionHandler {
    public static final int MAX_CHAIN_PER_TICK = 30;

    private final ExplosionMap map;
    private final PowerUpSpawner spawner;

    public ExplosionHandler(ExplosionMap map, PowerUpSpawner spawner) {
        this.map = map;
        this.spawner = spawner;
    }

    // panggil tiap tick setelah semua bom di-update
    public ExplosionResult resolve(Collection<Bomb> bombs) {
        Queue<Bomb> pending = new ArrayDeque<>();
        Set<Bomb> processed = new HashSet<>();
        List<Explosion> explosions = new ArrayList<>();
        List<PowerUp> newPowerUps = new ArrayList<>();

        for (Bomb b : bombs) {
            if (b.shouldExplode()) pending.add(b);
        }

        while (!pending.isEmpty() && explosions.size() < MAX_CHAIN_PER_TICK) {
            Bomb bomb = pending.poll();
            if (!processed.add(bomb)) continue; 
            if (!bomb.detonate()) continue;     

            Explosion explosion = new Explosion(bomb);
            explosion.computeSpread(map);
            explosions.add(explosion);

            // block yg hancur + kemungkinan drop power-up
            for (var pos : explosion.getDestroyedBlocks()) {
                boolean canDropPowerUp = map.canDropPowerUpAt(pos);
                map.destroyBlock(pos);
                if (canDropPowerUp) {
                    spawner.rollDrop(pos).ifPresent(newPowerUps::add);
                }
            }

            // chain reaction: bom lain yg kena ledakan ini langsung kepicu
            for (Bomb other : bombs) {
                if (other.isActive() && !processed.contains(other) && explosion.covers(other.getPosition())) {
                    other.trigger();
                    pending.add(other);
                }
            }
        }
        return new ExplosionResult(explosions, newPowerUps);
    }

    // kasih damage ke semua target yg ada di area ledakan
    // generic: T harus Entity (punya posisi) DAN Damageable (bisa kena damage)
    // dipanggil tiap tick selama ledakan aktif, tapi tiap target cuma kena sekali per ledakan
    public <T extends Entity & Damageable> void applyDamage(Explosion explosion, Collection<T> targets) {
        for (T target : targets) {
            if (!target.isActive() || !target.isAlive()) continue;
            if (!explosion.covers(target.getPosition())) continue;
            if (explosion.registerHit(target)) {
                target.takeDamage(explosion.getDamage());
            }
        }
    }
}
