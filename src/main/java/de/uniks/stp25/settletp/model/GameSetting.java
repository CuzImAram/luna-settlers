package de.uniks.stp25.settletp.model;

public enum GameSetting {
    MAP_RADIUS(2, 10),
    VICTORY_POINTS(8, 14);

    public final int min;
    public final int max;

    GameSetting(int min, int max){
        this.min = min;
        this.max = max;
    }
}
