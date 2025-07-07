package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.dto.*;
import de.uniks.stp25.settletp.network.repositories.*;
import io.reactivex.rxjava3.core.*;
import io.reactivex.rxjava3.core.Observable;
import java.util.*;
import javax.inject.*;

public class FriendsService {

    @Inject
    public FriendsRepository friendsRepository;

    @Inject
    public FriendsService() {
    }

    public Observable<Friend> sendFriendRequest(String userId, String friendId) {
        return this.friendsRepository.requestFriend(userId, friendId);
    }

    public Observable<List<Friend>> getFriends(String userId, String status) {
        return this.friendsRepository.getFriends(userId, status);
    }

    public Observable<Friend> answerRequest(String userId, String friendId, String status) {
        UpdateFriendDto updateFriendDto = new UpdateFriendDto(status);
        return this.friendsRepository.updateFriendStatus(userId, friendId, updateFriendDto);
    }

    public Observable<Friend> deleteFriend(String userId, String friendId) {
        return this.friendsRepository.deleteFriend(userId, friendId);
    }
}
