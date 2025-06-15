package de.uniks.stp25.settletp.mocking;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.CreateMemberDto;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestGameMembersRepository implements GameMembersRepository {

    @Override
    public Observable<List<Member>> getGameMembers(String gameId) {
        return null;
    }

    @Override
    public Observable<Member> createGameMember(String gameId, CreateMemberDto createMemberDto) {
        return null;
    }

    @Override
    public Observable<Member> getGameMemberById(String gameId, String userId) {
        return null;
    }

    @Override
    public Observable<Member> updateGameMember(String gameId, String userId,
        UpdateMemberDto updateMemberDto) {
        return null;
    }

    @Override
    public Observable<Member> deleteGameMember(String gameId, String userId) {
        return null;
    }
}
