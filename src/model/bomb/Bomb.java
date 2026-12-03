package model.bomb;

import model.entity.Entity;
import model.entity.Player;
import model.entity.Updatable;
import util.Position;
import util.Direction;
import util.TileMotion;

// kelas induk semua jenis bom
// bom meledak kalo fuse-nya abis ATAU dipicu duluan (kena ledakan lain / remote detonate)
public abstract class Bomb extends Entity implements Updatable {
    public static final double KICK_SPEED = 15.0;
    protected final Player owner;
    protected double fuseTime;       // sisa waktu sblm meledak (detik)
    protected final int blastRange;  // dikunci pas bom dipasang
    private boolean triggered;       // true kalo dipicu sblm fuse abis
    private Direction movementDirection;
    private double movementCooldown;
    private TileMotion tileMotion;

    protected Bomb(Position position, Player owner, double fuseTime, int blastRange) {
        super(position);
        this.owner = owner;
        this.fuseTime = fuseTime;
        this.blastRange = blastRange;
    }

    public abstract BombType getType();

    // damage ke boss yg lagi rentan (normal & remote 1, pumped 2)
    public abstract int getBossDamage();

    // cuma pumped bomb yg bisa ngancurin reinforced block
    public boolean canBreakReinforced() {
        return false;
    }

    // remote bomb ga pake fuse, jadi di-override jadi false
    protected boolean hasFuse() {
        return true;
    }

    // dipanggil kalo bom kena explosion lain (chain) atau remote detonate
    public void trigger() {
        triggered = true;
    }

    // dicek tiap tick sama yg ngurus ledakan
    public boolean shouldExplode() {
        return isActive() && (triggered || (hasFuse() && fuseTime <= 0));
    }

    // nandain bom udah meledak + balikin kapasitas ke owner
    // return false kalo udah pernah meledak, biar 1 bom cuma ngasilin 1 explosion
    public boolean detonate() {
        if (!isActive()) return false;
        stopMoving();
        deactivate();
        owner.onBombFinished(this);
        return true;
    }

    /**
     * Mulai Bomb Kick.
     * Bomb yang sedang bergerak tidak dapat diarahkan ulang.
     */
    public boolean startKick(Direction direction) {
        if (!isActive() || shouldExplode()
                || direction == null || movementDirection != null) {
            return false;
        }

        movementDirection = direction;
        movementCooldown = 0;
        return true;
    }

    /**
     * True jika bomb sedang meluncur dan siap berpindah satu tile lagi.
     */
    public boolean canAdvance() {
        return isActive()
            && movementDirection != null
            && movementCooldown <= 0;
    }

    /**
     * Pindahkan bomb satu tile sesuai arah tendangan.
     */
    public boolean advanceOneTile() {
        if (!canAdvance()) {
            return false;
        }

        Position origin = position;
        setPosition(position.translate(movementDirection));

        double stepDuration = 1.0 / KICK_SPEED;

        tileMotion = new TileMotion(
            origin,
            System.nanoTime(),
            stepDuration,
            false
        );

        movementCooldown = stepDuration;
        return true;
    }

    /**
     * Hentikan gerakan bomb.
     */
    public void stopMoving() {
        movementDirection = null;
        movementCooldown = 0;
    }

    @Override
    public void update(double deltaTime) {
        if (!isActive()) return;

        if (hasFuse() && fuseTime > 0) {
            fuseTime = Math.max(0, fuseTime - deltaTime);
        }

        if (movementDirection != null && movementCooldown > 0) {
            movementCooldown = Math.max(0, movementCooldown - deltaTime);
        }
    }

    public Player getOwner() { return owner; }
    public double getFuseTime() { return fuseTime; }
    public int getBlastRange() { return blastRange; }

    public Direction getMovementDirection() {
        return movementDirection;
    }

    public TileMotion getTileMotion() {
        return tileMotion;
    }

    public boolean isMoving() {
        return movementDirection != null;
    }
}
