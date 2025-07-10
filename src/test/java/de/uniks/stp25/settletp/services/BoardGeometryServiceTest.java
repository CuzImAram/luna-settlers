package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.util.HexGridUtil.Axial;
import javafx.geometry.Point2D;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BoardGeometryServiceTest {

    @Test
    @DisplayName("geometry updates when hex size property changes")
    void geometryReactsToSize() {
        BoardGeometryService svc = new BoardGeometryService();
        Axial sample = new Axial(1, 0);
        Point2D centreBefore = svc.geometryProperty().get().centre(sample);

        svc.hexSizeProperty().set(200.0);
        Point2D centreAfter = svc.geometryProperty().get().centre(sample);

        assertNotEquals(centreBefore, centreAfter);
        assertTrue(centreAfter.getX() > centreBefore.getX());
    }
}
