package de.uniks.stp25.settletp.services.rest;

import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.util.PersistenceManager;
import io.reactivex.rxjava3.core.Observable;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import retrofit2.Response;

public class AuthServiceTest {

    private AuthRepository authRepository;
    private TokenProvider tokenProvider;
    private AuthService authService;
    private PersistenceManager persistenceManager;

    @BeforeEach
    void setUp() {
        authRepository = mock(AuthRepository.class);
        tokenProvider = mock(TokenProvider.class);
        persistenceManager = mock(PersistenceManager.class);
        authService = new AuthService(authRepository, tokenProvider, persistenceManager);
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

    @Test
    void loginFromRefreshToken_returnsTrueOnSuccess() {
        String refresh = "token-refresh";
        when(persistenceManager.get("refreshToken", String.class)).thenReturn(refresh);

        LoginResult result = mock(LoginResult.class);
        when(result.accessToken()).thenReturn("access");
        when(result.refreshToken()).thenReturn(refresh);
        when(result.toUser()).thenReturn(null);

        when(authRepository.refresh(any(RefreshDto.class))).thenReturn(Observable.just(result));

        boolean success = authService.loginFromRefreshToken();
        assertEquals(true, success);
        verify(tokenProvider).setAccessToken("access");
        verify(tokenProvider).setRefreshToken(refresh);
    }

    @Test
    void loginFromRefreshToken_returnsFalseWhenNoToken() {
        when(persistenceManager.get("refreshToken", String.class)).thenReturn(null);
        boolean success = authService.loginFromRefreshToken();
        assertEquals(false, success);
        verifyNoInteractions(authRepository);
    }

    @Test
    void saveRefreshToken_respectsRememberMeFlag() {
        when(persistenceManager.get("rememberMe", Boolean.class)).thenReturn(true);
        when(tokenProvider.getRefreshToken()).thenReturn("ref");
        authService.saveRefreshToken();
        verify(persistenceManager).put("refreshToken", "ref");

        // when rememberMe is disabled, null should be stored
        reset(persistenceManager);
        when(persistenceManager.get("rememberMe", Boolean.class)).thenReturn(false);
        authService.saveRefreshToken();
        verify(persistenceManager).put("refreshToken", null);
    }
}
