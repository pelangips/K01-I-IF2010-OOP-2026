package util;

// arah gerak di grid (atas, bawah, kiri, kanan)
// dRow & dCol = berubah brp baris/kolom kalo jalan 1 tile
// baris makin ke bawah makin besar, kolom makin ke kanan makin besar (sama kyk koordinat di spek)
public enum Direction {
    UP(-1, 0),    // naik = baris berkurang
    DOWN(1, 0),   // turun = baris bertambah
    LEFT(0, -1),  // kiri = kolom berkurang
    RIGHT(0, 1);  // kanan = kolom bertambah

    private final int dRow;
    private final int dCol;

    Direction(int dRow, int dCol) {
        this.dRow = dRow;
        this.dCol = dCol;
    }

    public int getDRow() { return dRow; }
    public int getDCol() { return dCol; }

    // balikin arah kebalikannya, buat enemy yg patroli bolak balik
    public Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
    }
}