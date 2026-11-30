package model.bomb;

import util.Position;

// penghubung antara ledakan dan map
public interface ExplosionMap {

    // reaksi tile di posisi p kalo kena ledakan dari bom source
    // posisi di luar map harus balikin STOP
    BlastReaction reactTo(Position p, Bomb source);

    // ngancurin block di posisi p (dipanggil kalo reaksinya DESTROY_AND_STOP)
    void destroyBlock(Position p);
}