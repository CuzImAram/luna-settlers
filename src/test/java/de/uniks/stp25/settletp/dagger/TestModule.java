package de.uniks.stp25.settletp.dagger;

import static org.mockito.Mockito.mock;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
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
    UserRepository userRepository() {
        return mock(UserRepository.class);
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
    TokenProvider tokenProvider() {
        return mock(TokenProvider.class);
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
