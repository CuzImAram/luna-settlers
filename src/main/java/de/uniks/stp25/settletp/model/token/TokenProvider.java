package de.uniks.stp25.settletp.model.token;

import de.uniks.stp25.settletp.model.User;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TokenProvider {

    private String accessToken;
    private String refreshToken;
    private User currentUser;
    private boolean muted = false;


    @Inject
    public TokenProvider() {
    }

    public void setAccessToken(String token) {
        this.accessToken = token;
    }


    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isMuted() {
        return this.muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }


    public void setCurrentUser(User user) {
        this.currentUser = user;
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
}
