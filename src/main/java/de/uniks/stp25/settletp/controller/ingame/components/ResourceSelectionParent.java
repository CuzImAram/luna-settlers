package de.uniks.stp25.settletp.controller.ingame.components;

/**
 * Interface for components that can act as parents to DiscardResourceComponent.
 * Provides methods needed for resource selection and discard logic.
 */
public interface ResourceSelectionParent {

    /**
     * Gets the current count of resources that have been selected/discarded.
     *
     * @return The current count of selected resources
     */
    int getCurrentDiscardedCount();

    /**
     * Gets the total number of resources that should be selected/discarded.
     *
     * @return The target number of resources to select
     */
    int getResourcesToDiscardCount();

    /**
     * Called when the resource selection state changes to update button states.
     */
    void updateDiscardButtonState();
}
