package core;

final class ScoreManager {

    private static final int POINTS_PER_LIFE = 100;
    private static final int POINTS_PER_SECOND = 10;
    private int score;

    void addScore(int points) {
        score += points;
    }

    int getScore() {
        return score;
    }

    int computeFinalScore(int lives, int secondsLeft) {
        // Skor dasar tetep sama supaya bonus ga dobel waktu hasilnya ditampilkan ulang.
        return score + lives * POINTS_PER_LIFE + secondsLeft * POINTS_PER_SECOND;
    }
}
