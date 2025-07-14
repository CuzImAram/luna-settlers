package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER;
import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER_2;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.dto.CreateMoveDto;
import de.uniks.stp25.settletp.model.dto.UpdatePlayerDto;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.network.repositories.PioneersRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestPioneersRepository implements PioneersRepository {

    @Override
    public Observable<Map> getMap(String gameId) {
        return success(new Map(gameId, List.of(new Tile(0, 0, 0, TileType.DESERT, 8)),
            List.of(new Harbor(0, 0, 0, Resources.BRICK, 1))));
    }

    @Override
    public Observable<List<Player>> getPlayers(String gameId) {
        return success(List.of(PLAYER, PLAYER_2));
    }

    @Override
    public Observable<Player> getPlayer(String gameId, String userId) {
        return success(PLAYER);
    }

    @Override
    public Observable<Player> updatePlayer(String gameId, String userId,
        UpdatePlayerDto updatePlayerDto) {
        return success(PLAYER);
    }

    @Override
    public Observable<State> getState(String gameId) {
        return success(new State("0", gameId,
            List.of(new ExpectedMove("founding-roll", List.of(PLAYER.userId()))),
            new Point3D(0, 0, 0), PLAYER.userId(), PLAYER.userId()));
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
        return success(
            new Move("1", "0", gameId, PLAYER.userId(), move.action(), 8, null, null, null, null, null));
    }

    @Override
    public Observable<List<Move>> getMoves(String gameId) {
        return null;
    }

    @Override
    public Observable<Move> getMove(String gameId, String moveId) {
        return null;
    }
}
