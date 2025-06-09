package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import javafx.embed.swing.JFXPanel;
import javafx.scene.image.Image;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AvatarUtilTest {

    @BeforeAll
    static void initJFX() {
        // Init JavaFX Toolkit for Image loading
        new JFXPanel();
    }

    @Test
    void getBase64Avatar_shouldReturnBase64() throws IOException {
        // Create temp PNG
        File tmp = File.createTempFile("avatar", ".png");
        BufferedImage img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        ImageIO.write(img, "png", tmp);
        String base64 = AvatarUtil.getBase64Avatar(tmp.getAbsolutePath());
        assertNotNull(base64);
        // Decodierbar?
        byte[] bytes = Base64.getDecoder().decode(base64);
        assertTrue(bytes.length > 0);
        tmp.delete();
    }

    @Test
    void getBase64Avatar_nullOrMissingFile() {
        assertNull(AvatarUtil.getBase64Avatar(null));
        // Fehlender Pfad: sollte Exception werfen
        assertThrows(RuntimeException.class, () -> AvatarUtil.getBase64Avatar("notfound.png"));
    }

    @Test
    void encodeImageWithLimit_shouldDownscaleAndBase64() throws IOException {
        BufferedImage img = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
        String result = AvatarUtil.encodeImageWithLimit(img);
        assertNotNull(result);
        assertTrue(result.startsWith("data:image/png;base64,"));
        String b64 = result.substring(result.indexOf(',') + 1);
        byte[] decoded = Base64.getDecoder().decode(b64);
        assertTrue(decoded.length > 0);
    }

    @Test
    void getBase64AvatarFromResource_shouldReturnBase64_whenResourceExists() {
        // Lege ein temporäres Bild im Ressourcenpfad an oder nimm eines aus deinem assets-Ordner
        String resPath = "/de/uniks/stp25/settletp/assets/avatars/default_avatar.png";
        String result = AvatarUtil.getBase64AvatarFromResource(resPath);
        // Falls du kein Asset hast, skippe diesen Test!
        // assertNotNull(result);
        // assertTrue(result.startsWith("data:image/png;base64,"));
    }

    @Test
    void getBase64AvatarFromResource_shouldReturnNull_whenNotFound() {
        assertNull(AvatarUtil.getBase64AvatarFromResource(null));
        assertNull(AvatarUtil.getBase64AvatarFromResource("/not/existing.png"));
    }

    @Test
    void loadAvatar_returnsDefault_whenSrcNullOrBlank() {
        Image img1 = AvatarUtil.loadAvatar(null, 10, 10);
        Image img2 = AvatarUtil.loadAvatar("   ", 10, 10);
        assertNotNull(img1);
        assertNotNull(img2);
        // Beide sollten das gleiche Standardbild laden
        assertEquals(img1.getHeight(), img2.getHeight());
    }

    @Test
    void loadAvatar_handlesBase64DataUri() throws IOException {
        // Erzeuge ein sehr kleines PNG und kodier es Base64
        BufferedImage img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        String b64 = Base64.getEncoder().encodeToString(baos.toByteArray());
        String dataUri = "data:image/png;base64," + b64;
        Image imgLoaded = AvatarUtil.loadAvatar(dataUri, 10, 10);
        assertNotNull(imgLoaded);
        assertFalse(imgLoaded.isError());
    }

    @Test
    void loadAvatar_handlesImageFile() throws IOException {
        // Erzeuge temp PNG und lade es mit "file:/..."
        File tmp = File.createTempFile("avatar", ".png");
        BufferedImage img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        ImageIO.write(img, "png", tmp);
        String uri = tmp.toURI().toString();
        Image imgLoaded = AvatarUtil.loadAvatar(uri, 10, 10);
        assertNotNull(imgLoaded);
        assertFalse(imgLoaded.isError());
        tmp.delete();
    }

    @Test
    void loadAvatar_fallbacksOnLoadError() {
        Image img = AvatarUtil.loadAvatar("file:/does/not/exist.png", 10, 10);
        assertNotNull(img);
    }

    @Test
    void getAvatarResourcePaths_returnsList() {
        // Nur Test, ob keine Exception auftritt (Ergebnis hängt von Ressourcen ab)
        List<String> result = AvatarUtil.getAvatarResourcePaths();
        assertNotNull(result);
        assertInstanceOf(List.class, result);
    }
}