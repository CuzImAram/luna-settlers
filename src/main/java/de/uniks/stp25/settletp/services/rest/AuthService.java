package de.uniks.stp25.settletp.services.rest;


import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import io.reactivex.rxjava3.core.Observable;
import javax.inject.Inject;
import retrofit2.Response;


public class AuthService {

    final AuthRepository authRepository;


    final TokenProvider tokenProvider;

    @Inject
    public AuthService(AuthRepository authRepository, TokenProvider tokenProvider) {
        this.authRepository = authRepository;
        this.tokenProvider = tokenProvider;
    }

    public Observable<LoginResult> login(String username, String password) {
        LoginDto loginDto = new LoginDto(username, password);
        return authRepository.login(loginDto).map(
            loginResult -> {
                tokenProvider.setAccessToken(loginResult.accessToken());
                tokenProvider.setCurrentUser(loginResult.toUser());
                System.out.println(loginResult._id());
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
