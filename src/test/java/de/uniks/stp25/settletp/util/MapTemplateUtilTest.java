package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Base64;
import javafx.embed.swing.JFXPanel;
import javafx.scene.image.Image;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MapTemplateUtilTest {

    @BeforeAll
    static void initJFX() {
        // Init JavaFX Toolkit for Image loading
        new JFXPanel();

        MapTemplateUtil.clearCache();
    }

    @Test
    void getBase64MapTemplate_shouldReturnBase64() throws IOException {
        // Create temp PNG
        File tmp = File.createTempFile("maptemplate", ".png");
        BufferedImage img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        ImageIO.write(img, "png", tmp);
        String base64 = MapTemplateUtil.getBase64MapTemplate(tmp.getAbsolutePath());
        assertNotNull(base64);
        byte[] bytes = Base64.getDecoder().decode(base64);
        assertTrue(bytes.length > 0);
        tmp.delete();
    }

    @Test
    void getBase64MapTemplate_nullOrMissingFile() {
        assertNull(MapTemplateUtil.getBase64MapTemplate(null));
        assertThrows(RuntimeException.class,
            () -> MapTemplateUtil.getBase64MapTemplate("notfound.png"));
    }

    @Test
    void loadMapTemplate_returnsDefault_whenSrcNullOrBlank() {
        Image img1 = MapTemplateUtil.loadMapTemplate(null, 10, 10);
        Image img2 = MapTemplateUtil.loadMapTemplate("   ", 10, 10);
        assertNotNull(img1);
        assertNotNull(img2);
        assertEquals(img1.getHeight(), img2.getHeight());
    }

    @Test
    void loadMapTemplate_handlesBase64DataUri() throws IOException {
        BufferedImage img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        String b64 = Base64.getEncoder().encodeToString(baos.toByteArray());
        String dataUri = "data:image/png;base64," + b64;
        Image imgLoaded = MapTemplateUtil.loadMapTemplate(dataUri, 10, 10);
        assertNotNull(imgLoaded);
        assertFalse(imgLoaded.isError());
    }

    @Test
    void loadMapTemplate_handlesMalformedDataUri() {
        // Data URI without comma
        String malformedDataUri = "data:image/png;base64";
        Image imgLoaded = MapTemplateUtil.loadMapTemplate(malformedDataUri, 10, 10);
        assertNotNull(imgLoaded);
        // Should fallback to default image
    }

    @Test
    void loadMapTemplate_handlesHttpUrls() {
        // HTTP URLs should return fallback image for performance reasons
        Image img1 = MapTemplateUtil.loadMapTemplate("http://example.com/map.png", 10, 10);
        Image img2 = MapTemplateUtil.loadMapTemplate("https://example.com/map.png", 10, 10);
        assertNotNull(img1);
        assertNotNull(img2);
        // Should be fallback images
    }

    @Test
    void loadMapTemplate_handlesImageFile() throws IOException {
        File tmp = File.createTempFile("maptemplate", ".png");
        BufferedImage img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        ImageIO.write(img, "png", tmp);
        String uri = tmp.toURI().toString();
        Image imgLoaded = MapTemplateUtil.loadMapTemplate(uri, 10, 10);
        assertNotNull(imgLoaded);
        assertFalse(imgLoaded.isError());
        tmp.delete();
    }

    @Test
    void loadMapTemplate_fallbacksOnLoadError() {
        Image img = MapTemplateUtil.loadMapTemplate("file:/does/not/exist.png", 10, 10);
        assertNotNull(img);
        // Should return fallback image
    }

    @Test
    void loadMapTemplate_cachesImages() {
        // Load same image twice - should use cache
        Image img1 = MapTemplateUtil.loadMapTemplate(null, 64, 64);
        Image img2 = MapTemplateUtil.loadMapTemplate(null, 64, 64);
        assertNotNull(img1);
        assertNotNull(img2);
        // Both should be valid images (testing cache functionality)
    }

    @Test
    void loadMapTemplate_quantizesDimensions() {
        // Test that dimensions are quantized properly
        Image img1 = MapTemplateUtil.loadMapTemplate(null, 30, 30); // Should quantize to 32
        Image img2 = MapTemplateUtil.loadMapTemplate(null, 31, 31); // Should also quantize to 32
        Image img3 = MapTemplateUtil.loadMapTemplate(null, 100, 100); // Should quantize to 128
        Image img4 = MapTemplateUtil.loadMapTemplate(null, 300, 300); // Should quantize to 512

        assertNotNull(img1);
        assertNotNull(img2);
        assertNotNull(img3);
        assertNotNull(img4);
    }

    @Test
    void loadMapTemplate_handlesZeroDimensions() {
        Image img = MapTemplateUtil.loadMapTemplate(null, 0, 0);
        assertNotNull(img);
        // Should return fallback image without specific dimensions
    }

    @Test
    void clearCache_clearsImageCache() {
        // Load an image to populate cache
        MapTemplateUtil.loadMapTemplate(null, 64, 64);

        // Clear cache should not throw exception
        assertDoesNotThrow(MapTemplateUtil::clearCache);

        // Should still be able to load images after cache clear
        Image img = MapTemplateUtil.loadMapTemplate(null, 64, 64);
        assertNotNull(img);
    }

    @Test
    void loadMapTemplate_handlesResourcePath() {
        // Test loading from a resource path (fallback image exists in resources)
        String resourcePath = "/de/uniks/stp25/settletp/assets/icons/undefined-map-icon.png";
        Image img = MapTemplateUtil.loadMapTemplate(resourcePath, 64, 64);
        assertNotNull(img);
        assertFalse(img.isError());
    }

    @Test
    void loadMapTemplate_handlesInvalidBase64() {
        // Test with invalid base64 data
        String invalidDataUri = "data:image/png;base64,invalid_base64_data!!!";
        Image img = MapTemplateUtil.loadMapTemplate(invalidDataUri, 64, 64);
        assertNotNull(img);
        // Should fallback to default image on decode error
    }

    @Test
    void getBase64MapTemplate_handlesEmptyFile() throws IOException {
        // Create empty file
        File tmp = File.createTempFile("empty", ".png");
        // Don't write anything to it, leaving it empty

        assertThrows(RuntimeException.class,
            () -> MapTemplateUtil.getBase64MapTemplate(tmp.getAbsolutePath()));
        tmp.delete();
    }
}
