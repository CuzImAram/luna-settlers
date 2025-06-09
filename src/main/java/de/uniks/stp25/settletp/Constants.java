package de.uniks.stp25.settletp;

import de.uniks.stp25.settletp.util.AvatarUtil;

public class Constants {

    // Load the default avatar resource (leading slash required for getResourceAsStream)
    public static final String DEFAULT_AVATAR_BASE64 = AvatarUtil.getBase64AvatarFromResource(
        "/de/uniks/stp25/settletp/assets/avatars/default_avatar.png"
    );

}
