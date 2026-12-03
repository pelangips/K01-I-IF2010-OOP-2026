package model.entity;

import java.util.function.Predicate;
import util.Direction;
import util.Position;
import util.TileMotion;

// kelas induk buat entity yg bisa gerak (player, enemy, projectile)
// geraknya per tile, speed = brp tile per detik
public abstract class MovableEntity extends Entity implements Updatable {
    protected Direction direction = Direction.DOWN;
    protected double speed;
    protected double moveCooldown; // waktu tunggu sblm bisa jalan lagi
    private Position stepOrigin;
    private long stepStartedAt;
    private boolean facingLeft;

    protected MovableEntity(Position position, double speed) {
        super(position);
        this.speed = speed;
    }

    // jalan 1 tile ke arah d, return true kalo berhasil pindah
    // canEnter dikirim dari luar (misal dari GameWorld) buat ngecek tile tujuan bisa dilewatin/ngga
    // jadi kelas ini ga perlu tau GameWorld secara langsung (dependency inversion)
    public boolean tryMove(Direction d, Predicate<Position> canEnter) {
        direction = d; // arah hadap tetep ganti walaupun ga jadi jalan
        if (d == Direction.LEFT || d == Direction.RIGHT) {
            facingLeft = d == Direction.LEFT;
        }
        if (moveCooldown > 0) return false;
        Position next = position.translate(d);
        if (!canEnter.test(next)) return false;
        Position origin = position;
        setPosition(next);
        // Simpan asal dan waktu langkah untuk menggambar perpindahan sprite antarpetak.
        stepOrigin = origin;
        stepStartedAt = System.nanoTime();
        moveCooldown = 1.0 / getEffectiveSpeed(); // makin cepet speed, makin pendek cooldownnya
        return true;
    }

    @Override
    protected void setPosition(Position position) {
        super.setPosition(position);
        stepOrigin = null;
    }

    public TileMotion getTileMotion() {
        double effectiveSpeed = getEffectiveSpeed();
        return stepOrigin == null || effectiveSpeed <= 0 ? null
            : new TileMotion(stepOrigin, stepStartedAt, 1 / effectiveSpeed, facingLeft);
    }

    // speed yg lagi berlaku, nanti di-override di Player (efek water & speed up)
    protected double getEffectiveSpeed() {
        return speed;
    }

    public Direction getDirection() { return direction; }

    // tiap tick, kurangin cooldown sampe 0
    @Override
    public void update(double deltaTime) {
        if (moveCooldown > 0) moveCooldown = Math.max(0, moveCooldown - deltaTime);
    }
}
