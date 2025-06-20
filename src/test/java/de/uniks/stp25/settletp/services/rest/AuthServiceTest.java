package de.uniks.stp25.settletp.services.rest;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.util.PersistenceManager;
import io.reactivex.rxjava3.core.Observable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import retrofit2.Response;

public class AuthServiceTest {

    private AuthRepository authRepository;
    private TokenProvider tokenProvider;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authRepository = mock(AuthRepository.class);
        tokenProvider = mock(TokenProvider.class);
        authService = new AuthService(authRepository, tokenProvider,
            mock(PersistenceManager.class));
    }

    @Test
    void login_setsTokensAndReturnsResult() {
        String username = "test";
        String password = "pw";
        LoginResult result = mock(LoginResult.class);

        when(authRepository.login(any(LoginDto.class)))
            .thenReturn(Observable.just(result));
        when(result.accessToken()).thenReturn("token");
        when(result.toUser()).thenReturn(null);

        authService.login(username, password)
            .test()
            .assertValue(result);

        verify(tokenProvider).setAccessToken("token");
        verify(tokenProvider).setCurrentUser(null);
    }

    @Test
    void refresh_callsRepository() {
        String token = "refresh";
        LoginResult result = mock(LoginResult.class);
        when(authRepository.refresh(any(RefreshDto.class))).thenReturn(Observable.just(result));

        authService.refresh(token)
            .test()
            .assertValue(result);
    }

    @Test
    void logout_callsRepository() {
        Response<Void> resp = mock(Response.class);
        when(authRepository.logout()).thenReturn(Observable.just(resp));
        authService.logout().test().assertValue(resp);
    }
}
