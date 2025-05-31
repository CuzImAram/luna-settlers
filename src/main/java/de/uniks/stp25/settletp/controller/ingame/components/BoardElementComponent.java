package de.uniks.stp25.settletp.controller.ingame.components;

import javafx.scene.layout.StackPane;

/**
 * Abstract base class for all visual board elements (tiles, harbors, roads, etc.).
 * Encapsulates common behaviour like hover/click handling that every element should inherit.
 */
public abstract class BoardElementComponent extends StackPane {

    /**
     * Hook for subclasses to (re-)render their visuals. Called by controllers after the model
     * parameters were set or updated. Implementations should be idempotent and cheap.
     */
    public abstract void render();
}
