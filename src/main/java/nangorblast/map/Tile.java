package nangorblast.map;

import java.util.Objects;
import java.util.Optional;

import nangorblast.block.Block;

/** Satu petak pada map: jenis dasar ({@link TileType}) dan block opsional di atasnya. */
public class Tile {
    private final TileType type;
    private Block block; // null = tidak ada block

    public Tile(TileType type) {
        this(type, null);
    }

    public Tile(TileType type, Block block) {
        this.type = Objects.requireNonNull(type, "type");
        this.block = block;
    }

    public TileType getType() {
        return type;
    }

    public Optional<Block> getBlock() {
        return Optional.ofNullable(block);
    }

    /** Pasang block, atau {@code null} untuk mengosongkan tile. */
    public void setBlock(Block block) {
        this.block = block;
    }

    /** Tile bisa dilalui selama tidak ada block di atasnya. Bomb dan entitas dicek GameWorld.isFree. */
    public boolean isWalkable() {
        return block == null;
    }
}
