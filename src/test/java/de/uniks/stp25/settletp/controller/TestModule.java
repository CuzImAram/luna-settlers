package de.uniks.stp25.settletp.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.mocking.TestAuthRepository;
import de.uniks.stp25.settletp.mocking.TestFriendsRepository;
import de.uniks.stp25.settletp.mocking.TestGameMembersRepository;
import de.uniks.stp25.settletp.mocking.TestGamesRepository;
import de.uniks.stp25.settletp.mocking.TestGroupsRepository;
import de.uniks.stp25.settletp.mocking.TestMapTemplatesRepository;
import de.uniks.stp25.settletp.mocking.TestMessagesRepository;
import de.uniks.stp25.settletp.mocking.TestPioneersRepository;
import de.uniks.stp25.settletp.mocking.TestUserRepository;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.FriendsRepository;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import de.uniks.stp25.settletp.network.repositories.MapTemplatesRepository;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.PioneersRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocket;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.util.PersistenceManager;
import io.reactivex.rxjava3.core.Observable;
import javax.inject.Singleton;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import okhttp3.logging.HttpLoggingInterceptor.Level;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;

@Module
public class TestModule {

    @Provides
    @Singleton
    AuthRepository authRepository() {
        return spy(TestAuthRepository.class);
    }

    @Provides
    @Singleton
    FriendsRepository friendsRepository() {
        return spy(TestFriendsRepository.class);
    }

    @Provides
    @Singleton
    GameMembersRepository gameMembersRepository() {
        return spy(TestGameMembersRepository.class);
    }

    @Provides
    @Singleton
    GamesRepository gamesRepository() {
        return spy(TestGamesRepository.class);
    }

    @Provides
    @Singleton
    GroupsRepository groupsRepository() {
        return spy(TestGroupsRepository.class);
    }

    @Provides
    @Singleton
    MessagesRepository messagesRepository() {
        return spy(TestMessagesRepository.class);
    }

    @Provides
    @Singleton
    PioneersRepository pioneersRepository() {
        return spy(TestPioneersRepository.class);
    }

    @Provides
    @Singleton
    UserRepository userRepository() {
        return spy(TestUserRepository.class);
    }

    @Provides
    @Singleton
    MapTemplatesRepository mapTemplatesRepository() {
        return spy(TestMapTemplatesRepository.class);
    }

    @Provides
    @Singleton
    MapVotesRepository mapVotesRepository() {
        return spy(MapVotesRepository.class);
    }


    @Provides
    @Singleton
    TokenProvider tokenProvider() {
        return mock(TokenProvider.class);
    }

    @Provides
    @Singleton
    WebSocket webSocket() {
        return mock(WebSocket.class);
    }

    @Provides
    @Singleton
    WebSocketClient webSocketClient() {
        WebSocketClient client = mock(WebSocketClient.class);
        // default stub for any WebSocketClient.listen calls to avoid null in caches
        when(client.listen(any(), any())).thenReturn(Observable.never());
        return client;
    }

    /**
     * Mocked WebSocketBus for controlled WebSocket event stubbing in tests.
     */
    @Provides
    @Singleton
    WebSocketBus webSocketBus() {
        WebSocketBus bus = mock(WebSocketBus.class);
        // Stub mapTemplateEvents to return an empty observable instead of null
        when(bus.mapTemplateEvents(any())).thenReturn(Observable.never());
        return bus;
    }

    @Singleton
    @Provides
    public static Retrofit provideRetrofit(TokenProvider tokenProvider) {
        HttpLoggingInterceptor log = new HttpLoggingInterceptor();
        log.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
            .addInterceptor(chain -> {
                String token = tokenProvider.getAccessToken(); // Implement this securely
                return chain.proceed(
                    chain.request().newBuilder()
                        .addHeader("Authorization", "Bearer " + token)
                        .build()
                );
            }).addInterceptor(log)
            .build();

        return new Retrofit.Builder()
            .baseUrl("https://pioneers.uniks.de/api/v4/")
            .client(client)
            .addCallAdapterFactory(RxJava3CallAdapterFactory.create())
            .addConverterFactory(GsonConverterFactory.create())
            .build();
    }

    @Singleton
    @Provides
    public static OkHttpClient provideOkHttpClient(TokenProvider tokenProvider) {
        HttpLoggingInterceptor log = new HttpLoggingInterceptor();
        log.setLevel(Level.NONE);

        return new OkHttpClient.Builder()
            .addInterceptor(chain -> {
                String token = tokenProvider.getAccessToken();
                return chain.proceed(
                    chain.request().newBuilder()
                        .addHeader("Authorization", "Bearer " + token)
                        .build()
                );
            })
            .addInterceptor(log)
            .build();
    }

    @Singleton
    @Provides
    public static PersistenceManager providePersistenceManager() {
        PersistenceManager persistenceManager = mock(PersistenceManager.class);
        when(persistenceManager.get(anyString(), any())).thenReturn(null);
        return persistenceManager;
    }

}
