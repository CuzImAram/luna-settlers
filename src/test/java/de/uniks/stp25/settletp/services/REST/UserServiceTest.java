package de.uniks.stp25.settletp.services.REST;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.CreateUserDto;
import de.uniks.stp25.settletp.model.dto.UpdateUserDto;
import de.uniks.stp25.settletp.model.enums.Status;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserServiceTest {

    UserRepository userRepository;
    TokenProvider tokenProvider;
    UserService userService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        tokenProvider = mock(TokenProvider.class);
        userService = new UserService(userRepository, tokenProvider);
    }

    @Test
    void getUsers_success() {
        List<User> users = List.of(mock(User.class));
        when(userRepository.getUsers()).thenReturn(Observable.just(users));
        List<User> result = userService.getUsers().blockingFirst();
        assertEquals(users, result);
        verify(userRepository).getUsers();
    }

    @Test
    void getUsers_error() {
        when(userRepository.getUsers()).thenReturn(Observable.error(new RuntimeException("fail")));
        userService.getUsers().test().assertError(RuntimeException.class);
    }

    @Test
    void createUser_success() {
        User user = mock(User.class);
        when(userRepository.postUser(any(CreateUserDto.class)))
            .thenReturn(Observable.just(user));
        User result = userService.createUser("user", "avatar", "pass").blockingFirst();
        assertEquals(user, result);
        verify(userRepository).postUser(argThat(dto ->
            dto.name().equals("user") &&
                dto.avatar().equals("avatar") &&
                dto.password().equals("pass")
        ));
    }

    @Test
    void createUser_error() {
        when(userRepository.postUser(any(CreateUserDto.class)))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        userService.createUser("user", "avatar", "pass").test().assertError(RuntimeException.class);
    }

    @Test
    void getUserById_success() {
        User user = mock(User.class);
        when(userRepository.getUserById("id")).thenReturn(Observable.just(user));
        User result = userService.getUserById("id").blockingFirst();
        assertEquals(user, result);
        verify(userRepository).getUserById("id");
    }

    @Test
    void getUserById_error() {
        when(userRepository.getUserById(anyString()))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        userService.getUserById("id").test().assertError(RuntimeException.class);
    }

    @Test
    void updateUser_success() {
        User user = mock(User.class);
        when(userRepository.patchUser(eq("id"), any(UpdateUserDto.class)))
            .thenReturn(Observable.just(user));
        User result = userService.updateUser("id", "user", Status.ONLINE, "avatar", "pass")
            .blockingFirst();
        assertEquals(user, result);
        verify(userRepository).patchUser(eq("id"), argThat(dto ->
            dto.name().equals("user") &&
                dto.status().equals(Status.ONLINE.getStatus()) &&
                dto.avatar().equals("avatar") &&
                dto.password().equals("pass")
        ));
    }

    @Test
    void updateUser_error() {
        when(userRepository.patchUser(anyString(), any(UpdateUserDto.class)))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        userService.updateUser("id", "user", Status.ONLINE, "avatar", "pass").test()
            .assertError(RuntimeException.class);
    }

    @Test
    void setStatus_success() {
        User user = mock(User.class);
        when(user._id()).thenReturn("id");
        when(user.name()).thenReturn("user");
        when(user.avatar()).thenReturn("avatar");
        when(userRepository.patchUser(eq("id"), any(UpdateUserDto.class)))
            .thenReturn(Observable.just(user));
        User result = userService.setStatus(user, Status.ONLINE).blockingFirst();
        assertEquals(user, result);
    }

    @Test
    void setAvatar_success() {
        User user = mock(User.class);
        when(user._id()).thenReturn("id");
        when(user.name()).thenReturn("user");
        when(user.avatar()).thenReturn("oldAvatar");
        when(user.status()).thenReturn("online");
        when(userRepository.patchUser(eq("id"), any(UpdateUserDto.class)))
            .thenReturn(Observable.just(user));
        User result = userService.setAvatar(user, "newAvatar").blockingFirst();
        assertEquals(user, result);
    }

    @Test
    void deleteUser_success() {
        User user = mock(User.class);
        when(userRepository.deleteUser("id")).thenReturn(Observable.just(user));
        User result = userService.deleteUser("id").blockingFirst();
        assertEquals(user, result);
        verify(userRepository).deleteUser("id");
    }

    @Test
    void deleteUser_error() {
        when(userRepository.deleteUser(anyString()))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        userService.deleteUser("id").test().assertError(RuntimeException.class);
    }
}