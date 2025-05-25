import static org.mockito.Mockito.mock;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.FriendsRepository;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocket;
import javax.inject.Singleton;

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
    UserRepository userRepository() {
        return mock(UserRepository.class);
    }

    @Provides
    @Singleton
    WebSocket webSocket() {
        return mock(WebSocket.class);
    }
}
