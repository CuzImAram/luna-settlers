package de.uniks.stp25.settletp.model.token;

import de.uniks.stp25.settletp.model.User;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TokenProvider {

    private String token;
    private User currentUser;
    private boolean muted = false;


    @Inject
    public TokenProvider() {
    }

    public void setAccessToken(String token) {
        this.token = token;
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
        return token;
    }
}
