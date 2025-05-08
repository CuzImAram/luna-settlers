package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.dto.CreateGameDto;
import de.uniks.stp25.settletp.model.dto.UpdateGameDto;
import retrofit2.Call;
import retrofit2.http.*;

import java.util.List;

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
