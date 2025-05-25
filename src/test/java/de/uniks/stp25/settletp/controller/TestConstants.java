package de.uniks.stp25.settletp.controller;

import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.User;

public class TestConstants {


    public static final User OWN_USER = new User("1", "own user", "offline", "0", "0", null);

    public static final LoginResult OWN_USER_LOGIN_RESULT = new LoginResult(
        OWN_USER.createdAt(),
        OWN_USER.updatedAt(),
        OWN_USER._id(),
        OWN_USER.name(),
        OWN_USER.status(),
        OWN_USER.avatar(),
        "access",
        "refresh");

}
