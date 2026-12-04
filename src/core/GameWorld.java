package core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

import core.WorldSnapshot.SoundEvents;
import core.WorldSnapshot.SpriteView;
import exception.BombPlacementException;
import model.bomb.Bomb;
import model.bomb.BombType;
import model.bomb.Explosion;
import model.bomb.ExplosionHandler;
import model.bomb.ExplosionResult;
import model.enemy.ChaseEnemy;
import model.enemy.NormalEnemy;
import model.enemy.Pathfinder;
import model.enemy.PatrolEnemy;
import model.enemy.boss.BossState;
import model.enemy.boss.Leviathan;
import model.enemy.boss.attack.AttackContext;
import model.enemy.boss.attack.BubbleAttack;
import model.enemy.projectile.Bubble;
import model.entity.Player;
import model.map.GameMap;
import model.map.MapValidator;
import model.powerup.PowerUp;
import model.powerup.PowerUpSpawner;
import model.powerup.PowerUpType;
import model.tile.Tile;
import util.Direction;
import util.Position;

public final class GameWorld {

    private static final double NORMAL_ENEMY_SPEED = 2.0;
    private static final Set<Position> CHASE_SPAWNS = Set.of(new Position(6, 3), new Position(9, 13));

    // Koordinat ini ngikut map Blue Resort. Tiap rute mulai dari tile spawn-nya.
    private static final Map<Position, List<Position>> PATROL_ROUTES = Map.of(
        new Position(3, 12), List.of(
            new Position(3, 12), new Position(3, 13), new Position(4, 13), new Position(4, 12)
        ),
        new Position(6, 3), List.of(
            new Position(6, 3), new Position(6, 4), new Position(7, 4), new Position(7, 3)
        ),
        new Position(8, 7), List.of(
            new Position(8, 7), new Position(8, 6), new Position(9, 6), new Position(9, 7)
        ),
        new Position(9, 2), List.of(
            new Position(9, 2), new Position(9, 3), new Position(8, 3), new Position(8, 2)
        ),
        new Position(9, 13), List.of(
            new Position(9, 13), new Position(9, 12), new Position(8, 12), new Position(8, 13)
        )
    );

    private final GameMap currentMap;
    private final Player player;
    private final List<NormalEnemy> enemies = new ArrayList<>();
    private Leviathan boss;
    private final ReentrantLock lock = new ReentrantLock();
    private final List<Bomb> bombs = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private final ExplosionHandler explosionHandler;
    private final GameTimer timer = new GameTimer();
    private final ScoreManager scoreManager = new ScoreManager();
    private int playerSteps;
    private int detonations;
    private int bombsPlaced;
    private int powerUpsCollected;
    private String message = "";
    private int lastBossPhase = 1;

    GameWorld(GameMap map) {
        this.currentMap = map;

        Position playerSpawn = map.getPlayerSpawn();
        this.player = new Player(playerSpawn);
        createEnemies();

        Position bossSpawn = map.getBossSpawn();
        if (bossSpawn != null) {
            boss = new Leviathan(bossSpawn);
        }

        loadPlacedPowerUps();

        PowerUpSpawner powerUpSpawner = new PowerUpSpawner();
        reserveRemoteDetonator(powerUpSpawner);
        this.explosionHandler = new ExplosionHandler(map, powerUpSpawner);
    }

    private void loadPlacedPowerUps() {

        currentMap.getPowerUpSpawns().forEach(
            (position, type) -> {
                powerUps.add(new PowerUp(position, type));
            }
        );
    }

    private void createEnemies() {
        for (Position spawn : currentMap.getEnemySpawns()) {
            List<Position> route = findPatrolRoute(spawn);
            if (CHASE_SPAWNS.contains(spawn)) {
                enemies.add(new ChaseEnemy(spawn, NORMAL_ENEMY_SPEED, route));
            } else {
                enemies.add(new PatrolEnemy(spawn, NORMAL_ENEMY_SPEED, route));
            }
        }
    }

