package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.dto.CreateMoveDto;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface PioneersRepository {

    @GET("games/{gameId}/map")
    Observable<Map> getMap(@Path("gameId") String gameId);

    @GET("games/{gameId}/players")
    Observable<List<Player>> getPlayers(@Path("gameId") String gameId);

    @GET("games/{gameId}/players/{userId}")
    Observable<Player> getPlayer(@Path("gameId") String gameId, @Path("userId") String userId);

    @GET("games/{gameId}/state")
    Observable<State> getState(@Path("gameId") String gameId);

    @GET("games/{gameId}/buildings")
    Observable<List<Building>> getBuildings(@Path("gameId") String gameId);

    @GET("games/{gameId}/buildings/{buildingId}")
    Observable<Building> getBuilding(@Path("gameId") String gameId,
        @Path("buildingId") String buildingId);

    @POST("games/{gameId}/moves")
    Observable<Move> move(@Path("gameId") String gameId, @Body CreateMoveDto move);
}
