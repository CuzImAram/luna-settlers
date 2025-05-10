package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.CreateUserDto;
import de.uniks.stp25.settletp.model.dto.UpdateUserDto;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import io.reactivex.rxjava3.core.Observable;

import javax.inject.Inject;
import java.util.List;

public class UserService {

    UserRepository userRepository;

    @Inject
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Observable<User> getUsers() {
        return this.userRepository.getUsers();
    }
    public Observable<User> createUser(String username, String avatar, String password) {
        return this.userRepository.postUser(new CreateUserDto(username,avatar,password));
    }
    public Observable<User> getUserById(String userId) {
        return this.userRepository.getUserById(userId);
    }
    public Observable<User> updateUser(String userId, String username, String status, String avatar, List<String> friends, String password) {
        return this.userRepository.patchUser(userId, new UpdateUserDto(username,status,avatar,friends,password));
    }
    public Observable<User> deleteUser(String userId) {
        return this.userRepository.deleteUser(userId);
    }

}
