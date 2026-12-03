package model.enemy.boss;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import model.enemy.Enemy;
import model.enemy.boss.attack.AttackContext;
import model.enemy.boss.attack.AttackPattern;
import util.Position;

public abstract class Boss extends Enemy {
    public static final double WARNING_DURATION = 1.0;
    public static final double COOLDOWN_DURATION = 5.0;
    public static final double VULNERABLE_DURATION = 4.0;
    public static final int DEFAULT_SCORE = 500;
    
    protected final int maxHealth;
    protected int currentPhase;
    protected BossState state;
    protected double stateTimer;
    protected double attackCooldown;
    protected boolean vulnerable;
    protected double vulnerableTimer;
    protected final List<AttackPattern> patterns;
    protected AttackPattern lastAttack;
    protected AttackInstance currentAttack;
    protected final Random random;

    protected Boss(Position position, double speed, int maxHealth, int scoreValue, List<AttackPattern> patterns) {
        super(position, speed, maxHealth, scoreValue);
        if (patterns == null || patterns.isEmpty()) {
            throw new IllegalArgumentException("Boss harus memiliki minimal 1 AttackPattern");
        }
        this.maxHealth = maxHealth;
        this.currentPhase = 1;
        this.state = BossState.IDLE;
        this.stateTimer = 0;
        this.attackCooldown = COOLDOWN_DURATION;
        this.vulnerable = false;
        this.vulnerableTimer = 0;
        this.patterns = List.copyOf(patterns);
        this.lastAttack = null;
        this.currentAttack = null;
        this.random = new Random();
    }

    protected void onPhaseChange() {}

    private void checkPhaseTransition() {
        if (currentPhase == 1 && health <= maxHealth / 2) {
            currentPhase = 2;
            onPhaseChange();
        }
    }

    protected AttackPattern chooseAttack(AttackContext context) {
        List<AttackPattern> usable = new ArrayList<>();
        for(AttackPattern p : patterns) {
            if (p.isUsable(context)) {
                usable.add(p);
            }
        }
        if (usable.isEmpty()) {
            return null;
        }
        // Sisihkan serangan sebelumnya hanya kalau masih ada pola lain yang bisa dipilih.
        if(usable.size() > 1 && lastAttack != null) {
           usable.remove(lastAttack);
        }
        return usable.get(random.nextInt(usable.size()));
    }

    protected void startWarning (AttackPattern pattern, AttackContext context) {
        Set<Position> targets = pattern.computeTargets(context);
        double duration = pattern.getDuration(currentPhase);
        currentAttack = new AttackInstance(pattern, targets, pattern.warningTiles(context, targets), direction, duration);
        lastAttack = pattern;
        state = BossState.WARNING;
        stateTimer = WARNING_DURATION;
    }

    private void enterAttacking() {
        state = BossState.ATTACKING;
        stateTimer = (currentAttack != null) ? currentAttack.getRemaining() : 0;
        onAttackStart(currentAttack);    
    }

    private void enterCooldown() {
        AttackInstance finished = currentAttack;
        boolean makesVulnerable = finished != null && finished.getPattern().makeBossVulnerable();
        onAttackEnd(finished);
        currentAttack = null;
        state = BossState.COOLDOWN;
        stateTimer = attackCooldown;
        if(makesVulnerable) {
            vulnerable = true;
            vulnerableTimer = VULNERABLE_DURATION;
        } else {
            vulnerable = false;
            vulnerableTimer = 0;
        }
    }

    private void updateVulnerability(double deltaTime) {
        if (!vulnerable) {
            return;
        }
        vulnerableTimer = Math.max(0, vulnerableTimer - deltaTime);
        if (vulnerableTimer == 0) {
            vulnerable = false;
        }
    }

    @Override
    public void takeDamage(int amount) {
        if (!isAlive() || !vulnerable || amount <= 0) {
            return;
        }
        super.takeDamage(amount);
        if (!isAlive()) {
            vulnerable = false;
            currentAttack = null;
            return;
        }
        checkPhaseTransition();
    }

    @Override
    public void update(double deltaTime) {
        super.update(deltaTime);
        if (!isAlive()) {
            return;
        }

        switch (state) {
            case WARNING -> {
                stateTimer = Math.max(0, stateTimer - deltaTime);
                if (stateTimer == 0) {
                    enterAttacking();
                }
            }
            case ATTACKING -> {
                if (currentAttack == null) {
                    enterCooldown();
                    return;
                }
                currentAttack.tick(deltaTime);
                stateTimer = currentAttack.getRemaining();
                if (currentAttack.isFinished()) {
                    enterCooldown();
                }
            }
            case COOLDOWN -> {
                stateTimer = Math.max(0, stateTimer - deltaTime);
                updateVulnerability(deltaTime);
                if (stateTimer == 0) {
                    vulnerable = false;
                    vulnerableTimer = 0;
                    state = BossState.IDLE;
                }
            }
            case IDLE -> {
                // Menunggu pemanggilan act(AttackContext) untuk memilih serangan baru
            }
        }
    }

    public void act(AttackContext context) {
        if(!isAlive() || state != BossState.IDLE || context == null) {
            return;
        }
        AttackPattern chosen = chooseAttack(context);
        if(chosen != null) {
            startWarning(chosen, context);
        }
    }

    public boolean checkAttackHit(Position playerPos) {
        if(!isAlive() || state != BossState.ATTACKING || currentAttack == null) {
            return false;
        }
        if(currentAttack.hasHitPlayer() || !currentAttack.isHit(playerPos)) {
            return false;
        }
        currentAttack.markPlayerHit();
        return true;
    }

    @Override
    public char getSymbol() {
        return 'B';
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public int getCurrentPhase() {
        return currentPhase;
    }

    public BossState getState() {
        return state;
    }

    public boolean isVulnerable() {
        return vulnerable;
    }

    public double getStateTimer() {
        return stateTimer;
    }

    public double getVulnerableTimer() {
        return vulnerableTimer;
    }

    public AttackInstance getCurrentAttack() {
        return currentAttack;
    }

    public Set<Position> getActiveTargets() {
        return (currentAttack == null) ? Set.of() : currentAttack.getTargets();
    }

    protected void onAttackStart(AttackInstance attack) {}

    protected void onAttackEnd(AttackInstance finishedAttack) {}
}

