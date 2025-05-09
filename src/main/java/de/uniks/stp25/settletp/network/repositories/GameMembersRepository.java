package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.CreateMemberDto;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface GameMembersRepository {

    @GET("/games/{gameId}/members")
    Observable<List<Member>> getGameMembers(@Path("gameId") String gameId);

    @POST("/games/{gameId}/members")
    Observable<Member> createGameMember(@Path("gameId") String gameId,
        @Body CreateMemberDto createMemberDto);

    @GET("/games/{gameId}/members/{userId}")
    Observable<Member> getGameMemberById(@Path("gameId") String gameId,
        @Path("userId") String userId);

    @PATCH("/games/{gameId}/members/{userId}")
    Observable<Member> updateGameMember(@Path("gameId") String gameId,
        @Path("userId") String userId,
        @Body UpdateMemberDto updateMemberDto);

    @DELETE("/games/{gameId}/members/{userId}")
    Observable<Member> deleteGameMember(@Path("gameId") String gameId,
        @Path("userId") String userId);
}
