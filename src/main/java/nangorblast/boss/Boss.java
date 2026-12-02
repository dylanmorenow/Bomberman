package nangorblast.boss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.enemy.Enemy;
import nangorblast.model.DamageSource;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.player.Player;

/** Induk boss (F05.3.1). Mengatur siklus serangan, jendela rentan, dan transisi fase. */
public abstract class Boss extends Enemy {
    private static final Logger log = LoggerFactory.getLogger(Boss.class);

    public static final double WARNING_DURATION = 1.0;
    public static final double COOLDOWN_DURATION = 5.0;
    public static final double VULNERABLE_DURATION = 4.0;
    public static final double INITIAL_COOLDOWN = 1.5;

    private static final double RETRY_DELAY = 0.25;
    private static final double EPS = 1e-9;

    protected final int maxHealth;
    protected int currentPhase = 1;
    protected final List<AttackPattern> availablePatterns = new ArrayList<>();
    protected AttackPattern currentPattern;
    protected AttackPattern lastPattern;
    protected BossState bossState = BossState.COOLDOWN;
    protected double stateTimer;
    protected double vulnerableTimer;
    protected boolean vulnerable;
    protected Set<Position> lockedTargetTiles = Set.of();
    protected final Set<Player> hitPlayersThisAttack = new HashSet<>();

    private final Random random;
    private Set<Position> bossArea = Set.of();

    protected Boss(Position position) {
        this(position, 8, 0.0, 500, INITIAL_COOLDOWN, new Random());
    }

    protected Boss(Position position, int maxHealth, double speed, int scoreValue,
                   double initialCooldown, Random random) {
        super(position, maxHealth, speed, scoreValue);
        if (!Double.isFinite(initialCooldown) || initialCooldown < 0) {
            throw new IllegalArgumentException("Cooldown awal tidak valid");
        }
        this.maxHealth = maxHealth;
        this.stateTimer = initialCooldown;
        this.random = Objects.requireNonNull(random);
    }

    protected final void registerPattern(AttackPattern pattern) {
        availablePatterns.add(Objects.requireNonNull(pattern));
    }

    /** Batas area pertarungan boss; jika kosong, mengikuti batas map dan block. */
    public void setBossArea(Set<Position> area) {
        Objects.requireNonNull(area);
        this.bossArea = area.isEmpty() ? Set.of() : Set.copyOf(area);
    }

    public Set<Position> getBossArea() { return bossArea; }
    public boolean isWithinBossArea(Position pos) { return bossArea.isEmpty() || bossArea.contains(pos); }
    public int getMaxHealth() { return maxHealth; }
    public int getCurrentPhase() { return currentPhase; }
    public BossState getBossState() { return bossState; }
    public AttackPattern getCurrentPattern() { return currentPattern; }
    public AttackPattern getLastPattern() { return lastPattern; }
    public List<AttackPattern> getAvailablePatterns() { return List.copyOf(availablePatterns); }

    public Set<Position> getWarningTiles() {
        return bossState == BossState.WARNING ? lockedTargetTiles : Set.of();
    }

    public Set<Position> getActiveTiles() {
        return bossState == BossState.ATTACKING ? lockedTargetTiles : Set.of();
    }

    public boolean isVulnerable() {
        return vulnerable && isAlive();
    }

    public double getVulnerableSeconds() {
        return isVulnerable() ? vulnerableTimer : 0;
    }

    @Override
    public char symbol() {
        return 'B';
    }

    @Override
    public void update(double dtSeconds, GameWorld world) {
        if (!Double.isFinite(dtSeconds) || dtSeconds < 0) {
            throw new IllegalArgumentException("Delta-time tidak valid");
        }
        Objects.requireNonNull(world);
        if (!isAlive() || bossState == BossState.DEFEATED) {
            return;
        }

        checkContactDamage(world);

        switch (bossState) {
            case COOLDOWN -> updateCooldown(dtSeconds, world);
            case WARNING -> updateWarning(dtSeconds, world);
            case ATTACKING -> updateAttacking(dtSeconds, world);
            case DEFEATED -> {}
        }
    }

    private void updateCooldown(double dt, GameWorld world) {
        if (vulnerable) {
            vulnerableTimer -= dt;
            if (vulnerableTimer <= EPS) {
                vulnerable = false;
                vulnerableTimer = 0.0;
                log.debug("{} tidak lagi rentan", getClass().getSimpleName());
            }
        }

        stateTimer -= dt;
        if (stateTimer <= EPS) {
            beginNextAttack(world);
        }
    }

