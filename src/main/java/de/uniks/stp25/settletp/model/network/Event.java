package de.uniks.stp25.settletp.model.network;

public class Event<T> {
    public final String event;
    public final T data;

    public Event(String event, T data) {
        this.event = event;
        this.data = data;
    }
}