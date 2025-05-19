package de.uniks.stp25.settletp.services.REST;


import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import de.uniks.stp25.settletp.model.network.WebSocketSubscriptions;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.websocket.ChatWebSocketClient;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.core.Observable;
import retrofit2.Response;

import javax.inject.Inject;


public class AuthService {

    public static final AppLogger log = AppLogger.of(AuthService.class);

    @Inject
    AuthRepository authRepository;

    @Inject
    ChatWebSocketClient chatWebSocketClient;

    @Inject
    TokenProvider tokenProvider;

    @Inject
    public AuthService() {
    }

    public Observable<LoginResult> login(String username, String password) {
        LoginDto loginDto = new LoginDto(username, password);
        return authRepository.login(loginDto).map(
            loginResult -> {
                tokenProvider.setAccessToken(loginResult.accessToken());
                tokenProvider.setCurrentUser(loginResult.toUser());

                try {
                    chatWebSocketClient.connect();
                    chatWebSocketClient.sendMessage(WebSocketSubscriptions.SUBSCRIBE_GROUPS);

                } catch (Exception e) {
                    log.error(
                        "WS",
                        "Error while sending group subscription message: {}",
                        e.getMessage());
                }
                return loginResult;
            }
        );
    }

    /**
     * This method is used to refresh the access token using the refresh token. It sends a POST
     * request to the /auth/refresh endpoint with the refresh token.
     *
     * @param token The refresh token to be used for refreshing the access token.
     * @return LoginResult The new access token and other related information.
     */
    public Observable<LoginResult> refresh(String token) {
        RefreshDto refreshDto = new RefreshDto(token);
        return authRepository.refresh(refreshDto);
    }

    public Observable<Response<Void>> logout() {
        return authRepository.logout();
    }
}
