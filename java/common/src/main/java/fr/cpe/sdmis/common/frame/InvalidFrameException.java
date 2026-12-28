package fr.cpe.sdmis.common.frame;

public class InvalidFrameException extends RuntimeException {

    private final FrameError error;

    public InvalidFrameException(FrameError error) {
        super("Invalid frame: " + error);
        this.error = error;
    }

    public FrameError error() {
        return error;
    }
}
