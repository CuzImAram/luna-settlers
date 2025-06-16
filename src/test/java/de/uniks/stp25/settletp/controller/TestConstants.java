package de.uniks.stp25.settletp.controller;

import de.uniks.stp25.settletp.model.*;
import java.util.List;

public class TestConstants {


    public static final User OWN_USER = new User("1", "own user", "offline", "0", "0", null);
    public static final User USER_2 = new User("2", "user 2", "offline", "0", "0", null);
    public static final User NEW_USER = new User("3", "newUser", "offline", "0", "0", null);
    public static final Player PLAYER = new Player("42", "1", "00000", 3, null, null);
    public static final LoginResult OWN_USER_LOGIN_RESULT = new LoginResult(
            OWN_USER.createdAt(),
            OWN_USER.updatedAt(),
            OWN_USER._id(),
            OWN_USER.name(),
            OWN_USER.status(),
            OWN_USER.avatar(),
            "access",
            "refresh");

    public static final Group GROUP_1=  new Group("0", "0", "group1",
        OWN_USER.name() + "-" + USER_2.name(), List.of(OWN_USER._id(), USER_2._id()));

    public static final Game GAME_1 = new Game(
            "0",
            "0",
            "game1",
            "GAME_1",
            OWN_USER._id(),
            0,
            false
    );

    public static final Game GAME_1_started = new Game(
        "0",
        "0",
        "game1",
        "GAME_1",
        OWN_USER._id(),
        0,
        true
    );

    public static final Game GAME_2 = new Game(
            "0",
            "0",
            "game2",
            "GAME_2",
            OWN_USER._id(),
            0,
            true
    );

    public static final Game GAME_3 = new Game(
            "0",
            "1",
            "game1",
            "GAME_1",
            OWN_USER._id(),
            0,
            false
    );

    public static final Member GAME_1_MEMBER_1 = new Member(
            "0",
            "0",
            GAME_1._id(),
            OWN_USER._id(),
            false,
        "#FF0000"
    );

    public static final Member GAME_1_MEMBER_2 = new Member(
            "0",
            "0",
            GAME_1._id(),
            USER_2._id(),
            false,
        "#FF0000"
    );

    public static final Member GAME_1_MEMBER_3 = new Member(
        "0",
        "0",
        GAME_1._id(),
        "3",
        false,
        "#FF0000"
    );

}
