
import model.entity.Player;
import model.map.GameMap;
import model.tile.FloorTile;
import model.tile.GateState;
import model.tile.GateTile;
import model.tile.SwitchTile;
import util.Position;

public class SwitchGateTest {

    public static void main(String[] args) {

        GameMap map = new GameMap(14, 10);

        Position playerPosition = new Position(2, 2);
        Position gatePosition = new Position(2, 3);

        Player player = new Player(playerPosition);

        SwitchTile switchTile = new SwitchTile(playerPosition);
        GateTile gate = new GateTile(
            gatePosition,
            GateState.CLOSED
        );

        map.setTile(playerPosition, switchTile);
        map.setTile(gatePosition, gate);

        map.connectSwitchesAndGates();

        System.out.println("=== SWITCH & GATE TEST ===");

        // Test 1: Initial state
        check(
            "Gate initially CLOSED",
            gate.getState() == GateState.CLOSED
        );

        // Test 2: First switch activation
        switchTile.onEnter(player, map);

        check(
            "Switch opens Gate",
            gate.getState() == GateState.OPEN
        );

        // Test 3: Second switch activation
        switchTile.onEnter(player, map);

        check(
            "Second switch activation requests closure",
            gate.isPendingClose() && gate.isOpen()
        );

        // Test 4: Gate occupied
        map.retryPendingGateClosures(
            position -> position.equals(gatePosition)
        );

        check(
            "Gate remains OPEN while occupied",
            gate.isOpen() && gate.isPendingClose()
        );

        // Test 5: Gate becomes unoccupied
        map.retryPendingGateClosures(
            position -> false
        );

        check(
            "Gate closes after becoming unoccupied",
            gate.getState() == GateState.CLOSED
                && !gate.isPendingClose()
        );

        // Test 6: Switch opens Gate again
        switchTile.onEnter(player, map);

        check(
            "Switch can reopen Gate",
            gate.getState() == GateState.OPEN
        );

        System.out.println("\nSwitch & Gate testing completed.");
    }

    private static void check(String description, boolean result) {

        if (result) {
            System.out.println("[PASS] " + description);
        } else {
            System.out.println("[FAIL] " + description);
        }
    }
}
