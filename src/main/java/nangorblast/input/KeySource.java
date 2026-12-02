package nangorblast.input;

import java.io.IOException;
import java.util.Optional;

/** Sumber input nonblocking; empty berarti belum ada tombol yang dikenali. */
public interface KeySource extends AutoCloseable {
    Optional<InputKey> pollKey() throws IOException;

    @Override
    default void close() throws IOException {}
}
