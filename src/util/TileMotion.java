package util;

// Simpan asal dan waktu langkah agar posisi sprite bisa digeser tanpa memindahkan posisi logika.
public record TileMotion(Position origin, long startedAtNanos, double seconds, boolean facingLeft) {
    public TileMotion(Position origin, long startedAtNanos, double seconds) {
        this(origin, startedAtNanos, seconds, false);
    }
}
