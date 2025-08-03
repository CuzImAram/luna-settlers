package de.uniks.stp25.settletp.di;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.di.components.*;
import de.uniks.stp25.settletp.di.modules.*;
import de.uniks.stp25.settletp.model.token.*;
import de.uniks.stp25.settletp.util.*;
import org.junit.jupiter.api.*;
import retrofit2.*;

class RestModuleTest {

    @Test
    void allProvidersShouldReturnInstances() {
        App app = new App();
        MainComponent component = DaggerMainComponent.builder()
            .mainApp(app)
            .build();

        TokenProvider tokenProvider = component.tokenProvider();
        assertNotNull(tokenProvider);

        okhttp3.OkHttpClient client = RestModule.provideOkHttpClient(tokenProvider,
            mock(AuthInterceptor.class));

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
    }
}