package de.uniks.stp25.settletp.model;

public enum GameSetting {
    MAP_RADIUS("Map radius", 0, 10, 2),
    VICTORY_POINTS("Victory Points", 3, 15, 10),
    STARTING_RESOURCES("Starting Resources", 0, 20, 0);

    public final int min;
    public final int max;
    public final String name;
    public final int defaultValue;

    GameSetting(String name, int min, int max, int defaultValue){
        this.name = name;
        this.min = min;
        this.max = max;
        this.defaultValue = defaultValue;
    }
}
