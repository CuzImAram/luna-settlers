package de.uniks.stp25.settletp.model.token;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import de.uniks.stp25.settletp.model.User;
import javafx.beans.property.ObjectProperty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TokenProviderTest {

    private TokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        tokenProvider = new TokenProvider();
    }

    @Test
    void testAccessToken() {
        assertNull(tokenProvider.getAccessToken());
        tokenProvider.setAccessToken("access123");
        assertEquals("access123", tokenProvider.getAccessToken());
    }

    @Test
    void testRefreshToken() {
        assertNull(tokenProvider.getRefreshToken());
        tokenProvider.setRefreshToken("refresh123");
        assertEquals("refresh123", tokenProvider.getRefreshToken());
    }

    @Test
    void testCurrentUserProperty() {
        assertNull(tokenProvider.getCurrentUser());

        User user = new User("id1", "Hans", "online", "now", "now", null);
        tokenProvider.setCurrentUser(user);

        assertNotNull(tokenProvider.getCurrentUser());
        assertEquals("Hans", tokenProvider.getCurrentUser().name());

        ObjectProperty<User> prop = tokenProvider.currentUserProperty();
        assertSame(user, prop.get());
    }

    @Test
    void testClear() {
        tokenProvider.setAccessToken("a");
        tokenProvider.setRefreshToken("r");
        tokenProvider.setCurrentUser(new User("id", "Moritz", "offline", "then", "then", null));

        tokenProvider.clear();

        assertNull(tokenProvider.getAccessToken());
        assertNull(tokenProvider.getRefreshToken());
        assertNull(tokenProvider.getCurrentUser());
    }
}