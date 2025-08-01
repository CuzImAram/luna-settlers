package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.DevelopmentCard;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.EventDispatcher;
import io.reactivex.rxjava3.core.Observable;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static de.uniks.stp25.settletp.model.enums.DevelopmentCardType.NEW;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(ApplicationExtension.class)
class DevCardServiceTest {

    private DevCardService service;
    private ActiveGameCache cache;
    private PioneersService pioneersService;
    private ActiveGameService gameService;

    private Player mockPlayer;

    @BeforeEach
    void setup() {
        service = new DevCardService();

        cache = mock(ActiveGameCache.class);
        pioneersService = mock(PioneersService.class);
        EventDispatcher eventDispatcher = mock(EventDispatcher.class);
        BoardService boardService = mock(BoardService.class);
        gameService = mock(ActiveGameService.class);

        service.activeGameCache = cache;
        service.subscriber = mock(Subscriber.class);
        service.pioneersService = pioneersService;
        service.eventDispatcher = eventDispatcher;
        service.boardService = boardService;
        service.activeGameService = gameService;

        mockPlayer = mock(Player.class);
        when(cache.getCurrentPlayerProperty()).thenReturn(new SimpleObjectProperty<>(mockPlayer));
    }

    @Test
    void testRequestNewCardCheckSuccess() {
        Map<Resources, Integer> resources = Map.of(
            Resources.WOOL, 1,
            Resources.ORE, 1,
            Resources.GRAIN, 1
        );
        when(mockPlayer.resources()).thenReturn(resources);
        assertTrue(service.requestNewCardCheck());
    }

    @Test
    void testRequestNewCardCheckFailure() {
        when(mockPlayer.resources()).thenReturn(Map.of(Resources.WOOL, 0));
        assertFalse(service.requestNewCardCheck());

        when(cache.getCurrentPlayerProperty()).thenReturn(new SimpleObjectProperty<>(mockPlayer));
        assertFalse(service.requestNewCardCheck());
    }

    @Test
    void testGetMissingResources() {
        Map<Resources, Integer> resources = Map.of(Resources.WOOL, 1);
        when(mockPlayer.resources()).thenReturn(resources);
        Map<Resources, Integer> missing = service.getMissingResources();
        assertEquals(2, missing.size());
        assertTrue(missing.containsKey(Resources.ORE));
        assertTrue(missing.containsKey(Resources.GRAIN));
    }

    @Test
    void testGetMissingResourcesAllMissing() {
        when(mockPlayer.resources()).thenReturn(null);
        Map<Resources, Integer> missing = service.getMissingResources();
        assertEquals(3, missing.size());
    }

    @Test
    void testRequestNewCard() {
        when(mockPlayer.resources()).thenReturn(Map.of(
            Resources.GRAIN, 1,
            Resources.ORE, 1,
            Resources.WOOL, 1
        ));
        when(mockPlayer.developmentCards()).thenReturn(new ArrayList<>());

        when(cache.getGameId()).thenReturn("gameId");

        when(pioneersService.developCard(eq("gameId"), eq(NEW.getType())))
            .thenReturn(Observable.just(mock(Move.class)));

        service.requestNewCard();
    }

    @Test
    void testSendMonopoly() {
        when(cache.getGameId()).thenReturn("gameId");

        when(pioneersService.developCard(any(), any())).thenReturn(
            Observable.just(mock(Move.class)));
        when(pioneersService.developCardResources(any(), any(), any())).thenReturn(
            Observable.just(mock(Move.class)));

        service.sendMonopoly(Map.of(Resources.WOOL, 3));

    }

    @Test
    void testSendYearOfPlenty() {
        when(cache.getGameId()).thenReturn("gameId");
        when(pioneersService.developCard(any(), any())).thenReturn(
            Observable.just(mock(Move.class)));
        when(pioneersService.developCardResources(any(), any(), any())).thenReturn(
            Observable.just(mock(Move.class)));

        service.sendYearOfPlenty(Map.of(Resources.WOOL, 1, Resources.ORE, 1));

    }

    @Test
    void testSendKnight() {
        when(cache.getGameId()).thenReturn("gameId");
        when(pioneersService.developCard(any(), any())).thenReturn(
            Observable.just(mock(Move.class)));
        service.sendKnight();

    }

    @Test
    void testSendRoadBuilding() {
        when(cache.getGameId()).thenReturn("gameId");
        when(pioneersService.developCard(any(), any())).thenReturn(
            Observable.just(mock(Move.class)));
        service.sendRoadBuilding();

    }

    @Test
    void testCalculateTotalDevCards() {
        assertEquals(25, service.calculateTotalDevCards(4)); // no multiplier
        assertEquals(34, service.calculateTotalDevCards(6)); // multiplier = 1
        assertEquals(43, service.calculateTotalDevCards(8)); // multiplier = 2
    }

    @Test
    void testCalculateRemainingDevCards() {
        Player p1 = mock(Player.class);
        Player p2 = mock(Player.class);
        ObservableList<Player> players = FXCollections.observableArrayList(p1, p2);

        when(p1.developmentCards()).thenReturn(
            List.of(new DevelopmentCard(DevelopmentCardType.KNIGHT.getType(), false, false),
                new DevelopmentCard(DevelopmentCardType.KNIGHT.getType(), true, false)));
        when(p2.developmentCards()).thenReturn(
            List.of(new DevelopmentCard(DevelopmentCardType.KNIGHT.getType(), false, false)));

        when(cache.getPlayers()).thenReturn(players);

        int remaining = service.calculateRemainingDevCards();
        assertTrue(remaining < service.calculateTotalDevCards(players.size()));
        assertEquals(service.calculateTotalDevCards(2) - 3, remaining);
    }

    // Optional: test retry logic if needed
    @Test
    void testInitAddsDispatcher() {
        service.init();
        verify(gameService).addDispatcher(service);
    }

    // Advanced: simulate JavaFX thread for retry logic
    @Test
    void testCheckForNewCardRetry() {
        Platform.runLater(() -> {
            List<DevelopmentCard> cards = new ArrayList<>(
                List.of(new DevelopmentCard(DevelopmentCardType.KNIGHT.getType(), false, false)));
            when(mockPlayer.developmentCards()).thenReturn(cards);
            DevelopmentCard newCard = mock(DevelopmentCard.class);
            when(newCard.type()).thenReturn(DevelopmentCardType.KNIGHT.getType());
            cards.add(newCard);

            service.checkForNewDevelopmentCardRetry(1, 0);
        });
    }
}
