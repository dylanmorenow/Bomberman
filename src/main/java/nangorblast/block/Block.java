package nangorblast.block;

import java.util.Objects;

import nangorblast.bomb.BombType;
import nangorblast.model.Position;

/**
 * KONTRAK BERSAMA. Block di map (F04). Tiga jenis: {@link IndestructibleBlock},
 * {@link DestructibleBlock}, dan {@link ReinforcedBlock}.
 *
 * <p>{@code active} bernilai false setelah block hancur. Penghapusan dari grid tetap
 * dilakukan pemanggil lewat {@code MapGrid.removeBlock} saat {@link #hitBy} mengembalikan true.
 */
public abstract class Block {
    protected final Position position;
    protected boolean active = true;

    protected Block(Position position) {
        this.position = Objects.requireNonNull(position, "position");
    }

    public Position position() {
        return position;
    }

    /** true selama block masih berada pada map (belum hancur). */
    public boolean isActive() {
        return active;
    }

    /** true jika block menghentikan penyebaran Explosion. Semua jenis block menghentikannya. */
    public boolean blocksExplosion() {
        return true;
    }

    /**
     * Dipanggil Explosion yang mengenai block ini. Jika block hancur, {@code active}
     * menjadi false.
     * @return true jika block hancur (mis. Reinforced hanya hancur oleh PUMPED).
     */
    public abstract boolean hitBy(BombType type);

    /** Simbol untuk tampilan CLI, sesuai legenda F07.2. */
    public abstract char symbol();
}