    private List<Position> findPatrolRoute(Position spawn) {
        List<Position> route = PATROL_ROUTES.get(spawn);
        if (route != null && route.stream().allMatch(this::canCross)) {
            return route;
        }

        // Kalau config diganti, cari satu langkah yang masih bisa dipatroli dari spawn.
        for (Direction direction : Direction.values()) {
            Position next = spawn.translate(direction);
            if (canCross(next) && !currentMap.getEnemySpawns().contains(next)
                    && !next.equals(currentMap.getBossSpawn())
                    && !next.equals(currentMap.getPlayerSpawn())) {
                return List.of(spawn, next);
            }
        }
        return List.of(spawn);
    }

    private void reserveRemoteDetonator(PowerUpSpawner powerUpSpawner) {
        MapValidator validator = new MapValidator();

        // Power-Up yang sudah ditempatkan dan dapat dicapai sudah memenuhi jaminan.
        if (validator.hasReachableRemoteDetonator(currentMap)) {
            return;
        }

        // Jika belum ada, jamin drop pada Destructible Block yang dapat diserang.
        Position guaranteedBlock =
            validator.findReachableDestructibleBlock(currentMap);

        if (guaranteedBlock != null) {
            powerUpSpawner.addGuaranteedDrop(
                guaranteedBlock,
                PowerUpType.REMOTE_DETONATOR
            );
        }
    }

