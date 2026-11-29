package model.entity;

// Objek yang perlu diperbarui setiap tick game loop. deltaTime dalam detik. 
public interface Updatable {
    void update(double deltaTime);
}
