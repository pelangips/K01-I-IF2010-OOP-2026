package core;

final class BombMapLoop implements Runnable {

    private final GameWorld world;
    private long lastTickNanos = System.nanoTime();

    BombMapLoop(GameWorld world) {
        this.world = world;
    }

    @Override
    public void run() {
        // Pakai waktu nyata antar-tick agar hitung mundur bom tetap akurat saat jadwal thread bergeser.
        long now = System.nanoTime();
        double deltaTime = (now - lastTickNanos) / 1_000_000_000.0;
        lastTickNanos = now;

        world.updateBombsAndMap(deltaTime);
    }
}
