package de.uniks.stp25.settletp.util;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.fulib.fx.FulibFxApp;

public class ScreenshotUtil {

    public static final AppLogger log = AppLogger.of(ScreenshotUtil.class);

    public String captureAppBase64(FulibFxApp app, Pane pane) {
        if (pane == null) {
            log.error("SSU", "pane is null");
            return null;
        }

        Node root = app.stage().getScene().getRoot();
        WritableImage fxImage = root.snapshot(new SnapshotParameters(), null);
        BufferedImage fullImage = SwingFXUtils.fromFXImage(fxImage, null);

        Bounds paneBounds = pane.localToScene(pane.getBoundsInLocal());

        int centerX = (int) (paneBounds.getMinX() + paneBounds.getWidth() / 2);
        int centerY = (int) (paneBounds.getMinY() + paneBounds.getHeight() / 2);
        int cropSize = (int) Math.min(paneBounds.getWidth(), paneBounds.getHeight());

        int x = Math.max(0, centerX - cropSize / 2);
        int y = Math.max(0, centerY - cropSize / 2);
        int maxX = Math.min(x + cropSize, fullImage.getWidth());
        int maxY = Math.min(y + cropSize, fullImage.getHeight());

        int width = maxX - x;
        int height = maxY - y;

        BufferedImage cropped = fullImage.getSubimage(x, y, width, height);

        // Convert to RGB for JPEG
        BufferedImage rgbImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgbImage.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.drawImage(cropped, 0, 0, null);
        g.dispose();

        try {
            float quality = 0.9f;
            while (quality > 0.1f) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
                ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);

                writer.setOutput(new MemoryCacheImageOutputStream(baos));
                writer.write(null, new IIOImage(rgbImage, null, null), param);
                writer.dispose();

                byte[] imageBytes = baos.toByteArray();
                String base64 = Base64.getEncoder().encodeToString(imageBytes);

                if (base64.length() <= 65536) {
                    return "data:image/jpeg;base64," + base64;
                }

                quality -= 0.05f;
            }
        } catch (Exception e) {
            log.error("SSU", "failed to write JPEG image", e);
        }

        return null;
    }
}