package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import io.reactivex.rxjava3.core.Observable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.embed.swing.JFXPanel;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TradingManagerTest {

    private TradingManager tradingManager;
    private PioneersService pioneers;
    private ActiveGameCache cache;

    @BeforeAll
    static void initFxToolkit() {
        new JFXPanel();
    }

    private static Move dummyMove() {
        return new Move(
            "m1",       // _id
            "now",          // createdAt
            "game-123",     // gameId
            "u1",           // userId
            "trade",        // action
            0,              // roll
            null,           // building
            null,           // rob dto
            Map.of(),       // resources
            null,           // partner
            null            // developmentCard
        );
    }

    @BeforeEach
    void setUp() {
        // mock REST services
        pioneers = mock(PioneersService.class);
        when(pioneers.getPlayers(anyString()))
            .thenReturn(Observable.just(List.of()));
        when(pioneers.trade(anyString(), anyString(), any(), any()))
            .thenReturn(Observable.just(dummyMove()));

        ObservableMap<Resources, Integer> ratios = FXCollections.observableHashMap();
        ObservableList<Player> players = FXCollections.observableArrayList();

        // minimal stub
        cache = mock(ActiveGameCache.class);
        when(cache.getGameId()).thenReturn("game-123");
        when(cache.getTradeRatios()).thenReturn(ratios);
        when(cache.getPlayers()).thenReturn(players);
        when(cache.getCurrentTradeOffer()).thenReturn(Map.of());

        tradingManager = new TradingManager();
        tradingManager.activeGameCache = cache;
        tradingManager.pioneersService = pioneers;
        tradingManager.subscriber = Mockito.spy(new Subscriber());
    }

    @Test
    void startTrade() {
        Map<Resources, Integer> offer = new EnumMap<>(Resources.class);
        offer.put(Resources.GRAIN, 2);
        offer.put(Resources.BRICK, -1);

        assertDoesNotThrow(() ->
            tradingManager.startTrade(offer, () -> {
            }, () -> {
            }));

        verify(pioneers).trade(eq("game-123"), eq("build"), eq(offer), isNull());
    }

    @Test
    void bankTrade() {
        Map<Resources, Integer> offer = Map.of(Resources.ORE, -4,
            Resources.WOOL, 1);

        assertDoesNotThrow(() ->
            tradingManager.bankTrade(offer, null, null));

        verify(pioneers).trade(eq("game-123"), eq("build"),
            eq(offer), eq("684072366f72202b72406465"));
    }

    @Test
    void counterTradeFromOrigin() {
        Map<Resources, Integer> counter = Map.of(Resources.LUMBER, -2,
            Resources.WOOL, 2);

        assertDoesNotThrow(() -> tradingManager.counterTradeFromOrigin(counter));

        verify(pioneers).trade(eq("game-123"), eq("offer"), eq(counter), isNull());
    }

    @Test
    void declineTradeAsPartner() {
        assertDoesNotThrow(tradingManager::declineTradeAsPartner);

        verify(pioneers).trade(eq("game-123"), eq("offer"), isNull(), isNull());
    }

    @Test
    void acceptOfferAsTradePartner() {
        Map<Resources, Integer> currentOffer =
            Map.of(Resources.GRAIN, 1,
                Resources.ORE, -1);
        when(cache.getCurrentTradeOffer()).thenReturn(currentOffer);

        assertDoesNotThrow(tradingManager::acceptOfferAsTradePartner);

        verify(pioneers).trade(eq("game-123"), eq("offer"),
            anyMap(), isNull());
    }
}