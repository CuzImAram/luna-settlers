package de.uniks.stp25.settletp.util;

import javafx.scene.Node;

/**
 * Utility class for JavaFX related operations.
 */
public class JavaFxUtil {

    /**
     * Sets the visibility of the password field and the visible password field.
     *
     * @param visibleNode the node that is visible when the password is shown
     * @param maskedNode  the node that is visible when the password is hidden
     * @param visible     true if the password should be visible, false if it should be hidden
     */
    public static void setPasswordVisibility(Node visibleNode, Node maskedNode, boolean visible) {
        visibleNode.setVisible(visible);
        visibleNode.setManaged(visible);
        maskedNode.setVisible(!visible);
        maskedNode.setManaged(!visible);
    }

}
