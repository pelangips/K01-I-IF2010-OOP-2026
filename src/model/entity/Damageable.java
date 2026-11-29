package model.entity;

// Objek yang bisa terkena damage (Player, Enemy, Boss).
public interface Damageable {
    void takeDamage(int amount);
    boolean isAlive();
}
