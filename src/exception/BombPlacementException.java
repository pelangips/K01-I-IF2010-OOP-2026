package exception;

// Dilempar kalau bom tidak bisa dipasang: kapasitas penuh atau tile sudah berisi bom. 
public class BombPlacementException extends GameException {
    public BombPlacementException(String message) {
        super(message);
    }
}
