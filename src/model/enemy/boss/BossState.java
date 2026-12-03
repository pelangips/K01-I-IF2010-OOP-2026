package model.enemy.boss;

// Peringatan dan serangan punya fase sendiri supaya damage baru masuk setelah waktunya.
public enum BossState {
    IDLE, WARNING, ATTACKING, COOLDOWN    
}
