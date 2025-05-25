package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.UpdateFriendDto;
import io.reactivex.rxjava3.core.Observable;
import retrofit2.http.*;

import java.util.List;

public interface FriendsRepository {

    @GET("users/{from}/friends")
    Observable<List<Friend>> getFriends(@Path("from") String from, @Query("status") String status);

    @PUT("users/{from}/friends/{to}")
    Observable<Friend> requestFriend(@Path("from") String from, @Path("to") String to);

    @PATCH("users/{from}/friends/{to}")
    Observable<Friend> updateFriendStatus(@Path("from") String from, @Path("to") String to, @Body UpdateFriendDto updateFriendDto);

    @DELETE("users/{from}/friends/{to}")
    Observable<Friend> deleteFriend(@Path("from") String from, @Path("to") String to);

}
