package model.bomb;

import util.Position;

// penghubung antara ledakan dan map
public interface ExplosionMap {

    // reaksi tile di posisi p kalo kena ledakan dari bom source
    // posisi di luar map harus balikin STOP
    BlastReaction reactTo(Position p, Bomb source);

    // Dicek sebelum blok diganti jadi lantai, pas jenis bloknya masih bisa dibaca.
    default boolean canDropPowerUpAt(Position p) {
        return true;
    }

    // ngancurin block di posisi p (dipanggil kalo reaksinya DESTROY_AND_STOP)
    void destroyBlock(Position p);
}
