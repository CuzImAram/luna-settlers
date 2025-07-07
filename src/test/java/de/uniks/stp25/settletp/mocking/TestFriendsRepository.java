package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.*;
import static de.uniks.stp25.settletp.mocking.MockingUtil.*;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.dto.*;
import de.uniks.stp25.settletp.network.repositories.*;
import io.reactivex.rxjava3.core.*;
import io.reactivex.rxjava3.core.Observable;
import java.util.*;

public class TestFriendsRepository implements FriendsRepository {

    @Override
    public Observable<List<Friend>> getFriends(String from, String status) {
        if (status.equals("requested")) {
            return success(List.of(PENDING));
        }
        if (status.equals("accepted")) {
            return success(List.of(ACCEPTED));
        }
        return success(List.of());
    }

    @Override
    public Observable<Friend> requestFriend(String from, String to) {
        return success(PENDING);
    }

    @Override
    public Observable<Friend> updateFriendStatus(String from, String to,
        UpdateFriendDto updateFriendDto) {
        return success(ACCEPTED);
    }

    @Override
    public Observable<Friend> deleteFriend(String from, String to) {
        return success(PENDING);
    }
}
