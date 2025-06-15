package de.uniks.stp25.settletp.mocking;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.CreateUserDto;
import de.uniks.stp25.settletp.model.dto.UpdateUserDto;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestUserRepository implements UserRepository {

    @Override
    public Observable<List<User>> getUsers() {
        return null;
    }

    @Override
    public Observable<User> postUser(CreateUserDto createUserDto) {
        return null;
    }

    @Override
    public Observable<User> getUserById(String id) {
        return null;
    }

    @Override
    public Observable<User> patchUser(String id, UpdateUserDto updateUserDto) {
        return null;
    }

    @Override
    public Observable<User> deleteUser(String id) {
        return null;
    }
}
