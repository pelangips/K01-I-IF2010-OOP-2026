package model.enemy.boss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import model.enemy.boss.attack.AnglerSmashAttack;
import model.enemy.boss.attack.AttackContext;
import model.enemy.boss.attack.AttackPattern;
import model.enemy.boss.attack.BubbleAttack;
import model.enemy.boss.attack.TailSplashAttack;
import model.enemy.boss.attack.TsunamiAttack;
import model.enemy.projectile.Bubble;
import util.Direction;
import util.Position;

public class Leviathan extends Boss {
    public static final Position DEFAULT_SPAWN = new Position(7, 12);
    public static final double DEFAULT_SPEED = 0.0;
    public static final int DEFAULT_MAX_HEALTH = 8;

    private static final double OPENING_WARNING_DELAY_SECONDS = 3.0;
    private static final AttackPattern TSUNAMI = new TsunamiAttack();

    private final List<Bubble> activeBubbles;

    public Leviathan() {
        this(DEFAULT_SPAWN, DEFAULT_MAX_HEALTH);
    }

    public Leviathan(Position spawnPosition) {
        this(spawnPosition, DEFAULT_MAX_HEALTH);
    }

    public Leviathan(Position spawnPosition, int maxHealth) {
        super(spawnPosition, DEFAULT_SPEED, maxHealth, DEFAULT_SCORE, createDefaultPatterns());
        this.activeBubbles = new ArrayList<>();
        this.state = BossState.COOLDOWN;
        this.stateTimer = OPENING_WARNING_DELAY_SECONDS;
    }

    private static List<AttackPattern> createDefaultPatterns() {
        return List.of(new TailSplashAttack(), new AnglerSmashAttack(), new BubbleAttack(), TSUNAMI);
    }

    @Override
    protected AttackPattern chooseAttack(AttackContext context) {
        if (lastAttack == null && TSUNAMI.isUsable(context)) {
            return TSUNAMI;
        }
        return super.chooseAttack(context);
    }

    @Override 
    protected void startWarning(AttackPattern pattern, AttackContext context) {
        if(pattern instanceof AnglerSmashAttack && context != null) {
            Direction facingPlayer = AnglerSmashAttack.findDirectionToward(position, context.playerPos(), direction);
            if(facingPlayer != null) {
                this.direction = facingPlayer;
            }
        }
        super.startWarning(pattern, context);
    }

    @Override 
    protected void onAttackStart(AttackInstance attack) {
        // Buat proyektil dari target yang sudah dikunci begitu fase serangan dimulai.
        activeBubbles.clear();
        if(attack != null && attack.getPattern() instanceof BubbleAttack bubbleAttack) {
            activeBubbles.addAll(bubbleAttack.spawnBubbles(position, attack.getTargets()));
        }
    }

    @Override 
    protected void onAttackEnd(AttackInstance finishedAttack) {
        activeBubbles.clear();
    }

    @Override 
    public void takeDamage(int amount) {
        super.takeDamage(amount);
        if(!isAlive()) {
            activeBubbles.clear();
        }
    }

    public void updateProjectiles(double deltaTime, Predicate<Position> blocksMovement) {
        if(activeBubbles.isEmpty()) {
            return;
        }
        for(Bubble bubble : activeBubbles) {
            bubble.update(deltaTime, blocksMovement);
        }
        activeBubbles.removeIf(bubble -> !bubble.isActive());
    }

    @Override
    public boolean checkAttackHit(Position playerPos) {
        if(!isAlive() || state != BossState.ATTACKING || currentAttack == null) {
            return false;
        }
        if(currentAttack.getPattern() instanceof BubbleAttack) {
            if(currentAttack.hasHitPlayer()) {
                return false;
            }
            for(Bubble bubble : activeBubbles) {
                if(bubble.checkHit(playerPos)) {
                    currentAttack.markPlayerHit();
                    return true;
                }
            }
            return false;
        }
        return super.checkAttackHit(playerPos);
    }

    public List<Bubble> getActiveBubbles() {
        return Collections.unmodifiableList(activeBubbles);
    }

    @Override
    public char getSymbol() {
        return 'L';
    }

    @Override
    public boolean tryMove(Direction d, Predicate<Position> canEnter) {
        if (d != null) {
            this.direction = d;
        }
        return false;
    }
}
