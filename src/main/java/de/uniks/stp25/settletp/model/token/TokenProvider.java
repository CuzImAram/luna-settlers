package de.uniks.stp25.settletp.model.token;

import de.uniks.stp25.settletp.model.User;

public interface TokenProvider {

    String getAccessToken();

    void setAccessToken(String accessToken);

    User getCurrentUser();

    void setCurrentUser(User user);
}
