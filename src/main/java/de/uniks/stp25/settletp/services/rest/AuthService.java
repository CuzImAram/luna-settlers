package de.uniks.stp25.settletp.services.rest;


import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.PersistenceManager;
import io.reactivex.rxjava3.core.Observable;
import javax.inject.Inject;
import retrofit2.Response;


public class AuthService {

    public static final AppLogger log = AppLogger.of(AuthService.class);


    final AuthRepository authRepository;

    final TokenProvider tokenProvider;

    final PersistenceManager persistenceManager;

    @Inject
    public AuthService(AuthRepository authRepository, TokenProvider tokenProvider,
        PersistenceManager persistenceManager) {
        this.authRepository = authRepository;
        this.tokenProvider = tokenProvider;
        this.persistenceManager = persistenceManager;
    }

    public Observable<LoginResult> login(String username, String password) {
        LoginDto loginDto = new LoginDto(username, password);
        return authRepository.login(loginDto).map(
            loginResult -> {
                tokenProvider.setAccessToken(loginResult.accessToken());
                tokenProvider.setRefreshToken(loginResult.refreshToken());
                tokenProvider.setCurrentUser(loginResult.toUser());
                log.info("Login", "User {} logged in successfully with the accessToken {}",
                    loginResult.name(), loginResult.accessToken());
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

    /**
     * This method loads a saved refresh token and tries to log in the user to the API.
     *
     * @return Boolean If the login from refresh token succeeded
     */
    public boolean loginFromRefreshToken() {
        String refreshToken = persistenceManager.get("refreshToken", String.class);
        if (refreshToken == null) {
            return false;
        }
        authRepository.refresh(new RefreshDto(refreshToken)).map(
            loginResult -> {
                tokenProvider.setAccessToken(loginResult.accessToken());
                tokenProvider.setRefreshToken(loginResult.refreshToken());
                tokenProvider.setCurrentUser(loginResult.toUser());
                log.info("Login",
                    "User {} logged in with remember me successfully with the accessToken {}",
                    loginResult.name(), loginResult.accessToken());
                return loginResult;
            }
        ).blockingSubscribe();
        return true;
    }

    public Observable<Response<Void>> logout() {
        tokenProvider.setRefreshToken(null);
        persistenceManager.remove("refreshToken");
        return authRepository.logout();
    }

    public void saveRefreshToken() {
        persistenceManager.put("refreshToken",
            persistenceManager.get("rememberMe", Boolean.class) ? tokenProvider.getRefreshToken()
                : null);
    }
}
