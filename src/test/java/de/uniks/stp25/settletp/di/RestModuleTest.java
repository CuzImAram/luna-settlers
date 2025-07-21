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
        App app = new App();
        MainComponent component = DaggerMainComponent.builder()
            .mainApp(app)
            .build();

        TokenProvider tokenProvider = component.tokenProvider();
        assertNotNull(tokenProvider);

        okhttp3.OkHttpClient client = RestModule.provideOkHttpClient(tokenProvider);

        Retrofit retrofit = RestModule.provideRetrofit(client);
        assertNotNull(retrofit);

        assertNotNull(RestModule.provideAuthRepository(retrofit));
        assertNotNull(RestModule.provideGameMembersRepository(retrofit));
        assertNotNull(RestModule.provideGamesRepository(retrofit));
        assertNotNull(RestModule.provideGroupsRepository(retrofit));
        assertNotNull(RestModule.provideMessagesRepository(retrofit));
        assertNotNull(RestModule.provideUserRepository(retrofit));
        assertNotNull(RestModule.provideFriendsRepository(retrofit));
        assertNotNull(RestModule.providePioneersRepository(retrofit));
        assertNotNull(RestModule.provideMapTemplatesRepository(retrofit));
        assertNotNull(RestModule.provideMapVotesRepository(retrofit));
    }
}