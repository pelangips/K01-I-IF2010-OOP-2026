package util;

// posisi tile di map (baris, kolom)
// pake record biar immutable, jadi kalo mau pindah bikin Position baru, bukan ngubah yg lama
// equals() & hashCode() udah otomatis dari java, jadi aman dipake di HashSet/HashMap
public record Position(int row, int col) {

    // posisi baru setelah jalan 1 tile ke arah d
    public Position translate(Direction d) {
        return new Position(row + d.getDRow(), col + d.getDCol());
    }

    // jarak manhattan = selisih baris + selisih kolom (jarak kalo jalannya cuma lurus, ga diagonal)
    // dipake buat ngecek jarak deteksi chase enemy (3 tile)
    public int manhattan(Position other) {
        return Math.abs(row - other.row) + Math.abs(col - other.col);
    }
}