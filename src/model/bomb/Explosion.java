package model.bomb;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import model.entity.Damageable;
import model.entity.Entity;
import model.entity.Player;
import model.entity.Updatable;
import util.Direction;
import util.Position;

// ledakan dari 1 bom, nyebar ke tengah + 4 arah, berlangsung 0,5 detik 
public class Explosion extends Entity implements Updatable {
    public static final double DURATION = 0.5;

    private final int blastRange;
    private final Player owner;
    private final Bomb source;
    private double remaining = DURATION;
    private final Set<Position> affectedTiles = new LinkedHashSet<>();
    private final List<Position> destroyedBlocks = new ArrayList<>();
    private final Set<Damageable> alreadyHit = new HashSet<>(); // biar ga kena damage berulang

    public Explosion(Bomb source) {
        super(source.getPosition());
        this.source = source;
        this.owner = source.getOwner();
        this.blastRange = source.getBlastRange();
    }

    // ngitung tile mana aja yg kena ledakan
    public void computeSpread(ExplosionMap map) {
        affectedTiles.add(position); // tengah selalu kena
        for (Direction d : Direction.values()) {
            Position p = position;
            for (int i = 1; i <= blastRange; i++) {
                p = p.translate(d);
                BlastReaction reaction = map.reactTo(p, source);
                if (reaction == BlastReaction.STOP) break;
                if (reaction == BlastReaction.DESTROY_AND_STOP) {
                    destroyedBlocks.add(p); // tile block yg hancur bukan bagian area ledakan
                    break;
                }
                affectedTiles.add(p);
            }
        }
    }

    public boolean covers(Position p) {
        return isActive() && affectedTiles.contains(p);
    }

    public boolean registerHit(Damageable target) {
        return alreadyHit.add(target);
    }

    // damage ke boss tergantung jenis bom (normal/remote 1, pumped 2)
    // player & normal enemy tetep cuma -1 nyawa / langsung kalah
    public int getDamage() {
        return source.getBossDamage();
    }

    @Override
    public void update(double deltaTime) {
        if (!isActive()) return;
        remaining -= deltaTime;
        if (remaining <= 0) deactivate();
    }

    @Override
    public char getSymbol() {
        return '*';
    }

    public Set<Position> getAffectedTiles() { return Collections.unmodifiableSet(affectedTiles); }
    public List<Position> getDestroyedBlocks() { return Collections.unmodifiableList(destroyedBlocks); }
    public int getBlastRange() { return blastRange; }
    public Player getOwner() { return owner; }
    public Bomb getSource() { return source; }
}