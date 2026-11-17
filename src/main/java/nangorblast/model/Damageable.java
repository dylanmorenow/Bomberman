package nangorblast.model;

/** Objek yang bisa menerima damage (player, normal enemy, boss). */
public interface Damageable {
    /**
     * @return true jika damage benar-benar diterima;
     *         false jika sedang kebal (player invulnerable / boss tidak rentan).
     */
    boolean takeDamage(int amount, DamageSource source);
}
