package de.uniks.stp25.settletp.di.modules;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.model.token.DefaultTokenProvider;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.*;
import de.uniks.stp25.settletp.services.REST.AuthService;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.moshi.MoshiConverterFactory;

import javax.inject.Singleton;

@Module
public class RESTModule {
    // Repo Providers START
    @Singleton
    @Provides
    static Retrofit provideRetrofit(TokenProvider tokenProvider) {
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    String token = tokenProvider.getAccessToken(); // Implement this securely
                    return chain.proceed(
                            chain.request().newBuilder()
                                    .addHeader("Authorization", "Bearer " + token)
                                    .build()
                    );
                })
                .build();

        return new Retrofit.Builder()
                .baseUrl("https://pioneers.uniks.de/api/v1")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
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
    static AuthService provideAuthService(AuthRepository authRepository) {
        return new AuthService(authRepository);
    }

    // Service Providers END

    // Auth Token Provider
    @Provides
    @Singleton
    static TokenProvider provideTokenProvider() {
        return new DefaultTokenProvider();
    }
}
