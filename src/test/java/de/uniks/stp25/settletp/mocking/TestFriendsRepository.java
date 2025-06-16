package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.ACCEPTED;
import static de.uniks.stp25.settletp.controller.TestConstants.PENDING;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.dto.UpdateFriendDto;
import de.uniks.stp25.settletp.network.repositories.FriendsRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestFriendsRepository implements FriendsRepository {

    @Override
    public Observable<List<Friend>> getFriends(String from, String status) {
        if(status.equals("requested"))
            return success(List.of(PENDING));
        if(status.equals("accepted"))
            return success(List.of(ACCEPTED));
        return success(List.of());
    }

    @Override
    public Observable<Friend> requestFriend(String from, String to) {
        return null;
    }

    @Override
    public Observable<Friend> updateFriendStatus(String from, String to,
        UpdateFriendDto updateFriendDto) {
        return null;
    }

    @Override
    public Observable<Friend> deleteFriend(String from, String to) {
        return null;
    }
}
