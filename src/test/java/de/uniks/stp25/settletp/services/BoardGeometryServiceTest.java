package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import javafx.embed.swing.JFXPanel;
import javafx.geometry.Point2D;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

@org.junit.jupiter.api.parallel.Execution(org.junit.jupiter.api.parallel.ExecutionMode.SAME_THREAD)
class BoardGeometryServiceTest {

    @BeforeAll
    static void bootFx() {
        new JFXPanel();
    }

    @Test
    void testGeometryUpdatesOnSizeChange() {
        BoardGeometryService svc = new BoardGeometryService();

        // initial centre of (0,0)
        double size1 = svc.hexSizeProperty().get();
        Point2D expected1 = HexCoordUtil.axialToPixel(new Axial(0, 0), size1);
        Point2D actual1 = svc.geometryProperty().get().centre(new Axial(0, 0));
        assertEquals(expected1, actual1);

        // change size → geometry should recompute
        svc.hexSizeProperty().set(150.0);
        Point2D expected2 = HexCoordUtil.axialToPixel(new Axial(0, 0), 150.0);
        Point2D actual2 = svc.geometryProperty().get().centre(new Axial(0, 0));
        assertEquals(expected2, actual2);
    }
}
