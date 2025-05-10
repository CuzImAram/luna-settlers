package de.uniks.stp25.settletp.model.token;

import de.uniks.stp25.settletp.model.User;

public class DefaultTokenProvider implements TokenProvider {

    private String token;
    private User currentUser;

    public void setAccessToken(String token) {
        this.token = token;
    }

    @Override
    public User getCurrentUser() {
        return currentUser;
    }

    @Override
    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    @Override
    public String getAccessToken() {
        return token;
    }
}
