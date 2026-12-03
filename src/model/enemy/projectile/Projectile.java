package model.enemy.projectile;

import java.util.function.Predicate;
import util.Direction;
import util.Position;
import util.TileMotion;

public abstract class Projectile {
    protected Position position;
    protected Direction direction;
    protected final double speed;
    protected final int damage;
    protected double moveCooldown;
    protected double remainingDuration;
    protected boolean active;
    private TileMotion tileMotion;

    protected Projectile(Position startPosition, Direction direction, double speed, double maxDuration, int damage) {
        if(startPosition == null) {
            throw new IllegalArgumentException("Posisi awal proyektil tidak boleh null");
        }
        if(speed <= 0) {
            throw new IllegalArgumentException("Kecepatan proyektil harus lebih dari 0");
        }
        if(maxDuration <= 0) {
            throw new IllegalArgumentException("Durasi proyektil harus lebih dari 0");
        }
        if(damage <= 0) {
            throw new IllegalArgumentException("Damage proyektil harus lebih dari 0");
        }
        this.position = startPosition;
        this.direction = direction;
        this.speed = speed;
        this.damage = damage;
        this.moveCooldown = 1.0 / speed;
        this.remainingDuration = maxDuration;
        this.active = true;
    }

        public void deactivate() {
        this.active = false;
    }

    public boolean isActive() {
        return active;
    }

    public Position getPosition() {
        return position;
    }

    public Direction getDirection() {
        return direction;
    }

    public double getSpeed() {
        return speed;
    }

    public TileMotion getTileMotion() {
        return tileMotion;
    }

    public int getDamage() {
        return damage;
    }

    public double getRemainingDuration() {
        return remainingDuration;
    }

    public abstract char getSymbol();

    protected Position computeNexPosition() {
        if(direction == null) {
            return null;
        }
        return position.translate(direction);
    }

    protected void onBlocked() {
        deactivate();
    }

    protected void onMoved() {}

    public void update(double deltaTime, Predicate<Position> blocksMovement) {
        if(!active || deltaTime <= 0) {
            return;
        }
        remainingDuration = Math.max(0, remainingDuration - deltaTime);
        if(remainingDuration == 0) {
            deactivate();
            return;
        }

        moveCooldown -= deltaTime;
        double stepInterval = 1.0 / speed;
        // Cek penghalang di setiap petak meskipun satu tick mencakup beberapa langkah.
        while(active && moveCooldown <= 0) {
            moveCooldown += stepInterval;
            Position next = computeNexPosition();
            if(next == null) {
                deactivate();
                return;
            }
            if(blocksMovement != null && blocksMovement.test(next)) {
                onBlocked();
                return;
            }
            tileMotion = new TileMotion(position, System.nanoTime(), stepInterval);
            position = next;
            onMoved();
        }
    }

    public boolean checkHit(Position targetPos) {
        if(!active || targetPos == null) {
            return false;
        }
        if(position.equals(targetPos)) {
            deactivate();
            return true;
        }
        return false;
    }
}
