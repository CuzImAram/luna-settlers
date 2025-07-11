package de.uniks.stp25.settletp.services.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.CreateMemberDto;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameMembersServiceTest {

    GameMembersRepository repo;
    GameMembersService service;

    @BeforeEach
    void setUp() {
        repo = mock(GameMembersRepository.class);
        service = new GameMembersService();
        service.gameMembersRepository = repo;
    }

    @Test
    void getGameMembers_returnsList() {
        String gameId = "gid";
        List<Member> members = List.of(mock(Member.class));
        when(repo.getGameMembers(gameId)).thenReturn(Observable.just(members));

        List<Member> result = service.getGameMembers(gameId).blockingFirst();
        assertEquals(members, result);
        verify(repo).getGameMembers(gameId);
    }

    @Test
    void createGameMember_returnsMember() {
        String gameId = "gid";
        boolean ready = true;
        String password = "secret";
        Member member = mock(Member.class);
        when(repo.createGameMember(eq(gameId), any(CreateMemberDto.class)))
            .thenReturn(Observable.just(member));

        Member result = service.createGameMember(gameId, ready, password, null, false)
            .blockingFirst();
        assertEquals(member, result);

        verify(repo).createGameMember(eq(gameId), argThat(dto ->
            ready == dto.ready() && password.equals(dto.password())
        ));
    }

    @Test
    void getGameMemberById_returnsMember() {
        String gameId = "gid";
        String userId = "uid";
        Member member = mock(Member.class);
        when(repo.getGameMemberById(gameId, userId)).thenReturn(Observable.just(member));

        Member result = service.getGameMemberById(gameId, userId).blockingFirst();
        assertEquals(member, result);
        verify(repo).getGameMemberById(gameId, userId);
    }

    @Test
    void updateGameMember_returnsMember() {
        String gameId = "gid";
        String userId = "uid";
        UpdateMemberDto updateDto = mock(UpdateMemberDto.class);
        Member member = mock(Member.class);
        when(repo.updateGameMember(gameId, userId, updateDto)).thenReturn(Observable.just(member));

        Member result = service.updateGameMember(gameId, userId, updateDto).blockingFirst();
        assertEquals(member, result);
        verify(repo).updateGameMember(gameId, userId, updateDto);
    }

    @Test
    void deleteGameMember_returnsMember() {
        String gameId = "gid";
        String userId = "uid";
        Member member = mock(Member.class);
        when(repo.deleteGameMember(gameId, userId)).thenReturn(Observable.just(member));

        Member result = service.deleteGameMember(gameId, userId).blockingFirst();
        assertEquals(member, result);
        verify(repo).deleteGameMember(gameId, userId);
    }

    @Test
    void getGameMembers_errorPropagates() {
        when(repo.getGameMembers(anyString()))
            .thenReturn(Observable.error(new RuntimeException("Fail")));
        service.getGameMembers("gid").test().assertError(RuntimeException.class);
    }

    @Test
    void createGameMember_errorPropagates() {
        when(repo.createGameMember(anyString(), any(CreateMemberDto.class)))
            .thenReturn(Observable.error(new RuntimeException("Fail")));
        service.createGameMember("gid", true, "x", null, false).test()
            .assertError(RuntimeException.class);
    }

    @Test
    void getGameMemberById_errorPropagates() {
        when(repo.getGameMemberById(anyString(), anyString()))
            .thenReturn(Observable.error(new RuntimeException("Fail")));
        service.getGameMemberById("gid", "uid").test().assertError(RuntimeException.class);
    }

    @Test
    void updateGameMember_errorPropagates() {
        when(repo.updateGameMember(anyString(), anyString(), any(UpdateMemberDto.class)))
            .thenReturn(Observable.error(new RuntimeException("Fail")));
        service.updateGameMember("gid", "uid", mock(UpdateMemberDto.class)).test()
            .assertError(RuntimeException.class);
    }

    @Test
    void deleteGameMember_errorPropagates() {
        when(repo.deleteGameMember(anyString(), anyString()))
            .thenReturn(Observable.error(new RuntimeException("Fail")));
        service.deleteGameMember("gid", "uid").test().assertError(RuntimeException.class);
    }
}
