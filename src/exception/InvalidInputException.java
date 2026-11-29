package exception;

// Dilempar kalau input menu tidak valid. 
public class InvalidInputException extends GameException {
    public InvalidInputException(String message) {
        super(message);
    }
}
