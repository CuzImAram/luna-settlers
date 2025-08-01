package de.uniks.stp25.settletp.services.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.dto.CreateMoveDto;
import de.uniks.stp25.settletp.model.dto.RobDto;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.network.repositories.PioneersRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Verifies that {@link PioneersService} forwards all calls to {@link PioneersRepository}
 * with the correctly constructed DTOs.
 */
class PioneersServiceTest {

    private PioneersRepository repo;
    private PioneersService service;

    @BeforeEach
    void setUp() {
        repo = mock(PioneersRepository.class);
        service = new PioneersService();
        service.pioneersRepository = repo;
    }

    @Test
    void delegateAllCallsToRepository() {
        de.uniks.stp25.settletp.model.Map map = mock(de.uniks.stp25.settletp.model.Map.class);
        Player player = mock(Player.class);
        Building building = mock(Building.class);
        Move move = mock(Move.class);
        State state = mock(State.class);
        java.util.Map<Resources, Integer> res = java.util.Map.of(Resources.BRICK, 1);

        // simple getter endpoints
        when(repo.getMap("g")).thenReturn(Observable.just(map));
        assertEquals(map, service.getMap("g").blockingFirst());

        when(repo.getPlayer("g", "u")).thenReturn(Observable.just(player));
        assertEquals(player, service.getPlayer("g", "u").blockingFirst());

        List<Player> players = List.of(player);
        when(repo.getPlayers("g")).thenReturn(Observable.just(players));
        assertEquals(players, service.getPlayers("g").blockingFirst());

        when(repo.updatePlayer(eq("g"), eq("u"), any())).thenReturn(Observable.just(player));
        assertEquals(player, service.updatePlayer("g", "u", true).blockingFirst());

        when(repo.getState("g")).thenReturn(Observable.just(state));
        assertEquals(state, service.getState("g").blockingFirst());

        when(repo.getBuilding("g", "b")).thenReturn(Observable.just(building));
        assertEquals(building, service.getBuilding("g", "b").blockingFirst());

        when(repo.getBuildings("g")).thenReturn(Observable.just(List.of(building)));
        assertEquals(List.of(building), service.getBuildings("g").blockingFirst());

        // move related endpoints
        when(repo.move(eq("g"), any(CreateMoveDto.class))).thenReturn(Observable.just(move));

        CreateBuildingDto buildDto = new CreateBuildingDto(1, 2, 3, 4, de.uniks.stp25.settletp.model.enums.BuildingEnum.SETTLEMENT);
        RobDto robDto = new RobDto(0, 1, -1, "target");

        assertEquals(move, service.move("g", "roll", buildDto, robDto, res, "partner", "dev").blockingFirst());
        verify(repo).move(eq("g"), argThat(dto -> dto.action().equals("roll") && dto.building().equals(buildDto)));

        assertEquals(move, service.build("g", "build", buildDto).blockingFirst());
        verify(repo).move(eq("g"), argThat(dto -> dto.action().equals("build") && dto.building().equals(buildDto)));

        assertEquals(move, service.rob("g", robDto).blockingFirst());
        verify(repo).move(eq("g"), argThat(dto -> "rob".equals(dto.action()) && dto.rob().equals(robDto)));

        assertEquals(move, service.trade("g", "trade", res, "partner").blockingFirst());
        verify(repo).move(eq("g"), argThat(dto -> dto.action().equals("trade") && dto.resources().equals(res)));

        assertEquals(move, service.drop("g", "drop", res).blockingFirst());
        verify(repo).move(eq("g"), argThat(dto -> dto.action().equals("drop") && dto.resources().equals(res)));

        assertEquals(move, service.developCard("g", "knight").blockingFirst());
        verify(repo).move(eq("g"), argThat(dto -> dto.developmentCard().equals("knight")));

        assertEquals(move, service.developCardResources("g", "monopoly", res).blockingFirst());
        verify(repo).move(eq("g"), argThat(dto -> dto.action().equals("monopoly") && dto.resources().equals(res)));

        // remaining list queries
        when(repo.getMoves("g")).thenReturn(Observable.just(List.of(move)));
        assertEquals(List.of(move), service.getMoves("g").blockingFirst());

        when(repo.getMove("g", "m")).thenReturn(Observable.just(move));
        assertEquals(move, service.getMove("g", "m").blockingFirst());

        // verify that no additional unexpected interaction happened
        verify(repo, atLeastOnce()).move(eq("g"), any(CreateMoveDto.class));
        verify(repo).getMap("g");
        verify(repo).getPlayer("g", "u");
        verify(repo).getPlayers("g");
        verify(repo).updatePlayer("g", "u", any());
        verify(repo).getState("g");
        verify(repo).getBuilding("g", "b");
        verify(repo).getBuildings("g");
        verify(repo).getMoves("g");
        verify(repo).getMove("g", "m");
    }
}
