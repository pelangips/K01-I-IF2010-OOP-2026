package exception;

// Dilempar MapLoader / MapValidator kalau file map tidak valid. Game tidak boleh dimulai. 
public class InvalidMapException extends GameException {
    public InvalidMapException(String message) {
        super(message);
    }
}
