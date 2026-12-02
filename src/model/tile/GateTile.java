package model.tile;

import java.util.function.Predicate;

import util.Position;

public class GateTile extends Tile implements SwitchObserver {

    private GateState state;
    private boolean pendingClose;

    public GateTile(Position position) {
        this(position, GateState.CLOSED);
    }

    public GateTile(Position position, GateState initialState) {
        super(position);

        if (initialState == null) {
            throw new IllegalArgumentException(
                "Gate state cannot be null."
            );
        }

        this.state = initialState;
        this.pendingClose = false;
    }

    @Override
    public void onSwitchToggled() {

        if (pendingClose) {
            // Cancel pending closure and keep the gate open.
            pendingClose = false;
            state = GateState.OPEN;
        }

        else if (state == GateState.CLOSED) {
            state = GateState.OPEN;
        }

        else {
            // Gate remains open until its tile is unoccupied.
            pendingClose = true;
        }
    }

    /**
     * Attempts to close the gate if its position is unoccupied.
     */
    public boolean tryClose(Predicate<Position> isOccupied) {

        if (isOccupied == null) {
            throw new IllegalArgumentException(
                "Occupancy predicate cannot be null."
            );
        }

        if (!pendingClose) {
            return false;
        }

        if (isOccupied.test(position)) {
            return false;
        }

        state = GateState.CLOSED;
        pendingClose = false;

        return true;
    }

    public GateState getState() {
        return state;
    }

    public boolean isOpen() {
        return state == GateState.OPEN;
    }

    public boolean isPendingClose() {
        return pendingClose;
    }

    @Override
    public boolean isWalkable() {
        return isOpen();
    }

    @Override
    public boolean blocksExplosion() {
        return !isOpen();
    }

    @Override
    public char getSymbol() {
        return isOpen() ? 'g' : 'G';
    }
}
