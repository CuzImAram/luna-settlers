package de.uniks.stp25.settletp.util;

import java.util.Objects;
import java.util.stream.Stream;
import javafx.animation.PauseTransition;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.util.Duration;

/**
 * Utility class for JavaFX-related operations.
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

    /**
     * Disables the given node for the specified duration.
     *
     * @param node     the Node to disable
     * @param duration the Duration to disable it for
     */
    public static void disableFor(Node node, Duration duration) {
        node.setDisable(true);
        PauseTransition pause = new PauseTransition(duration);
        pause.setOnFinished(e -> node.setDisable(false));
        pause.play();
    }

    public static boolean isButton(Object target) {
        return target instanceof Button ||
            target instanceof Node &&
                Stream.iterate(((Node) target).getParent(),
                        Objects::nonNull,
                        node -> node.getParent())
                    .anyMatch(parent -> parent instanceof Button);
    }
}
