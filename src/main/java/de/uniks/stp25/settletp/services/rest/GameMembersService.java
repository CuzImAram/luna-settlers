package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.CreateMemberDto;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javax.inject.Inject;

/**
 * Service class for managing game members. This class provides methods to interact with the
 * GameMembersRepository.
 */
public class GameMembersService {

    @Inject
    GameMembersRepository gameMembersRepository;

    @Inject
    public GameMembersService() {

    }

    public Observable<List<Member>> getGameMembers(String gameId) {
        return this.gameMembersRepository.getGameMembers(gameId);
    }

    public Observable<Member> createGameMember(String gameId, Boolean ready, String password,
        String color, Boolean spectator) {
        CreateMemberDto createMemberDto = new CreateMemberDto(ready, color, password, spectator);
        return this.gameMembersRepository.createGameMember(gameId, createMemberDto);
    }

    public Observable<Member> getGameMemberById(String gameId, String userId) {
        return this.gameMembersRepository.getGameMemberById(gameId, userId);
    }

    public Observable<Member> updateGameMember(String gameId, String userId,
        UpdateMemberDto updateMemberDto) {
        return this.gameMembersRepository.updateGameMember(gameId, userId, updateMemberDto);
    }

    public Observable<Member> deleteGameMember(String gameId, String userId) {
        return this.gameMembersRepository.deleteGameMember(gameId, userId);
    }

}
