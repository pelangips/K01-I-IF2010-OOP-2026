package model.enemy;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.function.Predicate;
import util.Direction;
import util.Position;

public final class Pathfinder {
    private static final int MAX_VISITED = 200;
    private Pathfinder() {}

    private static Position traceFirstStep(Position from, Position to, Map<Position, Position> cameFrom) {
        Position current = to;
        while (current != null && !from.equals(cameFrom.get(current))) {
            current = cameFrom.get(current);
        }
        return current;
    }

    public static Optional<Position> nextStep (Position from, Position to, Predicate<Position> canEnter) {
        if (from == null || to == null || from.equals(to)) {
            return Optional.empty();
        }
        // BFS menyimpan tile asal tiap langkah agar cukup mengembalikan satu langkah menuju target.
        Queue<Position> queue = new ArrayDeque<>();
        Map<Position, Position> cameFrom = new HashMap<>();

        queue.add(from);
        cameFrom.put(from, null);

        while(!queue.isEmpty() && cameFrom.size() <= MAX_VISITED) {
            Position current = queue.poll();

            for (Direction dir : Direction.values()) {
                Position next = current.translate(dir);

                if (cameFrom.containsKey(next)) {
                    continue;
                }
                boolean isTarget = next.equals(to);
                if (!isTarget && !canEnter.test(next)) {
                    continue;
                }

                cameFrom.put(next, current);
                if (isTarget) {
                    return Optional.ofNullable(traceFirstStep(from, to, cameFrom));
                }
                queue.add(next);
            }
        }
        return Optional.empty();
    }
    
}
