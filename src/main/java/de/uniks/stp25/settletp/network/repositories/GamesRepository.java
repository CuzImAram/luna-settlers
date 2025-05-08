package de.uniks.stp25.settletp.network.repositories;

import retrofit2.http.*;

public interface GamesRepository {
    @GET("/games")
    Call<List<Game>> getGames();

    @POST("/games")
    Call<Game> createGame(CreateGameDto createGameDto);

    @GET("/games/{id}")
    Call<Game> getGameById(@Path("id") String gameId);

    @PATCH("/games/{id}")
    Call<Game> updateGame(@Path("id") String gameId, @Body UpdateGameDto updateGameDto);

    @DELETE("/games/{id}")
    Call<Game> deleteGame(@Path("id") String gameId);
}
