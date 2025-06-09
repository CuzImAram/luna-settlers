package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.dto.UpdateFriendDto;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface FriendsRepository {

    @GET("users/{from}/friends")
    Observable<List<Friend>> getFriends(@Path("from") String from, @Query("status") String status);

    @PUT("users/{from}/friends/{to}")
    Observable<Friend> requestFriend(@Path("from") String from, @Path("to") String to);

    @PATCH("users/{from}/friends/{to}")
    Observable<Friend> updateFriendStatus(@Path("from") String from, @Path("to") String to,
        @Body UpdateFriendDto updateFriendDto);

    @DELETE("users/{from}/friends/{to}")
    Observable<Friend> deleteFriend(@Path("from") String from, @Path("to") String to);

}
