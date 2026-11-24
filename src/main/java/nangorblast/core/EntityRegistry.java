package nangorblast.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import nangorblast.model.Entity;

/** Koleksi entitas satu sesi. Akses dilakukan di bawah lock dunia game. */
public final class EntityRegistry<T extends Entity> {
    private final List<T> items = new ArrayList<>();

    public void add(T entity) {
        Objects.requireNonNull(entity, "Entitas tidak boleh null");
        if (!items.contains(entity)) {
            items.add(entity);
        }
    }

    /** Salinan daftar menjaga iterasi tetap aman saat update menambah entitas. */
    public List<T> all() {
        return List.copyOf(items);
    }

    public void removeInactive() {
        items.removeIf(entity -> !entity.isActive());
    }
}
