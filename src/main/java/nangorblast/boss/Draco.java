package nangorblast.boss;

import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.Position;

/** Boss Green Garden: Draco (F05.3.2). HP 8, Fase 2 di HP <= 4, score 500. */
public class Draco extends Boss {
    private static final Logger log = LoggerFactory.getLogger(Draco.class);

    public static final int MAX_HEALTH = 8;
    public static final int SCORE_VALUE = 500;

    public Draco(Position spawnPosition) {
        this(spawnPosition, INITIAL_COOLDOWN, new Random());
    }

    public Draco(Position spawnPosition, Random random) {
        this(spawnPosition, INITIAL_COOLDOWN, random);
    }

    public Draco(Position spawnPosition, double initialCooldown, Random random) {
        super(spawnPosition, MAX_HEALTH, 0.0, SCORE_VALUE, initialCooldown, random);
        registerPattern(new FireBreathAttack());
        registerPattern(new BiteAttack());
        registerPattern(new SwoopAttack());
        registerPattern(new WingGustAttack());
    }

    @Override
    protected void onPhaseChanged(int newPhase) {
        log.info("Draco masuk Fase {}", newPhase);
    }
}
