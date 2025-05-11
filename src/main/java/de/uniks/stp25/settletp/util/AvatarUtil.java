package de.uniks.stp25.settletp.util;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Base64;
import javax.imageio.ImageIO;

/**
 * Utility class for handling avatar images.
 */
public class AvatarUtil {

    /**
     * Converts an avatar image file to a Base64 encoded string.
     *
     * @param avatarPath the path to the avatar image file
     * @return the Base64 encoded string of the image, or null if an error occurs
     */
    public static String getBase64Avatar(String avatarPath) {
        if (avatarPath == null) {
            return null;
        }
        try {
            File file = new File(avatarPath);
            BufferedImage image = ImageIO.read(file);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            byte[] bytes = baos.toByteArray();
            return Base64.getEncoder().encodeToString(bytes);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

}