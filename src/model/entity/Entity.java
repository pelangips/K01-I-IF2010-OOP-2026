package model.entity;

import util.Position;

/**
 * Induk semua objek yang punya posisi di map: Player, Enemy, Bomb, Explosion, PowerUp, dll.
 * Abstract karena tidak ada objek yang "hanya Entity".
 */
public abstract class Entity {
    protected Position position;
    protected boolean active = true;

    protected Entity(Position position) {
        this.position = position;
    }

    public Position getPosition() { return position; }

    protected void setPosition(Position position) { this.position = position; }

    public boolean isActive() { return active; }

    // Dipanggil saat objek hilang dari permainan (bom meledak, enemy kalah, power-up diambil). 
    public void deactivate() { active = false; }

    // Simbol untuk tampilan CLI. Tiap subclass wajib punya simbol sendiri (polymorphism). 
    public abstract char getSymbol();
}
