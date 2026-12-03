package model.tile;

import java.util.ArrayList;
import java.util.List;

import model.entity.Player;
import model.map.GameMap;
import util.Position;

public class SwitchTile extends Tile {

    private final List<SwitchObserver> observers =
            new ArrayList<>();

    public SwitchTile(Position position) {
        super(position);
    }

    public void addObserver(SwitchObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(SwitchObserver observer) {
        observers.remove(observer);
    }

    // Iterasi salinan daftar gate agar notifikasi tetap aman jika daftar observer berubah.
    public void notifyObservers() {
        for (SwitchObserver observer :
                new ArrayList<>(observers)) {

            observer.onSwitchToggled();
        }
    }

    @Override
    public void onEnter(Player player, GameMap map) {
        super.onEnter(player, map);

        notifyObservers();
    }

    @Override
    public boolean isWalkable() {
        return true;
    }

    @Override
    public boolean blocksExplosion() {
        return false;
    }

    @Override
    public char getSymbol() {
        return 'S';
    }
}
