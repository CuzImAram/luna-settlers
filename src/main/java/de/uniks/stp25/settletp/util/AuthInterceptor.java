package de.uniks.stp25.settletp.util;

import static org.fulib.fx.FulibFxApp.LOGGER;

import dagger.Lazy;
import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.AuthService;
import java.io.IOException;
import java.util.logging.Level;
import javax.inject.Inject;
import okhttp3.Interceptor;
import okhttp3.Response;
import retrofit2.HttpException;

public class AuthInterceptor implements Interceptor {

    @Inject
    Lazy<AuthService> authService;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    Lazy<App> app;

    @Inject
    public AuthInterceptor() {
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        return interceptRecursion(chain, 0);
    }

    public Response interceptRecursion(Chain chain, int depth) throws IOException {
        if (depth > 5) {
            throw new RuntimeException("Interceptor tried to refresh access token too many times");
        }

        Response response = chain.proceed(
            chain.request().newBuilder()
                .header("Authorization", "Bearer " + tokenProvider.getAccessToken())
                .build()
        );

        // Handle AccessToken expired
        if (response.code() == 401) {
            response.close();
            try {
                LOGGER.log(Level.INFO, "AccessToken expired, attempting to refresh");
                authService.get().refresh(tokenProvider.getRefreshToken()).blockingSubscribe();
            } catch (HttpException e) {

                // Handle RefreshToken expired, navigate to login
                if (e.code() == 401) {
                    LOGGER.log(Level.INFO, "RefreshToken expired, navigate to login screen");

                    try {
                        authService.get().logout().blockingSubscribe();
                    } catch (HttpException ex) {
                        LOGGER.log(Level.WARNING, "Could not log out " + ex);
                        // shutdown
                    }
                    app.get().show("/login");

                } else {
                    throw new RuntimeException("Could not refresh " + e);
                }

            }
            return interceptRecursion(chain, depth + 1);
        }

        return response;
    }
}