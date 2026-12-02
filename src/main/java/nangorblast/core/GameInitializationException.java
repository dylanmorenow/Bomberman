package nangorblast.core;

/** Kegagalan pemuatan/validasi sesi yang dapat ditampilkan kembali di menu. */
public final class GameInitializationException extends Exception {
    public GameInitializationException(String message) {
        super(message);
    }

    public GameInitializationException(String message, Throwable cause) {
        super(message, cause);
    }
}
