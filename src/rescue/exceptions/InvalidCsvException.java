package rescue.exceptions;

public class InvalidCsvException extends java.io.IOException {
    public InvalidCsvException(String message) { super(message); }
    public InvalidCsvException(String message, Throwable cause) { super(message, cause); }
}
