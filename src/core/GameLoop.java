package core;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import core.command.Command;
import util.Direction;

final class GameLoop implements Runnable {

    static final int TICK_MILLIS = 16;

    private final GameWorld world;
    private final BlockingQueue<Command> commands = new ArrayBlockingQueue<>(16);
    private volatile Direction heldDirection;
    private long lastTickNanos = System.nanoTime();

    GameLoop(GameWorld world) {
        this.world = world;
    }

    void enqueue(Command command) {
        // Kalau antrean penuh, input baru dilepas biar Swing ga ikut nunggu.
        commands.offer(command);
    }

    void setHeldDirection(Direction direction) {
        heldDirection = direction;
    }

    @Override
    public void run() {
        long now = System.nanoTime();
        double deltaTime = (now - lastTickNanos) / 1_000_000_000.0;
        lastTickNanos = now;

        // Timer dan cooldown tetep jalan walaupun ga ada input.
        if (!world.updatePlayerAndTimer(deltaTime)) {
            return;
        }

        // Proses tap dan aksi lain dari antrean dulu supaya gerak yang ditahan tidak menghambat input.
        Command command = commands.poll();
        if (command != null) {
            command.execute(world);
        } else {
            Direction direction = heldDirection;
            if (direction != null) {
                world.movePlayer(direction);
            }
        }
    }
}
