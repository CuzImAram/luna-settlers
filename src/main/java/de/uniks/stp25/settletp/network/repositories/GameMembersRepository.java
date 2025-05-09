package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.dto.CreateMemberDto;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import retrofit2.Call;
import retrofit2.http.*;

import de.uniks.stp25.settletp.model.Member;
import java.util.List;

public interface GameMembersRepository {
    @GET("/games/{gameId}/members")
    Call<List<Member>> getGameMembers(@Path("gameId") String gameId);
    @POST("/games/{gameId}/members")
    Call<Member> createGameMember(@Path("gameId") String gameId, @Body CreateMemberDto createMemberDto);

    @GET("/games/{gameId}/members/{userId}")
    Call<Member> getGameMemberById(@Path("gameId") String gameId, @Path("userId") String userId);

    @PATCH("/games/{gameId}/members/{userId}")
    Call<Member> updateGameMember(@Path("gameId") String gameId, @Path("userId") String userId, @Body UpdateMemberDto updateMemberDto);

    @DELETE("/games/{gameId}/members/{userId}")
    Call<Member> deleteGameMember(@Path("gameId") String gameId, @Path("userId") String userId);
}
