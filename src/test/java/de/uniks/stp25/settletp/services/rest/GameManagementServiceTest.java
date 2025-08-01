package de.uniks.stp25.settletp.services.rest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link GameManagementService}. All public branches are executed to
 * guarantee 100 % line coverage.
 */
class GameManagementServiceTest {

    private GameService gameService;
    private GameMembersService membersService;
    private TokenProvider tokenProvider;
    private GameManagementService service;

    private static final String GAME_ID = "game-1";
    private static final String HOST_ID = "host";
    private static final String USER_ID = "user";

    private Game sampleGame(boolean started, String owner) {
        return new Game(null, null, GAME_ID, "name", owner, 0, started, null);
    }

    private Member sampleMember(String userId) {
        return new Member(null, null, GAME_ID, userId, false, null, false);
    }

    @BeforeEach
    void setUp() {
        gameService = mock(GameService.class);
        membersService = mock(GameMembersService.class);
        tokenProvider = mock(TokenProvider.class);

        service = new GameManagementService();
        service.gameService = gameService;
        service.gameMembersService = membersService;
        service.tokenProvider = tokenProvider;
    }

    @Test
    void leaveGame_nonHost_callsDeleteMember() {
        when(tokenProvider.getCurrentUser()).thenReturn(new User(USER_ID, "U", null, null, null, null));

        Game game = sampleGame(false, HOST_ID);
        Member self = sampleMember(USER_ID);

        when(membersService.deleteGameMember(GAME_ID, USER_ID)).thenReturn(Observable.just(self));

        // should complete successfully and emit the member instance
        Object result = service.leaveGame(game, List.of(self)).blockingFirst();
        assertEquals(self, result);

        verify(membersService).deleteGameMember(GAME_ID, USER_ID);
        verifyNoInteractions(gameService);
    }

    @Test
    void leaveGame_hostAlone_deletesGame() {
        User host = new User(HOST_ID, "H", null, null, null, null);
        when(tokenProvider.getCurrentUser()).thenReturn(host);

        Game game = sampleGame(false, HOST_ID);
        when(gameService.deleteGame(GAME_ID)).thenReturn(Observable.just(game));

        Object res = service.leaveGame(game, List.of(sampleMember(HOST_ID))).blockingFirst();
        assertEquals(game, res);

        verify(gameService).deleteGame(GAME_ID);
        verifyNoInteractions(membersService);
    }

    @Test
    void leaveGame_hostWithOthers_handoverAndLeave() {
        User host = new User(HOST_ID, "H", null, null, null, null);
        when(tokenProvider.getCurrentUser()).thenReturn(host);

        Game game = sampleGame(false, HOST_ID);
        Member other = sampleMember(USER_ID);

        // prepare mocks – updateGame returns updated game, deleteMember returns removed member
        when(gameService.updateGame(eq(GAME_ID), any(), eq(USER_ID), any(), eq(false), any()))
            .thenReturn(Observable.just(game));
        when(membersService.deleteGameMember(GAME_ID, HOST_ID)).thenReturn(Observable.just(other));

        Object value = service.leaveGame(game, List.of(sampleMember(HOST_ID), other)).blockingFirst();
        assertEquals(other, value);

        verify(gameService).updateGame(eq(GAME_ID), any(), eq(USER_ID), any(), eq(false), any());
        verify(membersService).deleteGameMember(GAME_ID, HOST_ID);
    }

    @Test
    void leaveAllCurrentUserGames_executesExpectedCalls() {
        // Setup games list: one started, one not participant, one where user is member, one where user is host

        User user = new User(USER_ID, "U", null, null, null, null);
        when(tokenProvider.getCurrentUser()).thenReturn(user);

        Game startedGame = sampleGame(true, "someoneElse");
        Game otherGame = sampleGame(false, "otherOwner");
        Game memberGame = sampleGame(false, "owner1");
        Game hostGame = sampleGame(false, USER_ID);

        // emit list of games
        when(gameService.getGames()).thenReturn(Observable.just(List.of(startedGame, otherGame, memberGame, hostGame)));

        // set up member lists
        when(membersService.getGameMembers(startedGame._id())).thenReturn(Observable.just(List.of()));
        when(membersService.getGameMembers(otherGame._id())).thenReturn(Observable.just(List.of(sampleMember("x"))));
        when(membersService.getGameMembers(memberGame._id())).thenReturn(Observable.just(List.of(sampleMember(USER_ID))));
        when(membersService.getGameMembers(hostGame._id())).thenReturn(Observable.just(List.of(sampleMember(USER_ID), sampleMember("x"))));

        // Configure leave behaviour for relevant games
        when(membersService.deleteGameMember(memberGame._id(), USER_ID)).thenReturn(Observable.just(mock(Member.class)));
        // for host handover path
        when(gameService.updateGame(eq(hostGame._id()), any(), any(), any(), eq(false), any())).thenReturn(Observable.just(hostGame));
        when(membersService.deleteGameMember(hostGame._id(), USER_ID)).thenReturn(Observable.just(mock(Member.class)));

        assertDoesNotThrow(() -> service.leaveAllCurrentUserGames().blockingSubscribe());

        // verify calls happened for the two affected games
        verify(membersService, atLeastOnce()).deleteGameMember(memberGame._id(), USER_ID);
        verify(gameService).updateGame(eq(hostGame._id()), any(), any(), any(), eq(false), any());
    }
}
