package model.map;

import java.util.function.Consumer;
import util.Position;

public class Grid<T> {
    private final T[][] cells;
    private final int width;
    private final int height;

    @SuppressWarnings("unchecked")
    public Grid(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                "Grid dimensions must be positive."
            );
        }

        this.width = width;
        this.height = height;
        this.cells = (T[][]) new Object[height][width];
    }

    // Koordinat map dimulai dari 1, sedangkan indeks array dimulai dari 0.
    public T get(Position p) {
        checkBounds(p);
        return cells[p.row() - 1][p.col() - 1];
    }

    public void set(Position p, T value) {
        checkBounds(p);
        cells[p.row() - 1][p.col() - 1] = value;
    }

    public void forEach(Consumer<T> action) {
        if (action == null) {
            throw new IllegalArgumentException("Action cannot be null.");
        }

        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                T value = cells[row][col];
                if (value != null) {
                    action.accept(value);
                }
            }
        }
    }

    public boolean isInside(Position p) {
        return p != null
            && p.row() >= 1 && p.row() <= height
            && p.col() >= 1 && p.col() <= width;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    private void checkBounds(Position p) {
        if (!isInside(p)) {
            throw new IndexOutOfBoundsException(
                "Position outside grid: " + p
            );
        }
    }
}
