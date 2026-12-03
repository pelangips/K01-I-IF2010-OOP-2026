package model.enemy;

import model.entity.Damageable;
import model.entity.MovableEntity;
import util.Position;

public abstract class Enemy extends MovableEntity implements Damageable {
    protected int health;
    protected int scoreValue;
    
    protected Enemy(Position position, double speed, int health, int scoreValue) {
        super(position, speed);
        if (health <= 0) {
            throw new IllegalArgumentException("Health enemy harus lebih dari 0");
        }
        if (scoreValue < 0) {
            throw new IllegalArgumentException("Score Value tidak boleh negatif");
        }
        this.health = health;
        this.scoreValue = scoreValue;
    }

    // Nonaktifkan musuh saat HP habis agar tidak bergerak atau terkena hit lagi.
    @Override
    public void takeDamage(int amount) {
        if (!isAlive() || amount <= 0) {
            return;
        }
        health = Math.max(0, health - amount);
        if (health == 0) {
            deactivate();
        }
    }

    @Override 
    public boolean isAlive() {
        return active && health > 0;
    }

    public int getHealth() {
        return health;
    }

    public int getScoreValue() {
        return scoreValue;
    }
}
