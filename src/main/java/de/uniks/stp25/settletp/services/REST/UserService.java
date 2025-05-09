package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.CreateUserDto;
import de.uniks.stp25.settletp.model.dto.UpdateUserDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javax.inject.Inject;

public class UserService {

    UserRepository userRepository;
    TokenProvider tokenProvider;

    @Inject
    public UserService(UserRepository userRepository, TokenProvider tokenProvider) {
        this.userRepository = userRepository;
        this.tokenProvider = tokenProvider;
    }

    public Observable<List<User>> getUsers() {
        return this.userRepository.getUsers();
    }

    public Observable<User> createUser(String username, String avatar, String password) {
        return this.userRepository.postUser(new CreateUserDto(username, avatar, password));
    }

    public Observable<User> getUserById(String userId) {
        return this.userRepository.getUserById(userId);
    }

    public Observable<User> updateUser(String userId, String username, String status, String avatar,
        List<String> friends, String password) {
        return this.userRepository.patchUser(userId,
            new UpdateUserDto(username, status, avatar, friends, password));
    }

    public Observable<User> deleteUser(String userId) {
        return this.userRepository.deleteUser(userId);
    }

}
