package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.dto.CreateGameDto;
import de.uniks.stp25.settletp.model.dto.UpdateGameDto;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface GamesRepository {

    @GET("games")
    Observable<List<Game>> getGames();

    @POST("games")
    Observable<Game> createGame(@Body CreateGameDto createGameDto);

    @GET("games/{id}")
    Observable<Game> getGameById(@Path("id") String gameId);

    @PATCH("games/{id}")
    Observable<Game> updateGame(@Path("id") String gameId, @Body UpdateGameDto updateGameDto);

    @DELETE("games/{id}")
    Observable<Game> deleteGame(@Path("id") String gameId);
}
