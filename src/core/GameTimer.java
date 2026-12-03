package core;

final class GameTimer {

    private static final int START_SECONDS = 300;
    private double remainingSeconds = START_SECONDS;

    void tick(double deltaTime) {
        remainingSeconds = Math.max(0, remainingSeconds - deltaTime);
    }

    int getRemainingSeconds() {
        // HUD baru turun satu angka setelah satu detik penuh lewat.
        return (int) Math.ceil(remainingSeconds);
    }

    boolean isTimeUp() {
        return remainingSeconds <= 0;
    }
}
