package core.command;

import core.GameWorld;

// Aksi dari GUI masuk antrean dulu, lalu dijalankan oleh GameLoop pada world yang aktif.
public interface Command {
    void execute(GameWorld world);
}
