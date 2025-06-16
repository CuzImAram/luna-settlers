package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.NEW_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static de.uniks.stp25.settletp.mocking.MockingUtil.error;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.CreateUserDto;
import de.uniks.stp25.settletp.model.dto.UpdateUserDto;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import io.reactivex.rxjava3.core.Observable;
import java.io.IOException;
import java.util.List;

public class TestUserRepository implements UserRepository {

    @Override
    public Observable<List<User>> getUsers() {
        return Observable.just(List.of(OWN_USER, USER_2, NEW_USER));
    }

    @Override
    public Observable<User> postUser(CreateUserDto createUserDto) {
        if(createUserDto.name().equals(NEW_USER.name()))
            return success(NEW_USER);
        if(createUserDto.name().equals("existingUser"))
            return error("Username already taken. Please choose another.", "", 409);
        if(createUserDto.name().equals("RateLimit"))
            return error("Rate limit reached", "Too Many Requests", 429);
        if(createUserDto.password().equals("ShortPassword1!"))
            return error("Password too short", "Unauthorized", 400);
        if(createUserDto.name().equals("IO"))
            return Observable.error(new IOException());
        return null;
    }

    @Override
    public Observable<User> getUserById(String id) {
        if(id.equals(OWN_USER._id()))
            return success(OWN_USER);
        else if (id.equals(USER_2._id()))
            return success(USER_2);
        else if (id.equals(NEW_USER._id()))
            return success(NEW_USER);
        //else if ()
        return null;
    }

    @Override
    public Observable<User> patchUser(String id, UpdateUserDto updateUserDto) {
        if(updateUserDto.avatar() != null)
            return success(new User(OWN_USER._id(), OWN_USER.name(), OWN_USER.status(), OWN_USER.createdAt(), OWN_USER.updatedAt(),
                updateUserDto.avatar()));
        return success(OWN_USER);
    }

    @Override
    public Observable<User> deleteUser(String id) {
        return null;
    }
}
