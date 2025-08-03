package de.uniks.stp25.settletp.di.modules;

import dagger.Module;
import dagger.Provides;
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
import de.uniks.stp25.settletp.services.rest.AuthService;
import de.uniks.stp25.settletp.util.AuthInterceptor;
import de.uniks.stp25.settletp.util.PersistenceManager;
import javax.inject.Singleton;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import okhttp3.logging.HttpLoggingInterceptor.Level;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;

@Module
public abstract class RestModule {

    // Repo Providers START
    @Singleton
    @Provides
    public static OkHttpClient provideOkHttpClient(TokenProvider tokenProvider,
        AuthInterceptor authInterceptor) {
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
            .addInterceptor(authInterceptor)
            .build();
    }

    @Singleton
    @Provides
    public static Retrofit provideRetrofit(OkHttpClient client) {
        return new Retrofit.Builder()
            .baseUrl("https://pioneers.uniks.de/api/v4/")
            .client(client)
            .addCallAdapterFactory(RxJava3CallAdapterFactory.create())
            .addConverterFactory(GsonConverterFactory.create())
            .build();
    }

    @Singleton
    @Provides
    public static AuthRepository provideAuthRepository(Retrofit retrofit) {
        return retrofit.create(AuthRepository.class);
    }

    @Singleton
    @Provides
    public static GameMembersRepository provideGameMembersRepository(Retrofit retrofit) {
        return retrofit.create(GameMembersRepository.class);
    }


    @Singleton
    @Provides
    public static GamesRepository provideGamesRepository(Retrofit retrofit) {
        return retrofit.create(GamesRepository.class);
    }

    @Singleton
    @Provides
    public static GroupsRepository provideGroupsRepository(Retrofit retrofit) {
        return retrofit.create(GroupsRepository.class);
    }

    @Singleton
    @Provides
    public static MessagesRepository provideMessagesRepository(Retrofit retrofit) {
        return retrofit.create(MessagesRepository.class);
    }

    @Singleton
    @Provides
    public static UserRepository provideUserRepository(Retrofit retrofit) {
        return retrofit.create(UserRepository.class);
    }

    @Singleton
    @Provides
    public static FriendsRepository provideFriendsRepository(Retrofit retrofit) {
        return retrofit.create(FriendsRepository.class);
    }

    @Singleton
    @Provides
    public static PioneersRepository providePioneersRepository(Retrofit retrofit) {
        return retrofit.create(PioneersRepository.class);
    }

    @Singleton
    @Provides
    public static MapTemplatesRepository provideMapTemplatesRepository(Retrofit retrofit) {
        return retrofit.create(MapTemplatesRepository.class);
    }

    // Repo Providers END

    // Repo Providers END

    // Service Providers START
    @Singleton
    @Provides
    public static AuthService provideAuthService(AuthRepository authRepository,
        TokenProvider tokenProvider, PersistenceManager persistenceManager) {
        return new AuthService(authRepository, tokenProvider, persistenceManager);
    }

    @Singleton
    @Provides
    public static PersistenceManager providePersistenceManager() {
        return new PersistenceManager();
    }

    // Service Providers END

    // Auth Token Provider
}