    private void beginNextAttack(GameWorld world) {
        AttackPattern chosen = selectNextPattern(world);
        if (chosen == null) {
            stateTimer = RETRY_DELAY;
            return;
        }

        Set<Position> tiles = chosen.targetTiles(this, world);
        if (tiles == null || tiles.isEmpty()) {
            stateTimer = RETRY_DELAY;
            return;
        }

        // Kunci arah dan tile sejak WARNING agar tidak berubah sampai serangan selesai (F05.3.1 poin 5).
        chosen.resolveDirection(this, world).ifPresent(this::setDirection);
        lockedTargetTiles = Collections.unmodifiableSet(new LinkedHashSet<>(tiles));
        currentPattern = chosen;
        bossState = BossState.WARNING;
        stateTimer = WARNING_DURATION;
        vulnerable = false;
        vulnerableTimer = 0.0;

        log.info("{} WARNING: {} (fase {}, arah {}, {} tile)",
                getClass().getSimpleName(), chosen, currentPhase, direction, lockedTargetTiles.size());
    }

    private void updateWarning(double dt, GameWorld world) {
        stateTimer -= dt;
        if (stateTimer <= EPS) {
            hitPlayersThisAttack.clear();
            bossState = BossState.ATTACKING;
            stateTimer = currentPattern.durationSeconds(currentPhase);
            currentPattern.onAttackStart(this, world, lockedTargetTiles);
            log.info("{} ATTACKING: {} ({}s)", getClass().getSimpleName(), currentPattern, stateTimer);
            applyAttackDamage(world);
        }
    }

    private void updateAttacking(double dt, GameWorld world) {
        currentPattern.onAttackTick(this, world, lockedTargetTiles, dt);
        applyAttackDamage(world);
        checkContactDamage(world);

        stateTimer -= dt;
        if (stateTimer <= EPS) {
            finishAttack();
        }
    }

    private void finishAttack() {
        AttackPattern finished = currentPattern;
        boolean opensWindow = finished.makesVulnerable();

        lastPattern = finished;
        currentPattern = null;
        lockedTargetTiles = Set.of();
        hitPlayersThisAttack.clear();
        bossState = BossState.COOLDOWN;
        stateTimer = COOLDOWN_DURATION;
        vulnerable = opensWindow;
        vulnerableTimer = opensWindow ? VULNERABLE_DURATION : 0.0;

        log.info("{} selesai {}, cooldown {}s (vulnerable={})",
                getClass().getSimpleName(), finished, COOLDOWN_DURATION, vulnerable);
    }

    private void applyAttackDamage(GameWorld world) {
        for (Player player : world.players()) {
            if (player == null || !player.isActive() || hitPlayersThisAttack.contains(player)) {
                continue;
            }
            if (lockedTargetTiles.contains(player.getPosition())
                    && player.receiveHit(DamageSource.BOSS_ATTACK, world)) {
                hitPlayersThisAttack.add(player);
            }
        }
    }

    /** Pilih pola acak dari yang valid; hindari pola yang sama 2x berturut-turut jika ada pilihan lain. */
    protected AttackPattern selectNextPattern(GameWorld world) {
        List<AttackPattern> candidates = new ArrayList<>();
        for (AttackPattern p : availablePatterns) {
            if (p.canUse(this, world)) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        if (candidates.size() > 1 && lastPattern != null) {
            candidates.remove(lastPattern);
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    @Override
    public boolean takeDamage(int amount, DamageSource source) {
        if (!isAlive() || !vulnerable || amount <= 0 || source == null) {
            return false;
        }
        health = Math.max(0, health - amount);
        log.info("{} kena {} damage ({}), HP={}/{}", getClass().getSimpleName(), amount, source, health, maxHealth);
        checkPhaseTransition();
        if (health == 0) {
            bossState = BossState.DEFEATED;
            vulnerable = false;
            vulnerableTimer = 0.0;
            currentPattern = null;
            lockedTargetTiles = Set.of();
            hitPlayersThisAttack.clear();
            deactivate();
            notifyDefeated();
        }
        return true;
    }

    protected void checkPhaseTransition() {
        if (currentPhase == 1 && health > 0 && health <= maxHealth / 2) {
            currentPhase = 2;
            log.info("{} masuk Fase 2 (HP={}/{})", getClass().getSimpleName(), health, maxHealth);
            onPhaseChanged(currentPhase);
        }
    }

    protected abstract void onPhaseChanged(int newPhase);
}