    public boolean movePlayer(Direction direction) {
        lock.lock();
        try {
            if (checkResultLocked() != GameState.PLAYING) {
                return false;
            }

            // Jika tile tujuan ditempati bom, pemain mencoba menendangnya ke arah gerakan.
            Position target = player.getPosition().translate(direction);
            Bomb bombAtTarget = getActiveBombAt(target);
            if (bombAtTarget != null && !kickBomb(bombAtTarget, direction)) {
                return false;
            }

            if (!player.tryMove(direction, this::tryEnterPlayerTile)) {
                return false;
            }

            // Catat langkah setelah gerak berhasil supaya menabrak penghalang tidak memicu suara.
            playerSteps++;
            enterPlayerTile();
            applyExplosionDamage();
            applyEnemyDamage();
            currentMap.retryPendingGateClosures(this::isOccupied);
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Menendang bom satu tile pertama ke arah gerakan pemain.
     * Pergerakan selanjutnya dilanjutkan otomatis oleh updateBombsAndMap.
     */
    private boolean kickBomb(Bomb bomb, Direction direction) {
        // Bom yang sudah berada di dalam ledakan tidak boleh ditendang.
        if (isCoveredByActiveExplosion(bomb.getPosition())) {
            bomb.trigger();
        }

        if (!bomb.startKick(direction)) {
            return false;
        }

        Position nextPosition = bomb.getPosition().translate(direction);
        if (!canBombEnter(nextPosition, bomb)) {
            bomb.stopMoving();
            return false;
        }

        boolean advanced = bomb.advanceOneTile();
        if (!advanced) {
            bomb.stopMoving();
            return false;
        }

        // Bom yang ditendang ke tile yang sedang terkena ledakan langsung terpicu.
        if (isCoveredByActiveExplosion(bomb.getPosition())) {
            bomb.trigger();
        }
        return true;
    }

    private boolean tryEnterPlayerTile(Position position) {
        if (!canCross(position)) {
            return false;
        }

        if (hasEnemyAt(position)) {
            damagePlayer();
            return false;
        }

        if (position.equals(currentMap.getExit()) && !allEnemiesDefeated()) {
            message = "Defeat all enemies and Leviathan to open the exit.";
            return false;
        }
        return true;
    }

    private boolean canCross(Position position) {
        if (!currentMap.isInside(position)) {
            return false;
        }

        Tile tile = currentMap.getTile(position);
        // Yang dicek tile tujuan, jadi player masih bisa keluar dari tile bomnya sendiri.
        return tile.isWalkable() && !hasActiveBombAt(position);
    }

    private boolean hasActiveBombAt(Position position) {
        return getActiveBombAt(position) != null;
    }

    private Bomb getActiveBombAt(Position position) {
        for (Bomb bomb : bombs) {
            if (bomb.isActive() && bomb.getPosition().equals(position)) {
                return bomb;
            }
        }
        return null;
    }

    /**
     * Memeriksa apakah tile dapat dimasuki bom yang sedang ditendang.
     * Bom lain, pemain, musuh, dan tile yang tidak walkable menghentikan gerakan.
     */
    private boolean canBombEnter(Position position, Bomb movingBomb) {
        if (!currentMap.isInside(position)) {
            return false;
        }

        Tile tile = currentMap.getTile(position);
        if (tile == null || !tile.isWalkable()) {
            return false;
        }

        if (player.isAlive() && player.getPosition().equals(position)) {
            return false;
        }

        if (hasEnemyAt(position)) {
            return false;
        }

        for (Bomb otherBomb : bombs) {
            if (otherBomb != movingBomb && otherBomb.isActive()
                    && otherBomb.getPosition().equals(position)) {
                return false;
            }
        }

        return true;
    }

    private boolean isCoveredByActiveExplosion(Position position) {
        for (Explosion explosion : explosions) {
            if (explosion.isActive() && explosion.covers(position)) {
                return true;
            }
        }
        return false;
    }

    private boolean isOccupied(Position position) {
        return (player.isAlive() && player.getPosition().equals(position))
            || hasActiveBombAt(position) || hasEnemyAt(position);
    }

    private boolean hasEnemyAt(Position position) {
        if (boss != null && boss.isAlive() && boss.getPosition().equals(position)) {
            return true;
        }

        for (NormalEnemy enemy : enemies) {
            if (enemy.isAlive() && enemy.getPosition().equals(position)) {
                return true;
            }
        }
        return false;
    }

    private boolean canEnemyEnter(Position position) {
        return canCross(position) && !hasEnemyAt(position);
    }

    private void enterPlayerTile() {
        Position position = player.getPosition();
        Tile tile = currentMap.getTile(position);
        tile.onEnter(player, currentMap);

        for (PowerUp powerUp : powerUps) {
            if (powerUp.isActive() && powerUp.getPosition().equals(position)) {
                powerUp.applyTo(player);
                powerUpsCollected++;
                if (powerUp.getType() == PowerUpType.REMOTE_DETONATOR) {
                    message = "Remote Bomb unlocked.";
                }
            }
        }
        powerUps.removeIf(powerUp -> !powerUp.isActive());
    }

    public void placeBomb() {
        lock.lock();
        try {
            if (checkResultLocked() != GameState.PLAYING) {
                return;
            }

            Bomb bomb = player.placeBomb(this::canCross);
            bombs.add(bomb);
            // Percobaan yang ditolak tidak memicu suara karena bom belum masuk ke map.
            bombsPlaced++;
            message = "";
        } catch (BombPlacementException exception) {
            message = exception.getMessage();
        } finally {
            lock.unlock();
        }
    }

    public void selectBomb(BombType type) {
        lock.lock();
        try {
            if (checkResultLocked() != GameState.PLAYING) {
                return;
            }

            if (player.selectBomb(type)) {
                message = "";
            } else {
                message = "Collect a Remote Detonator to select Remote Bomb.";
            }
        } finally {
            lock.unlock();
        }
    }

    public void detonateRemoteBombs() {
        lock.lock();
        try {
            if (checkResultLocked() != GameState.PLAYING) {
                return;
            }

            if (player.detonateRemoteBombs()) {
                message = "";
            } else {
                message = "No active Remote Bombs.";
            }
        } finally {
            lock.unlock();
        }
    }

    boolean updatePlayerAndTimer(double deltaTime) {
        lock.lock();
        try {
            if (checkResultLocked() != GameState.PLAYING) {
                return false;
            }
            timer.tick(deltaTime);
            if (timer.isTimeUp()) {
                return false;
            }

            player.update(deltaTime);
            return true;
        } finally {
            lock.unlock();
        }
    }

    GameState checkResult() {
        lock.lock();
        try {
            return checkResultLocked();
        } finally {
            lock.unlock();
        }
    }

    // Tiap perubahan world cek hasil karena executor berhenti setelah tick aktif selesai.
    private GameState checkResultLocked() {
        if (timer.isTimeUp() || !player.isAlive()) {
            return GameState.LOSE;
        }
        if (allEnemiesDefeated() && player.getPosition().equals(currentMap.getExit())) {
            return GameState.WIN;
        }
        return GameState.PLAYING;
    }

    private boolean allEnemiesDefeated() {
        return enemies.isEmpty() && boss == null;
    }

    void updateEnemies(double deltaTime) {
        Map<ChasePath, Position> chaseSteps = planChaseSteps(deltaTime);
        lock.lock();
        try {
            if (checkResultLocked() != GameState.PLAYING) {
                return;
            }
            for (NormalEnemy enemy : enemies) {
                enemy.update(deltaTime);
                if (enemy instanceof ChaseEnemy chaseEnemy) {
                    // Cek ulang target dan tile tujuan karena world bisa berubah saat BFS.
                    chaseEnemy.act(player.getPosition(), this::canEnemyEnter,
                        (from, to) -> Optional.ofNullable(chaseSteps.get(new ChasePath(from, to))));
                } else if (enemy instanceof PatrolEnemy patrolEnemy) {
                    patrolEnemy.act(this::canEnemyEnter);
                }
            }

            if (boss != null) {
                updateBoss(deltaTime);
            }

            // Musuh yang masuk area ledakan langsung kena di tick dia pindah.
            applyExplosionDamage();
            applyEnemyDamage();
            currentMap.retryPendingGateClosures(this::isOccupied);
        } finally {
            lock.unlock();
        }
    }

    private Map<ChasePath, Position> planChaseSteps(double deltaTime) {
        List<ChasePath> paths = new ArrayList<>();
        Set<Position> openTiles = new HashSet<>();
        lock.lock();
        try {
            if (checkResultLocked() != GameState.PLAYING) {
                return Map.of();
            }
            for (NormalEnemy enemy : enemies) {
                if (enemy instanceof ChaseEnemy chaseEnemy) {
                    Position target = chaseEnemy.getPathTarget(player.getPosition(), deltaTime);
                    if (target != null) {
                        paths.add(new ChasePath(enemy.getPosition(), target));
                    }
                }
            }
            if (paths.isEmpty()) {
                return Map.of();
            }
            currentMap.forEachTile(tile -> {
                if (canEnemyEnter(tile.getPosition())) {
                    openTiles.add(tile.getPosition());
                }
            });
        } finally {
            lock.unlock();
        }

        // BFS hanya membaca salinan. Player dan bom bisa mengubah world selama pencarian.
        Map<ChasePath, Position> steps = new HashMap<>();
        for (ChasePath path : paths) {
            Pathfinder.nextStep(path.from(), path.to(), openTiles::contains)
                .ifPresent(step -> steps.put(path, step));
        }
        return steps;
    }

    private record ChasePath(Position from, Position to) {
    }

    private void updateBoss(double deltaTime) {
        BossState previousState = boss.getState();
        boss.update(deltaTime);
        if (boss.getState() == BossState.IDLE) {
            AttackContext context = new AttackContext(
                boss.getPosition(), boss.getDirection(), boss.getCurrentPhase(), player.getPosition(),
                this::blocksBossAttack, currentMap.getHeight(), currentMap.getWidth()
            );
            boss.act(context);
        } else if (previousState == BossState.ATTACKING && boss.getState() == BossState.ATTACKING) {
            // Bubble baru dibuat pas warning selesai, jadi delta warning ga motong durasinya.
            boss.updateProjectiles(deltaTime, this::blocksBossAttack);
        }
    }

    private boolean blocksBossAttack(Position position) {
        return !currentMap.isInside(position) || currentMap.hasActiveBlockAt(position);
    }

    private void applyEnemyDamage() {
        if (!player.isAlive() || player.isInvulnerable()) {
            return;
        }

        Position playerPosition = player.getPosition();
        if (hasEnemyAt(playerPosition) || (boss != null && boss.checkAttackHit(playerPosition))) {
            damagePlayer();
        }
    }

    private void damagePlayer() {
        player.takeDamage(1);
        respawnPlayer();
    }

    private void respawnPlayer() {
        if (player.isRespawnPending()) {
            // Respawn langsung ngasih invulnerability, termasuk kalau beberapa serangan numpuk.
            player.respawn(position -> canCross(position) && !hasEnemyAt(position));
            enterPlayerTile();
        }
    }

    void updateBombsAndMap(double deltaTime) {
        lock.lock();
        try {
            if (checkResultLocked() != GameState.PLAYING) {
                return;
            }
            // Ledakan baru ditambah setelah yang lama di-update, biar durasinya utuh.
            for (Explosion explosion : explosions) {
                explosion.update(deltaTime);
            }
            explosions.removeIf(explosion -> !explosion.isActive());

            for (Bomb bomb : bombs) {
                if (!bomb.isActive()) {
                    continue;
                }

                bomb.update(deltaTime);

                // Cek chain reaction sebelum bom sempat meluncur lagi.
                if (isCoveredByActiveExplosion(bomb.getPosition())) {
                    bomb.trigger();
                }

                // Bom meluncur otomatis dengan kecepatan KICK_SPEED sampai terhalang.
                if (!bomb.shouldExplode() && bomb.canAdvance()) {
                    Position nextPosition = bomb.getPosition().translate(bomb.getMovementDirection());

                    if (canBombEnter(nextPosition, bomb)) {
                        bomb.advanceOneTile();

                        // Perpindahan ke tile yang sedang terkena ledakan juga memicu chain reaction.
                        if (isCoveredByActiveExplosion(bomb.getPosition())) {
                            bomb.trigger();
                        }
                    } else {
                        bomb.stopMoving();
                    }
                }
            }

            ExplosionResult result = explosionHandler.resolve(bombs);
            detonations += result.explosions().size();
            explosions.addAll(result.explosions());
            powerUps.addAll(result.newPowerUps());
            bombs.removeIf(bomb -> !bomb.isActive());

            applyExplosionDamage();
            // Gate bisa nutup setelah bom yang tadi nahan gate selesai meledak.
            currentMap.retryPendingGateClosures(this::isOccupied);
        } finally {
            lock.unlock();
        }
    }

    private void applyExplosionDamage() {
        for (Explosion explosion : explosions) {
            explosionHandler.applyDamage(explosion, enemies);
            // Baru catat hit saat boss rentan, biar ledakan aktif masih bisa kena pas cooldown mulai.
            if (boss != null && boss.isVulnerable()) {
                explosionHandler.applyDamage(explosion, List.of(boss));
            }

            if (player.isAlive() && !player.isInvulnerable()) {
                explosionHandler.applyDamage(explosion, List.of(player));
                respawnPlayer();
            }
        }
        removeDefeatedEnemies();
    }

    private void removeDefeatedEnemies() {
        boolean wasExitLocked = !allEnemiesDefeated();
        for (NormalEnemy enemy : enemies) {
            if (!enemy.isAlive()) {
                scoreManager.addScore(enemy.getScoreValue());
            }
        }
        // Hapus setelah poin dicatat supaya musuh yang sama ga dihitung di tick berikutnya.
        enemies.removeIf(enemy -> !enemy.isAlive());

        if (boss != null && !boss.isAlive()) {
            scoreManager.addScore(boss.getScoreValue());
            boss = null;
        } else if (boss != null && boss.getCurrentPhase() > lastBossPhase) {
            lastBossPhase = boss.getCurrentPhase();
            message = "Leviathan enters Phase 2!";
        }

        if (wasExitLocked && allEnemiesDefeated()) {
            message = "All enemies defeated. Reach the exit.";
        }
    }

    public WorldSnapshot snapshot() {
        lock.lock();
        try {
            char[][] terrain = new char[currentMap.getHeight()][currentMap.getWidth()];
            currentMap.forEachTile(tile -> writeSymbol(terrain, tile.getPosition(), tile.getSymbol()));
            List<SpriteView> sprites = new ArrayList<>();

            for (PowerUp powerUp : powerUps) {
                sprites.add(new SpriteView(powerUp.getSymbol(), powerUp.getPosition()));
            }
            for (Bomb bomb : bombs) {
                sprites.add(new SpriteView(bomb.getSymbol(), bomb.getPosition(), bomb.getTileMotion()));
            }
            for (NormalEnemy enemy : enemies) {
                char symbol = enemy instanceof ChaseEnemy ? 'C' : enemy.getSymbol();
                sprites.add(new SpriteView(symbol, enemy.getPosition(), enemy.getTileMotion()));
            }
            if (boss != null) {
                sprites.add(new SpriteView(boss.getSymbol(), boss.getPosition()));
            }
            for (Explosion explosion : explosions) {
                for (Position position : explosion.getAffectedTiles()) {
                    sprites.add(new SpriteView(explosion.getSymbol(), position));
                }
            }

            Position playerPosition = player.isAlive() ? player.getPosition() : null;
            int bombCapacity = player.getBombCapacity();
            List<SpriteView> projectiles = boss == null ? List.of() : boss.getActiveBubbles().stream()
                .map(bubble -> new SpriteView(bubble.getSymbol(), bubble.getPosition(), bubble.getTileMotion()))
                .toList();
            return new WorldSnapshot(
                terrain, List.copyOf(sprites), copyBossEffects(), playerPosition, player.getLives(),
                scoreManager.getScore(), timer.getRemainingSeconds(),
                player.getSelectedBombType(), bombCapacity - player.getActiveBombs(),
                bombCapacity, enemies.size(), boss == null ? 0 : boss.getHealth(),
                boss != null && boss.isVulnerable(), message, player.getTileMotion(), projectiles, player.isInvulnerable(),
                new SoundEvents(playerSteps, player.getLivesLost(), detonations, bombsPlaced, powerUpsCollected)
            );
        } finally {
            lock.unlock();
        }
    }

    private char[][] copyBossEffects() {
        char[][] effects = new char[currentMap.getHeight()][currentMap.getWidth()];
        if (boss == null) {
            return effects;
        }

        if (boss.getState() == BossState.WARNING) {
            for (Position position : boss.getCurrentAttack().getWarningTiles()) {
                writeSymbol(effects, position, '!');
            }
        } else if (boss.getState() == BossState.ATTACKING) {
            if (boss.getCurrentAttack().getPattern() instanceof BubbleAttack) {
                for (Bubble bubble : boss.getActiveBubbles()) {
                    writeSymbol(effects, bubble.getPosition(), bubble.getSymbol());
                }
            } else {
                for (Position position : boss.getActiveTargets()) {
                    writeSymbol(effects, position, '~');
                }
            }
        }
        return effects;
    }

    public char[][] copyMapSymbols() {
        WorldSnapshot snapshot = snapshot();
        char[][] symbols = snapshot.mapSymbols();
        if (snapshot.playerPosition() != null) {
            writeSymbol(symbols, snapshot.playerPosition(), player.getSymbol());
        }
        return symbols;
    }

    private static void writeSymbol(char[][] symbols, Position position, char symbol) {
        symbols[position.row() - 1][position.col() - 1] = symbol;
    }

    public GameMap getMap() {
        return currentMap;
    }

    public Player getPlayer() {
        return player;
    }

    public int getScore() {
        lock.lock();
        try {
            return scoreManager.getScore();
        } finally {
            lock.unlock();
        }
    }

    public int getFinalScore(GameState result) {
        lock.lock();
        try {
            if (result == GameState.WIN) {
                return scoreManager.computeFinalScore(player.getLives(), timer.getRemainingSeconds());
            }
            return scoreManager.getScore();
        } finally {
            lock.unlock();
        }
    }

    public int getRemainingSeconds() {
        lock.lock();
        try {
            return timer.getRemainingSeconds();
        } finally {
            lock.unlock();
        }
    }
}
