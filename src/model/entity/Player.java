package model.entity;

import exception.BombPlacementException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;
import model.bomb.Bomb;
import model.bomb.BombFactory;
import model.bomb.BombType;
import model.bomb.RemoteBomb;
import model.powerup.PowerUpType;
import util.Direction;
import util.Position;

// player yg dikendalikan pemain 
public class Player extends MovableEntity implements Damageable {
    // nilai awal & batas maksimum dari spek
    public static final int START_LIVES = 3;
    public static final int MAX_LIVES = 5;
    public static final int START_BOMB_CAPACITY = 1;
    public static final int MAX_BOMB_CAPACITY = 3;
    public static final int START_BLAST_RANGE = 1;
    public static final int MAX_BLAST_RANGE = 5;
    public static final double INVULNERABLE_DURATION = 1.5;
    public static final double DEFAULT_SPEED = 4.0;   
    public static final double SPEED_UP_STEP = 0.5;   // +50% dari kecepatan awal
    public static final double MAX_SPEED_BONUS = 1.0; // maks +100%

    private int lives = START_LIVES;
    // Pisahkan jumlah nyawa yang hilang dari sisa nyawa karena Heart bisa menambahkannya kembali.
    private int livesLost;
    private int bombCapacity = START_BOMB_CAPACITY;
    private int activeBombs = 0;
    private int blastRange = START_BLAST_RANGE;
    private final double baseSpeed;
    private double speedBonus = 0;          
    private double terrainMultiplier = 1.0; 
    private boolean invulnerable = false;
    private double invulnerableTimer = 0;
    private boolean remoteUnlocked = false;
    private boolean respawnPending = false;
    private BombType selectedBombType = BombType.NORMAL;
    private final Position spawnPoint;
    private final List<RemoteBomb> remoteBombs = new ArrayList<>(); // remote bomb yg masih aktif

    public Player(Position spawnPoint) {
        this(spawnPoint, DEFAULT_SPEED);
    }

    public Player(Position spawnPoint, double baseSpeed) {
        super(spawnPoint, baseSpeed);
        this.spawnPoint = spawnPoint;
        this.baseSpeed = baseSpeed;
    }

    // bom

    // pasang bom di tile tempat player berdiri
    // canPlaceAt dari luar (GameWorld) buat ngecek tile-nya bisa ditaruh bom ga (misal udah ada bom lain)
    public Bomb placeBomb(Predicate<Position> canPlaceAt) throws BombPlacementException {
        if (activeBombs >= bombCapacity) {
            throw new BombPlacementException("Kapasitas bom penuh (" + bombCapacity + ")");
        }
        if (!canPlaceAt.test(position)) {
            throw new BombPlacementException("Tile ini tidak bisa ditempati bom");
        }
        Bomb bomb = BombFactory.create(selectedBombType, this, position);
        activeBombs++;
        if (bomb instanceof RemoteBomb remote) remoteBombs.add(remote);
        return bomb;
    }

    // ganti jenis bom buat pemasangan berikutnya
    // return false kalo milih remote tapi belom punya remote detonator
    public boolean selectBomb(BombType type) {
        if (type == BombType.REMOTE && !remoteUnlocked) return false;
        selectedBombType = type;
        return true;
    }

    // DETONATE: picu semua remote bomb aktif, return false kalo ga ada yg bisa dipicu
    public boolean detonateRemoteBombs() {
        if (remoteBombs.isEmpty()) return false;
        for (RemoteBomb bomb : remoteBombs) bomb.trigger();
        return true;
    }

    // dipanggil Bomb pas udah meledak, biar kapasitasnya balik
    public void onBombFinished(Bomb bomb) {
        activeBombs = Math.max(0, activeBombs - 1);
        remoteBombs.remove(bomb);
    }

    // nyawa & respawn 

    // kena ledakan/serangan/enemy = nyawa -1 (berapapun amount-nya)
    @Override
    public void takeDamage(int amount) {
        if (invulnerable || !isAlive()) return;
        lives--;
        livesLost++;
        if (isAlive()) respawnPending = true; // nanti GameWorld manggil respawn()
    }

    @Override
    public boolean isAlive() {
        return lives > 0;
    }

    // balik ke spawn point, kalo ketempatan cari tile kosong terdekat pake BFS
    // isFree dari luar: tile bisa dilalui & ga ada entity lain
    public void respawn(Predicate<Position> isFree) {
        Position target = findNearestFree(spawnPoint, isFree);
        setPosition(target != null ? target : spawnPoint);
        invulnerable = true;
        invulnerableTimer = INVULNERABLE_DURATION;
        moveCooldown = 0;
        respawnPending = false;
    }

    // BFS dari start, berhenti di tile pertama yg free
    private Position findNearestFree(Position start, Predicate<Position> isFree) {
        Queue<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty() && visited.size() < 500) {
            Position p = queue.poll();
            if (isFree.test(p)) return p;
            for (Direction d : Direction.values()) {
                Position next = p.translate(d);
                if (next.row() < 0 || next.col() < 0) continue;
                if (visited.add(next)) queue.add(next);
            }
        }
        return null;
    }

    // power-up 

    public void applyPowerUp(PowerUpType type) {
        switch (type) {
            case BOMB_UP -> bombCapacity = Math.min(bombCapacity + 1, MAX_BOMB_CAPACITY);
            case FIRE_UP -> blastRange = Math.min(blastRange + 1, MAX_BLAST_RANGE);
            case SPEED_UP -> speedBonus = Math.min(speedBonus + SPEED_UP_STEP, MAX_SPEED_BONUS);
            case REMOTE_DETONATOR -> remoteUnlocked = true;
            case HEART -> lives = Math.min(lives + 1, MAX_LIVES);
        }
    }

    // gerak 

    // dipanggil GameWorld tiap player pindah tile (water tile = 0.5, tile lain = 1.0)
    public void setTerrainMultiplier(double multiplier) {
        // Cooldown dari langkah tadi disesuaiin sama tile tempat player berdiri sekarang.
        moveCooldown *= terrainMultiplier / multiplier;
        this.terrainMultiplier = multiplier;
    }

    // speed yg berlaku = kecepatan awal x (1 + bonus speed up) x efek tile
    @Override
    protected double getEffectiveSpeed() {
        return baseSpeed * (1 + speedBonus) * terrainMultiplier;
    }

    @Override
    public void update(double deltaTime) {
        super.update(deltaTime); // ngurangin moveCooldown
        if (invulnerable) {
            invulnerableTimer -= deltaTime;
            if (invulnerableTimer <= 0) {
                invulnerable = false;
                invulnerableTimer = 0;
            }
        }
    }

    @Override
    public char getSymbol() {
        return 'P';
    }

    // getter
    public int getLives() { return lives; }
    public int getLivesLost() { return livesLost; }
    public int getBombCapacity() { return bombCapacity; }
    public int getActiveBombs() { return activeBombs; }
    public int getBlastRange() { return blastRange; }
    public double getSpeed() { return getEffectiveSpeed(); }
    public boolean isInvulnerable() { return invulnerable; }
    public boolean isRemoteUnlocked() { return remoteUnlocked; }
    public boolean isRespawnPending() { return respawnPending; }
    public BombType getSelectedBombType() { return selectedBombType; }
    public Position getSpawnPoint() { return spawnPoint; }
}
