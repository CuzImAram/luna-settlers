package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.*;

import javafx.embed.swing.JFXPanel;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ControllerUtilTest {

    @BeforeAll
    static void initFx() {
        new JFXPanel();
    }

    @Test
    void tintImageMultipliesPixelValues() {
        // create 1×1 white image (rgba 1,1,1,1)
        WritableImage src = new WritableImage(1, 1);
        src.getPixelWriter().setColor(0, 0, Color.WHITE);

        // apply 50% red tint (0.5,0,0)
        Color tint = new Color(0.5, 0, 0, 1);
        WritableImage tinted = (WritableImage) ControllerUtil.tintImage(src, tint);

        Color result = tinted.getPixelReader().getColor(0, 0);
        // Expect red channel 0.5, green/blue 0
        assertEquals(0.5, result.getRed(), 0.01);
        assertEquals(0.0, result.getGreen(), 0.01);
        assertEquals(0.0, result.getBlue(), 0.01);
        assertEquals(1.0, result.getOpacity(), 1e-6);
    }
}
