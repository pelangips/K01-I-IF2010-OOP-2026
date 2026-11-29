package model.bomb;

import model.entity.Entity;
import model.entity.Player;
import model.entity.Updatable;
import util.Position;

// kelas induk semua jenis bom
// bom meledak kalo fuse-nya abis ATAU dipicu duluan (kena ledakan lain / remote detonate)
public abstract class Bomb extends Entity implements Updatable {
    protected final Player owner;
    protected double fuseTime;       // sisa waktu sblm meledak (detik)
    protected final int blastRange;  // dikunci pas bom dipasang
    private boolean triggered;       // true kalo dipicu sblm fuse abis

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
        deactivate();
        owner.onBombFinished(this);
        return true;
    }

    @Override
    public void update(double deltaTime) {
        if (isActive() && hasFuse() && fuseTime > 0) {
            fuseTime = Math.max(0, fuseTime - deltaTime);
        }
    }

    public Player getOwner() { return owner; }
    public double getFuseTime() { return fuseTime; }
    public int getBlastRange() { return blastRange; }
}