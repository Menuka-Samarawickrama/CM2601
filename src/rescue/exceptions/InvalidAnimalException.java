package rescue.exceptions;

public class InvalidAnimalException extends IllegalArgumentException {
    public InvalidAnimalException(String message) { super(message); }
}
