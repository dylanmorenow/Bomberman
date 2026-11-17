package nangorblast.block;

import nangorblast.bomb.BombType;
import nangorblast.model.Position;

/** KONTRAK BERSAMA. Block di map (implementasi 3 jenis: Tepan). */
public interface Block {
    Position position();

    /** true jika block menghentikan penyebaran Explosion. */
    boolean blocksExplosion();

    /**
     * Dipanggil Explosion yang mengenai block ini.
     * @return true jika block hancur (mis. Reinforced hanya hancur oleh PUMPED).
     */
    boolean hitBy(BombType type);
}
