package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.dto.*;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.*;

public interface PioneersRepository {

    @GET("games/{gameId}/map")
    Observable<Map> getMap(@Path("gameId") String gameId);

    @GET("games/{gameId}/players")
    Observable<List<Player>> getPlayers(@Path("gameId") String gameId);

    @GET("games/{gameId}/players/{userId}")
    Observable<Player> getPlayer(@Path("gameId") String gameId, @Path("userId") String userId);

    @PATCH("games/{gameId}/players/{userId}")
    Observable<Player> updatePlayer(@Path("gameId") String gameId, @Path("userId") String userId, @Body UpdatePlayerDto updatePlayerDto);

    @GET("games/{gameId}/state")
    Observable<State> getState(@Path("gameId") String gameId);

    @GET("games/{gameId}/buildings")
    Observable<List<Building>> getBuildings(@Path("gameId") String gameId);

    @GET("games/{gameId}/buildings/{buildingId}")
    Observable<Building> getBuilding(@Path("gameId") String gameId,
        @Path("buildingId") String buildingId);

    @POST("games/{gameId}/moves")
    Observable<Move> move(@Path("gameId") String gameId, @Body CreateMoveDto move);

    @GET("games/{gameId}/moves")
    Observable<List<Move>> getMoves(@Path("gameId") String gameId);

    @GET("games/{gameId}/moves/{moveId}")
    Observable<Move> getMove(@Path("gameId") String gameId, @Path("moveId") String moveId);
}
