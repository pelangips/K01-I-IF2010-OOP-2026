package core;

// GameManager dan GUI memakai status yang sama untuk menentukan loop dan layar yang aktif.
public enum GameState {
    MENU,
    PLAYING,
    PAUSED,
    WIN,
    LOSE
}
