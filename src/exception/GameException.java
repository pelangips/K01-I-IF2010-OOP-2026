package exception;

// Induk semua exception khusus game. Checked exception: wajib ditangani pemanggil. 
public abstract class GameException extends Exception {
    protected GameException(String message) {
        super(message);
    }
}
