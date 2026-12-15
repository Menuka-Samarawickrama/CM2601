package rescue.exceptions;

public class DuplicateIncidentIdException extends IllegalArgumentException {
    public DuplicateIncidentIdException(String message) { super(message); }
}
