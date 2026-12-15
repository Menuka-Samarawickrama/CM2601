package rescue.exceptions;

public class RecordFileException extends java.io.IOException {
    public RecordFileException(String message) { super(message); }
    public RecordFileException(String message, Throwable cause) { super(message, cause); }
}
