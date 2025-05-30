package de.uniks.stp25.settletp.di;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.di.modules.RESTModule;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import org.junit.jupiter.api.Test;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;

class RESTModuleTest {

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
        okhttp3.OkHttpClient client = RESTModule.provideOkHttpClient(tokenProvider);

        // Die Retrofit-Instanz
        Retrofit retrofit = RESTModule.provideRetrofit(client);
        assertNotNull(retrofit);

        // Repositories (Test deckt alle @Provides-Methoden ab)
        assertNotNull(RESTModule.provideAuthRepository(retrofit));
        assertNotNull(RESTModule.provideGameMembersRepository(retrofit));
        assertNotNull(RESTModule.provideGamesRepository(retrofit));
        assertNotNull(RESTModule.provideGroupsRepository(retrofit));
        assertNotNull(RESTModule.provideMessagesRepository(retrofit));
        assertNotNull(RESTModule.provideUserRepository(retrofit));
        assertNotNull(RESTModule.provideFriendsRepository(retrofit));
    }
}