package de.uniks.stp25.settletp.di.modules;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.model.token.DefaultTokenProvider;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.GameService;
import de.uniks.stp25.settletp.services.REST.GroupsService;
import de.uniks.stp25.settletp.services.REST.MessageService;
import de.uniks.stp25.settletp.services.REST.UserService;
import javax.inject.Singleton;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;

@Module
public class RESTModule {

    // Repo Providers START
    @Singleton
    @Provides
    static Retrofit provideRetrofit(TokenProvider tokenProvider) {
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
    static AuthRepository provideAuthRepository(Retrofit retrofit) {
        return retrofit.create(AuthRepository.class);
    }

    @Singleton
    @Provides
    static GameMembersRepository provideGameMembersRepository(Retrofit retrofit) {
        return retrofit.create(GameMembersRepository.class);
    }


    @Singleton
    @Provides
    static GamesRepository provideGamesRepository(Retrofit retrofit) {
        return retrofit.create(GamesRepository.class);
    }

    @Singleton
    @Provides
    static GroupsRepository provideGroupsRepository(Retrofit retrofit) {
        return retrofit.create(GroupsRepository.class);
    }

    @Singleton
    @Provides
    static MessagesRepository provideMessagesRepository(Retrofit retrofit) {
        return retrofit.create(MessagesRepository.class);
    }

    @Singleton
    @Provides
    static UserRepository provideUserRepository(Retrofit retrofit) {
        return retrofit.create(UserRepository.class);
    }
    // Repo Providers END

    // Service Providers START
    @Singleton
    @Provides
    static AuthService provideAuthService(AuthRepository authRepository,
        TokenProvider tokenProvider) {
        return new AuthService(authRepository, tokenProvider);
    }

    @Singleton
    @Provides
    static GameMembersService provideGameMembersService(
        GameMembersRepository gameMembersRepository) {
        return new GameMembersService(gameMembersRepository);
    }

    @Singleton
    @Provides
    static GameService provideGamesService(GamesRepository gamesRepository) {
        return new GameService(gamesRepository);
    }

    @Singleton
    @Provides
    static GroupsService provideGroupsService(GroupsRepository groupsRepository) {
        return new GroupsService(groupsRepository);
    }

    @Singleton
    @Provides
    static MessageService provideMessagesService(MessagesRepository messagesRepository) {
        return new MessageService(messagesRepository);
    }

    @Singleton
    @Provides
    static UserService provideUserService(UserRepository userRepository,
        TokenProvider tokenProvider) {
        return new UserService(userRepository, tokenProvider);
    }

    // Service Providers END

    // Auth Token Provider
    @Provides
    @Singleton
    static TokenProvider provideTokenProvider() {
        return new DefaultTokenProvider();
    }
}
