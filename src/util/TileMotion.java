package util;

public record TileMotion(Position origin, long startedAtNanos, double seconds, boolean facingLeft) {
    public TileMotion(Position origin, long startedAtNanos, double seconds) {
        this(origin, startedAtNanos, seconds, false);
    }
}
