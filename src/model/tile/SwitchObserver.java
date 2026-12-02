package model.tile;

/**
 * Observer interface for switch activation.
 */
@FunctionalInterface
public interface SwitchObserver {

    void onSwitchToggled();
}
