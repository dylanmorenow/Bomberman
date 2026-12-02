package nangorblast.map;

/** Map gagal dibaca, di-parse, atau divalidasi. Checked: engine wajib menanganinya. */
public class InvalidMapException extends Exception {
    public InvalidMapException(String message) {
        super(message);
    }

    public InvalidMapException(String message, Throwable cause) {
        super(message, cause);
    }
}
