package de.uniks.stp25.settletp.controller;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.DevelopmentCard;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.RobDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import java.util.List;
import java.util.Map;

public class TestConstants {


    public static final User OWN_USER = new User("1", "own user", "offline", "0", "0", null);
    public static final User USER_2 = new User("2", "user 2", "offline", "0", "0", null);
    public static final User NEW_USER = new User("3", "newUser", "offline", "0", "0", null);
    public static final LoginResult OWN_USER_LOGIN_RESULT = new LoginResult(
        OWN_USER.createdAt(),
        OWN_USER.updatedAt(),
        OWN_USER._id(),
        OWN_USER.name(),
        OWN_USER.status(),
        OWN_USER.avatar(),
        "access",
        "refresh");

    public static final Group GROUP_1 = new Group("0", "0", "group1",
        OWN_USER.name() + "-" + USER_2.name(), List.of(OWN_USER._id(), USER_2._id()));

    public static final Message MESSAGE_1 = new Message("2021-01-01T12:00:00Z",
        "2021-01-01T12:01:00Z", "m1",
        OWN_USER._id(), "Msg1");
    public static final Message MESSAGE_2 = new Message("2021-01-01T12:02:00Z",
        "2021-01-01T12:03:00Z", "m2",
        USER_2._id(), "Msg2");

    public static final Message GAME_MESSAGE_1 = new Message("2021-01-01T12:00:00Z",
        "2021-01-01T12:00:00Z", "m1",
        OWN_USER._id(), "Hello");
    public static final Message GAME_MESSAGE_2 = new Message("2021-01-01T12:01:00Z",
        "2021-01-01T12:01:00Z", "m2", USER_2._id(),
        "World");

    public static final Game GAME_1 = new Game(
        "0",
        "1",
        "game1",
        "GAME_1",
        OWN_USER._id(),
        0,
        false,
        null
    );

    public static final Game GAME_1_started = new Game(
        "0",
        "0",
        "game1",
        "GAME_1",
        OWN_USER._id(),
        0,
        true,
        null
    );

    public static final Game GAME_2 = new Game(
        "0",
        "0",
        "game2",
        "GAME_2",
        OWN_USER._id(),
        0,
        true,
        null
    );

    public static final Game GAME_3 = new Game(
        "0",
        "1",
        "game1",
        "GAME_1",
        OWN_USER._id(),
        0,
        false,
        null
    );

    public static final Member GAME_1_MEMBER_1 = new Member(
        "0",
        "0",
        GAME_1._id(),
        OWN_USER._id(),
        false,
        "#FF0000",
        false
    );

    public static final Member GAME_1_MEMBER_2 = new Member(
        "0",
        "0",
        GAME_1._id(),
        USER_2._id(),
        false,
        "#FF0000",
        false
    );

    public static final Player PLAYER = new Player(GAME_2._id(), "1", "00000", true, 3, Map.of(
        Resources.GRAIN, 1, Resources.BRICK, 2),
        Map.of(BuildingEnum.SETTLEMENT, 8, BuildingEnum.CITY, 1, BuildingEnum.ROAD, 10), 2, 0,
        false, false,
        null, null, 0);
    public static final Player PLAYER_2 = new Player(GAME_2._id(), "2", "00000", true, 5, Map.of(
        Resources.GRAIN, 3, Resources.BRICK, 1), null, 1, 0, false, false, null, null, 0);
    public static final Player PLAYER_UPDATED = new Player(GAME_2._id(), "2", "00000", true, 5,
        Map.of(
            Resources.GRAIN, 4, Resources.BRICK, 2), null, 4, 6, false, true, null,
        List.of(new DevelopmentCard("knight", true, false),
            new DevelopmentCard("knight", true, false), new DevelopmentCard("knight", true, false),
            new DevelopmentCard("monopoly", true, false),
            new DevelopmentCard("knight", false, false)), 0);

    public static final Friend PENDING = new Friend(
        "0", "0", "fid1",
        USER_2._id(), OWN_USER._id(), "requested"
    );

    public static final Friend ACCEPTED = new Friend(
        "c1", "u1", "f1",
        OWN_USER._id(), USER_2._id(), "accepted"
    );

    public static final Building SETTLEMENT_1 = new Building(0, 0, 0, "h1", 0,
        BuildingEnum.SETTLEMENT, GAME_2._id(), PLAYER.userId());
    public static final Building SETTLEMENT_2 = new Building(0, 0, 0, "h2", 2,
        BuildingEnum.SETTLEMENT, GAME_2._id(), PLAYER.userId());
    public static final Building SETTLEMENT_3 = new Building(0, 0, 0, "h3", 4,
        BuildingEnum.SETTLEMENT, GAME_2._id(), PLAYER.userId());
    public static final Building SETTLEMENT_4 = new Building(0, 0, 0, "h4", 6,
        BuildingEnum.SETTLEMENT, GAME_2._id(), PLAYER.userId());
    public static final Building SETTLEMENT_5 = new Building(0, 0, 0, "h5", 8,
        BuildingEnum.SETTLEMENT, GAME_2._id(), PLAYER.userId());
    public static final Building SETTLEMENT_6 = new Building(0, 0, 0, "h6", 10,
        BuildingEnum.SETTLEMENT, GAME_2._id(), PLAYER.userId());

    public static final Building STREET = new Building(0, 0, 0, "2", 3, BuildingEnum.SETTLEMENT,
        GAME_2._id(), PLAYER.userId());
    public static final Building STREET1 = new Building(0, 0, 0, "1", 11, BuildingEnum.ROAD,
        GAME_2._id(), PLAYER.userId());
    public static final Building STREET2 = new Building(1, 0, -1, "2", 7, BuildingEnum.ROAD,
        GAME_2._id(), PLAYER.userId());
    public static final Building STREET3 = new Building(0, 0, 0, "3", 3, BuildingEnum.ROAD,
        GAME_2._id(), PLAYER.userId());
    public static final Building STREET4 = new Building(0, 0, 1, "4", 11, BuildingEnum.ROAD,
        GAME_2._id(), PLAYER.userId());

    public static final Map<Resources, Integer> RESOURCES = Map.of(
        Resources.ORE, 0,
        Resources.GRAIN, 0,
        Resources.WOOL, 0,
        Resources.BRICK, -4,
        Resources.LUMBER, 1
    );

    public static final String BANK = "42";

    public static final RobDto ROB = new RobDto(1, 2, 3, OWN_USER._id());
}
