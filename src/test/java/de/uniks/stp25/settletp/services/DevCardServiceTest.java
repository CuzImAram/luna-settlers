package de.uniks.stp25.settletp.services;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.model.DevelopmentCard;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.List;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Focused unit tests for the algorithmic parts of {@link DevCardService}. External
 * dependencies are mocked so that no network / JavaFX interaction is required.
 */
public class DevCardServiceTest {

    private DevCardService service;
    private ActiveGameCache cache;
    private ObjectProperty<Player> currentPlayer;

    @BeforeEach
    void setUp() throws Exception {
        service = new DevCardService();

        // Prepare mocked ActiveGameCache with dynamic state
        cache = Mockito.mock(ActiveGameCache.class);
        currentPlayer = new SimpleObjectProperty<>(null);
        Mockito.when(cache.getCurrentPlayerProperty()).thenReturn(currentPlayer);
        Mockito.when(cache.getPlayers()).thenReturn(FXCollections.observableArrayList());
        Mockito.when(cache.getGameId()).thenReturn("game-1");

        // Inject mock through reflection (fields are package / public)
        Field f = DevCardService.class.getDeclaredField("activeGameCache");
        f.setAccessible(true);
        f.set(service, cache);
    }

    /* ---------------------------------------------------------------------
     * requestNewCardCheck / getMissingResources
     * ------------------------------------------------------------------- */
    @Test
    @DisplayName("requestNewCardCheck returns correct result depending on resources")
    void testRequestNewCardCheckAndMissingResources() {
        // No current player – should fail and report all missing resources
        assertFalse(service.requestNewCardCheck());
        assertThat(service.getMissingResources().keySet(),
            containsInAnyOrder(Resources.GRAIN, Resources.WOOL, Resources.ORE));

        // Player with insufficient resources
        EnumMap<Resources, Integer> few = new EnumMap<>(Resources.class);
        few.put(Resources.GRAIN, 1);
        currentPlayer.set(new Player("g", "u", "blue", true, 0, few,
            null, 0, 0, false, false, null, List.of(), 0));
        assertFalse(service.requestNewCardCheck());
        var miss = service.getMissingResources();
        assertEquals(2, miss.size());

        // Player with exactly the required resources
        EnumMap<Resources, Integer> enough = new EnumMap<>(Resources.class);
        enough.put(Resources.GRAIN, 1);
        enough.put(Resources.WOOL, 1);
        enough.put(Resources.ORE, 1);
        currentPlayer.set(new Player("g", "u", "blue", true, 0, enough,
            null, 0, 0, false, false, null, List.of(), 0));
        assertTrue(service.requestNewCardCheck());
        assertTrue(service.getMissingResources().isEmpty());
    }

    /* ---------------------------------------------------------------------
     * calculateTotalDevCards & calculateRemainingDevCards
     * ------------------------------------------------------------------- */
    @Test
    void testTotalDevCardsFormula() {
        // Up to 4 players – no multiplier
        assertEquals(14 + 5 + 2 + 2 + 2, service.calculateTotalDevCards(4));

        // 5 players -> ceil((5-4)/2)=1
        int expected = (14 + 6) + 5 + (2 + 1) + (2 + 1) + (2 + 1);
        assertEquals(expected, service.calculateTotalDevCards(5));

        // 7 players -> multiplier = ceil((7-4)/2)=2
        expected = (14 + 12) + 5 + (2 + 2) + (2 + 2) + (2 + 2);
        assertEquals(expected, service.calculateTotalDevCards(7));
    }

    @Test
    void testRemainingDevCards() {
        // Prepare three players with different card counts
        var cardA = List.of(new DevelopmentCard(DevelopmentCardType.KNIGHT.getType(), false, false));
        var cardB = List.of(new DevelopmentCard(DevelopmentCardType.MONOPOLY.getType(), false, false),
            new DevelopmentCard(DevelopmentCardType.MONOPOLY.getType(), false, false));

        var p1 = new Player("g", "u1", "c", false, 0, null, null,
            0, 0, false, false, null, cardA, 0);
        var p2 = new Player("g", "u2", "c", false, 0, null, null,
            0, 0, false, false, null, cardB, 0);
        var p3 = new Player("g", "u3", "c", false, 0, null, null,
            0, 0, false, false, null, List.of(), 0);

        var list = FXCollections.observableArrayList(p1, p2, p3);
        Mockito.when(cache.getPlayers()).thenReturn(list);

        int total = service.calculateTotalDevCards(3);
        int expectedRemaining = total - (1 + 2 + 0);
        assertEquals(expectedRemaining, service.calculateRemainingDevCards());
    }
}

