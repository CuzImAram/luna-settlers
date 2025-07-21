package de.uniks.stp25.settletp;

import de.uniks.stp25.settletp.util.AvatarUtil;
import de.uniks.stp25.settletp.util.MapTemplateUtil;

public class Constants {

    // Load the default avatar resource (leading slash required for getResourceAsStream)
    public static final String DEFAULT_AVATAR_BASE64 = AvatarUtil.getBase64AvatarFromResource(
        "/de/uniks/stp25/settletp/assets/avatars/default_avatar.png"
    );

    // Load the default map template resource (leading slash required for getResourceAsStream)
    public static final String DEFAULT_MAP_TEMPLATE_BASE64 = MapTemplateUtil.getBase64MapTemplateFromResource(
        "/de/uniks/stp25/settletp/assets/icons/map_fallback.png"
    );

    /**
     * Global development flag.  If set to {@code true} additional debug information such as
     * coordinate labels for tiles, roads and building vertices are rendered on the board.  Keep
     * this disabled in production builds to avoid unnecessary clutter and potential performance
     * overhead.
     */
    public static final boolean DEV_MODE = true;
    public static final boolean FULLSCREEN = false;

}
