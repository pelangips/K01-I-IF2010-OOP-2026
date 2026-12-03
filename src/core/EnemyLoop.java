package core;

final class EnemyLoop implements Runnable {

    private final GameWorld world;
    private long lastTickNanos = System.nanoTime();

    EnemyLoop(GameWorld world) {
        this.world = world;
    }

    @Override
    public void run() {
        // Waktu dipisah dari loop lain karena gerak musuh dan serangan boss punya tick sendiri.
        long now = System.nanoTime();
        double deltaTime = (now - lastTickNanos) / 1_000_000_000.0;
        lastTickNanos = now;

        world.updateEnemies(deltaTime);
    }
}
