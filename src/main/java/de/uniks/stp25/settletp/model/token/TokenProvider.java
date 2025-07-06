package de.uniks.stp25.settletp.model.token;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.services.rest.SoundService;
import de.uniks.stp25.settletp.util.SoundUtil;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TokenProvider {

    private String accessToken;
    private String refreshToken;
    private final ObjectProperty<User> currentUser = new SimpleObjectProperty<>(this, "currentUser",
        null);
    private boolean muted = false;

    @Inject
    public TokenProvider() {
    }

    public void setAccessToken(String token) {
        this.accessToken = token;
    }


    public User getCurrentUser() {
        return currentUser.get();
    }

    // Added property accessor
    public ObjectProperty<User> currentUserProperty() {
        return currentUser;
    }

    public boolean isMuted() {
        return this.muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        SoundUtil.muted = muted;
        SoundService.muted = muted;
    }

    public void setCurrentUser(User user) {
        this.currentUser.set(user);
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public void clear() {
        this.accessToken = null;
        this.refreshToken = null;
        this.currentUser.set(null);
    }
}
