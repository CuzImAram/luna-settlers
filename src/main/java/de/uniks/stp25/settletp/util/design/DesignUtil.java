package de.uniks.stp25.settletp.util.design;

import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

public class DesignUtil {

    /**
     * Shake the given node for the given duration.
     *
     * @param node   the node to shake
     * @param millis the duration in milliseconds
     */
    public static void shake(Node node, int millis) {
        var tt = new TranslateTransition(Duration.millis(millis), node);
        tt.setFromX(0);
        tt.setByX(8);
        tt.setCycleCount(4);
        tt.setAutoReverse(true);
        tt.play();
    }

    /**
     * Shake the given nodes for the given duration.
     *
     * @param millis the duration in milliseconds
     * @param nodes  the nodes to shake
     */
    public static void shakeNodes(int millis, Node... nodes) {
        for (Node node : nodes) {
            shake(node, millis);
        }
    }

}
