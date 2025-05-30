package de.uniks.stp25.settletp.services.REST;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.dto.UpdateFriendDto;
import de.uniks.stp25.settletp.network.repositories.FriendsRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FriendsServiceTest {

    FriendsRepository friendsRepository;
    FriendsService friendsService;

    @BeforeEach
    void setUp() {
        friendsRepository = mock(FriendsRepository.class);
        friendsService = new FriendsService();
        // Manuelles Inject, da @Inject nur bei Dagger funktioniert
        friendsService.friendsRepository = friendsRepository;
    }

    @Test
    void sendFriendRequest_returnsFriend() {
        String userId = "u1";
        String friendId = "f1";
        Friend mockFriend = mock(Friend.class);
        when(friendsRepository.requestFriend(userId, friendId))
            .thenReturn(Observable.just(mockFriend));

        Friend result = friendsService.sendFriendRequest(userId, friendId).blockingFirst();
        assertEquals(mockFriend, result);
        verify(friendsRepository).requestFriend(userId, friendId);
    }

    @Test
    void getFriends_returnsList() {
        String userId = "u1";
        String status = "accepted";
        List<Friend> friends = List.of(mock(Friend.class));
        when(friendsRepository.getFriends(userId, status))
            .thenReturn(Observable.just(friends));

        List<Friend> result = friendsService.getFriends(userId, status).blockingFirst();
        assertEquals(friends, result);
        verify(friendsRepository).getFriends(userId, status);
    }

    @Test
    void answerRequest_returnsFriend() {
        String userId = "u1";
        String friendId = "f1";
        String status = "accepted";
        Friend mockFriend = mock(Friend.class);

        when(friendsRepository.updateFriendStatus(eq(userId), eq(friendId),
            any(UpdateFriendDto.class)))
            .thenReturn(Observable.just(mockFriend));

        Friend result = friendsService.answerRequest(userId, friendId, status).blockingFirst();
        assertEquals(mockFriend, result);

        // Verifiziere, dass der richtige DTO übergeben wird
        verify(friendsRepository).updateFriendStatus(eq(userId), eq(friendId),
            argThat(dto -> status.equals(dto.status())));
    }

    @Test
    void deleteFriend_returnsFriend() {
        String userId = "u1";
        String friendId = "f1";
        Friend mockFriend = mock(Friend.class);
        when(friendsRepository.deleteFriend(userId, friendId))
            .thenReturn(Observable.just(mockFriend));

        Friend result = friendsService.deleteFriend(userId, friendId).blockingFirst();
        assertEquals(mockFriend, result);
        verify(friendsRepository).deleteFriend(userId, friendId);
    }

    // Fehlerfälle (für Coverage von .error())
    @Test
    void sendFriendRequest_errorPropagates() {
        when(friendsRepository.requestFriend(anyString(), anyString()))
            .thenReturn(Observable.error(new RuntimeException("Fail")));
        var obs = friendsService.sendFriendRequest("u", "f").test();
        obs.assertError(RuntimeException.class);
    }

    @Test
    void getFriends_errorPropagates() {
        when(friendsRepository.getFriends(anyString(), anyString()))
            .thenReturn(Observable.error(new RuntimeException("Fail")));
        var obs = friendsService.getFriends("u", "s").test();
        obs.assertError(RuntimeException.class);
    }

    @Test
    void answerRequest_errorPropagates() {
        when(friendsRepository.updateFriendStatus(anyString(), anyString(),
            any(UpdateFriendDto.class)))
            .thenReturn(Observable.error(new RuntimeException("Fail")));
        var obs = friendsService.answerRequest("u", "f", "rejected").test();
        obs.assertError(RuntimeException.class);
    }

    @Test
    void deleteFriend_errorPropagates() {
        when(friendsRepository.deleteFriend(anyString(), anyString()))
            .thenReturn(Observable.error(new RuntimeException("Fail")));
        var obs = friendsService.deleteFriend("u", "f").test();
        obs.assertError(RuntimeException.class);
    }
}