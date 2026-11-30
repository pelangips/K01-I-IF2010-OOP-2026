package model.powerup;

import model.entity.Entity;
import model.entity.Player;
import util.Position;

// power-up yg ada di map, diambil kalo player nginjek tile-nya 
public class PowerUp extends Entity {
    private final PowerUpType type;

    public PowerUp(Position position, PowerUpType type) {
        super(position);
        this.type = type;
    }

    // kasih efek ke player terus ilang dari map
    public void applyTo(Player player) {
        if (!isActive()) return;
        player.applyPowerUp(type);
        deactivate();
    }

    public PowerUpType getType() { return type; }

    // huruf kecil biar ga bentrok sama simbol map
    @Override
    public char getSymbol() {
        return switch (type) {
            case BOMB_UP -> 'b';
            case FIRE_UP -> 'f';
            case SPEED_UP -> 's';
            case REMOTE_DETONATOR -> 'd';
            case HEART -> 'h';
        };
    }
}