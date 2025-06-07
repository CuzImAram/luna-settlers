package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.CreateUserDto;
import de.uniks.stp25.settletp.model.dto.UpdateUserDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javax.inject.Inject;

/**
 * UserService is a service class that provides methods to interact with the UserRepository. It
 * allows for creating, retrieving, updating, and deleting users.
 */
public class UserService {

    final UserRepository userRepository;
    final TokenProvider tokenProvider;

    /**
     * Constructor for UserService.
     */
    @Inject
    public UserService(UserRepository userRepository, TokenProvider tokenProvider) {
        this.userRepository = userRepository;
        this.tokenProvider = tokenProvider;
    }

    /**
     * Get a list of all users from the UserRepository.
     *
     * @return an Observable that emits the result
     */
    public Observable<List<User>> getUsers() {
        return this.userRepository.getUsers();
    }

    /**
     * Create a new user using the UserRepository.
     *
     * @return an Observable that emits the result
     */
    public Observable<User> createUser(String username, String avatar, String password) {
        return this.userRepository.postUser(new CreateUserDto(username, avatar, password));
    }

    /**
     * Get a user by ID from the UserRepository.
     *
     * @return an Observable that emits the result
     */
    public Observable<User> getUserById(String userId) {
        return this.userRepository.getUserById(userId);
    }

    /**
     * Update a user using the UserRepository.
     *
     * @return an Observable that emits the result
     */
    public Observable<User> updateUser(String userId, String username, String status, String avatar,
        String password) {
        return this.userRepository.patchUser(userId,
            new UpdateUserDto(username, status, avatar, password));
    }

    public Observable<User> setStatus(User user, String status) {
        return updateUser(user._id(), null, status, null, null);
    }

    public Observable<User> setAvatar(User user, String avatar) {
        return updateUser(user._id(), null, null, avatar, null);
    }

    /**
     * Delete a user using the UserRepository.
     *
     * @return an Observable that emits the result
     */
    public Observable<User> deleteUser(String userId) {
        return this.userRepository.deleteUser(userId);
    }

}
