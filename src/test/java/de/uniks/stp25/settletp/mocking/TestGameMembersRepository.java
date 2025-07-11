package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_1;
import static de.uniks.stp25.settletp.controller.TestConstants.GAME_1_MEMBER_1;
import static de.uniks.stp25.settletp.controller.TestConstants.GAME_1_MEMBER_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.controller.TestConstants;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.CreateMemberDto;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestGameMembersRepository implements GameMembersRepository {

    @Override
    public Observable<List<Member>> getGameMembers(String gameId) {
        return Observable.just(List.of(GAME_1_MEMBER_1, GAME_1_MEMBER_2));
    }

    @Override
    public Observable<Member> createGameMember(String gameId, CreateMemberDto createMemberDto) {
        return null;
    }

    @Override
    public Observable<Member> getGameMemberById(String gameId, String userId) {
        return Observable.empty();
    }

    @Override
    public Observable<Member> updateGameMember(String gameId, String userId,
        UpdateMemberDto updateMemberDto) {
        if (gameId.equals(GAME_1._id()) && userId.equals(USER_2._id())) {
            return success(new Member(
                TestConstants.GAME_1_MEMBER_2.createdAt(),
                TestConstants.GAME_1_MEMBER_2.updatedAt(),
                GAME_1._id(),
                USER_2._id(),
                updateMemberDto.ready(),
                updateMemberDto.color() != null ? updateMemberDto.color() : GAME_1_MEMBER_1.color(),
                false
            ));
        }
        return Observable.just(GAME_1_MEMBER_1);
    }

    @Override
    public Observable<Member> deleteGameMember(String gameId, String userId) {
        if (gameId.equals(GAME_1._id()) && userId.equals(USER_2._id())) {
            return success(GAME_1_MEMBER_2);
        }
        if (gameId.equals(GAME_1._id()) && userId.equals(OWN_USER._id())) {
            return success(GAME_1_MEMBER_1);
        }
        return null;
    }
}
