package nangorblast.model;

/** Induk semua objek yang berada di map (player, enemy, bomb, power-up, dst). */
public abstract class Entity {
    protected Position position;
    protected boolean active = true;

    protected Entity(Position position) {
        this.position = position;
    }

    public Position getPosition() { return position; }
    public void setPosition(Position position) { this.position = position; }
    public boolean isActive() { return active; }
    public void deactivate() { this.active = false; }

    /** Simbol untuk tampilan CLI, sesuai legenda F07.2. */
    public abstract char symbol();
}
