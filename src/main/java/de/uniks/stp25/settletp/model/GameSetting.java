package de.uniks.stp25.settletp.model;

public enum GameSetting {
    MAP_RADIUS("Map radius", 2, 10),
    VICTORY_POINTS("Victory Points", 8, 14);

    public final int min;
    public final int max;
    public final String name;

    GameSetting(String name, int min, int max){
        this.name = name;
        this.min = min;
        this.max = max;
    }
}
