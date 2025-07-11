package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Vote;
import de.uniks.stp25.settletp.model.dto.CreateVoteDto;
import de.uniks.stp25.settletp.model.dto.UpdateVoteDto;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface MapVotesRepository {

    @GET("users/{userId}/votes")
    Observable<List<Vote>> getUserVotes(@Path("userId") String userId);

    @POST("maps/{mapId}/votes")
    Observable<Vote> createMapVote(@Path("mapId") String mapId,
        @Body CreateVoteDto createVoteDto);

    @GET("maps/{mapId}/votes")
    Observable<List<Vote>> getMapVotes(@Path("mapId") String mapId);

    @GET("maps/{mapId}/votes/{userId}")
    Observable<Vote> getMapVoteByUser(@Path("mapId") String mapId,
        @Path("userId") String userId);

    @PATCH("maps/{mapId}/votes/{userId}")
    Observable<Vote> updateMapVote(@Path("mapId") String mapId,
        @Path("userId") String userId,
        @Body UpdateVoteDto updateVoteDto);

    @DELETE("maps/{mapId}/votes/{userId}")
    Observable<Vote> deleteMapVote(@Path("mapId") String mapId,
        @Path("userId") String userId);
}
