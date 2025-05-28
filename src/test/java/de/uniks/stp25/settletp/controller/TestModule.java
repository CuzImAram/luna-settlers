package de.uniks.stp25.settletp.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.FriendsRepository;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocket;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import io.reactivex.rxjava3.core.Observable;
import javax.inject.Singleton;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;

@Module
public class TestModule {

    @Provides
    @Singleton
    AuthRepository authRepository() {
        return mock(AuthRepository.class);
    }

    @Provides
    @Singleton
    FriendsRepository friendsRepository() {
        return mock(FriendsRepository.class);
    }

    @Provides
    @Singleton
    GameMembersRepository gameMembersRepository() {
        return mock(GameMembersRepository.class);
    }

    @Provides
    @Singleton
    GamesRepository gamesRepository() {
        return mock(GamesRepository.class);
    }

    @Provides
    @Singleton
    GroupsRepository groupsRepository() {
        return mock(GroupsRepository.class);
    }

    @Provides
    @Singleton
    MessagesRepository messagesRepository() {
        return mock(MessagesRepository.class);
    }

    @Provides
    @Singleton
    de.uniks.stp25.settletp.services.REST.UserService userService() {
        return mock(de.uniks.stp25.settletp.services.REST.UserService.class);
    }

    @Provides
    @Singleton
    UserRepository userRepository() {
        return mock(UserRepository.class);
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
        /*
        when(bus.gameEvents(any(Predicate.class))).thenReturn(Observable.never());
        when(bus.userEvents(any(Predicate.class))).thenReturn(Observable.never());
        when(bus.friendEvents(any(Predicate.class))).thenReturn(Observable.never());
        when(bus.groupEvents(any(Predicate.class))).thenReturn(Observable.never());
        when(bus.gameMessageEvents(any(Predicate.class))).thenReturn(Observable.never());
        when(bus.messageEvents(any(Predicate.class))).thenReturn(Observable.never());

         */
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
            .baseUrl("https://pioneers.uniks.de/api/v1/")
            .client(client)
            .addCallAdapterFactory(RxJava3CallAdapterFactory.create())
            .addConverterFactory(GsonConverterFactory.create())
            .build();
    }
}
