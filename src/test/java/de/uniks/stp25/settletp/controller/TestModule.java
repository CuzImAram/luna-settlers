package de.uniks.stp25.settletp.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.mocking.TestAuthRepository;
import de.uniks.stp25.settletp.mocking.TestGameMembersRepository;
import de.uniks.stp25.settletp.mocking.TestGamesRepository;
import de.uniks.stp25.settletp.mocking.TestGroupsRepository;
import de.uniks.stp25.settletp.mocking.TestMessagesRepository;
import de.uniks.stp25.settletp.mocking.TestPioneersRepository;
import de.uniks.stp25.settletp.mocking.TestUserRepository;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.FriendsRepository;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.PioneersRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocket;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.rest.FriendsService;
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
        return mock(FriendsRepository.class);
    }

    @Provides
    @Singleton
    FriendsService friendsService(FriendsRepository friendsRepository) {
        // Most tests only need non-null Observables; provide a lightweight mock that delegates to
        // the mocked repository where useful.
        FriendsService friendsService = mock(
            FriendsService.class);

        // getFriends – propagate to repository so that existing stubs on repository remain valid.
        when(friendsService.getFriends(anyString(), anyString())).thenAnswer(inv -> {
            String uid = inv.getArgument(0);
            String status = inv.getArgument(1);
            Observable<java.util.List<de.uniks.stp25.settletp.model.Friend>> obs =
                friendsRepository.getFriends(uid, status);
            return obs != null ? obs
                : io.reactivex.rxjava3.core.Observable.just(java.util.List.of());
        });

        // sendFriendRequest / answerRequest / deleteFriend – never emitting observable by default
        when(friendsService.sendFriendRequest(anyString(), anyString()))
            .thenReturn(io.reactivex.rxjava3.core.Observable.never());
        when(friendsService.answerRequest(anyString(), anyString(), anyString()))
            .thenReturn(io.reactivex.rxjava3.core.Observable.never());
        when(friendsService.deleteFriend(anyString(), anyString()))
            .thenReturn(io.reactivex.rxjava3.core.Observable.never());

        return friendsService;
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
    de.uniks.stp25.settletp.services.rest.UserService userService(
        UserRepository userRepository) {
        // Mockito mock with default behaviour adjusted so that tests can rely on the service
        // without having to stub every single call individually.
        de.uniks.stp25.settletp.services.rest.UserService userService = mock(
            de.uniks.stp25.settletp.services.rest.UserService.class);

        // 1) getUsers – return an empty list by default to avoid NPEs in components that subscribe
        when(userService.getUsers())
            .thenReturn(io.reactivex.rxjava3.core.Observable.just(java.util.List.of()));

        // 2) createUser – delegate to the (also mocked) UserRepository. This allows individual
        //    tests to keep stubbing the repository as before while still ensuring that the service
        //    returns the same Observable.
        when(userService.createUser(anyString(), any(), anyString())).thenAnswer(inv -> {
            String username = inv.getArgument(0);
            String avatar = inv.getArgument(1);
            String password = inv.getArgument(2);
            return userRepository.postUser(new de.uniks.stp25.settletp.model.dto.CreateUserDto(
                username, avatar, password));
        });

        // 3) setStatus / setAvatar – simple never-emitting Observable is enough for side-effects
        when(userService.setStatus(any(de.uniks.stp25.settletp.model.User.class), any()))
            .thenReturn(io.reactivex.rxjava3.core.Observable.never());
        when(
            userService.setAvatar(any(de.uniks.stp25.settletp.model.User.class), any(String.class)))
            .thenReturn(io.reactivex.rxjava3.core.Observable.never());

        return userService;
    }

    @Provides
    @Singleton
    UserRepository userRepository() {
        return spy(TestUserRepository.class);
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
