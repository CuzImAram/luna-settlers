package de.uniks.stp25.settletp.model.token;

public class DefaultTokenProvider implements TokenProvider {
    private String token;

    public void setAccessToken(String token) {
        this.token = token;
    }

    @Override
    public String getAccessToken() {
        return token;
    }
}
