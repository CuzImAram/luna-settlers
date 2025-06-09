package de.uniks.stp25.settletp.di;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.di.modules.RestModule;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import org.junit.jupiter.api.Test;
import retrofit2.Retrofit;

class RestModuleTest {

    @Test
    void allProvidersShouldReturnInstances() {
        // Arrange: Baue den Dagger-Graph
        App app = new App();
        MainComponent component = DaggerMainComponent.builder()
            .mainApp(app)
            .build();

        // Über TokenProvider kannst du später das AccessToken setzen, wenn du willst:
        TokenProvider tokenProvider = component.tokenProvider();
        assertNotNull(tokenProvider);

        // Erzeuge einen OkHttp-Client unter Verwendung des TokenProviders
        okhttp3.OkHttpClient client = RestModule.provideOkHttpClient(tokenProvider);

        // Die Retrofit-Instanz
        Retrofit retrofit = RestModule.provideRetrofit(client);
        assertNotNull(retrofit);

        // Repositories (Test deckt alle @Provides-Methoden ab)
        assertNotNull(RestModule.provideAuthRepository(retrofit));
        assertNotNull(RestModule.provideGameMembersRepository(retrofit));
        assertNotNull(RestModule.provideGamesRepository(retrofit));
        assertNotNull(RestModule.provideGroupsRepository(retrofit));
        assertNotNull(RestModule.provideMessagesRepository(retrofit));
        assertNotNull(RestModule.provideUserRepository(retrofit));
        assertNotNull(RestModule.provideFriendsRepository(retrofit));
        assertNotNull(RestModule.providePioneersRepository(retrofit));
    }
}