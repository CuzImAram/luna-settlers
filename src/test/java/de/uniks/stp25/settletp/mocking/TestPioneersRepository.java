package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_1;
import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER;
import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER_2;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.dto.CreateMoveDto;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.network.repositories.PioneersRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestPioneersRepository implements PioneersRepository {

    @Override
    public Observable<Map> getMap(String gameId) {
        return success(new Map(GAME_1._id(), List.of(new Tile(0, 0, 0, TileType.DESERT, 8))));
    }

    @Override
    public Observable<List<Player>> getPlayers(String gameId) {
        return success(List.of(PLAYER, PLAYER_2));
    }

    @Override
    public Observable<Player> getPlayer(String gameId, String userId) {
        return null;
    }

    @Override
    public Observable<State> getState(String gameId) {
        return success(new State("0", "1", null));
    }

    @Override
    public Observable<List<Building>> getBuildings(String gameId) {
        return null;
    }

    @Override
    public Observable<Building> getBuilding(String gameId, String buildingId) {
        return null;
    }

    @Override
    public Observable<Move> move(String gameId, CreateMoveDto move) {
        return null;
    }
}
