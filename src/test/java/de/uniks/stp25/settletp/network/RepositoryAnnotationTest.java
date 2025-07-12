package de.uniks.stp25.settletp.network;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;

/**
 * Reflection based tests that ensure the expected HTTP annotations and paths are present on the
 * repository interfaces.  This guards against accidental changes that would break Retrofit
 * communication at runtime.
 */
class RepositoryAnnotationTest {

    @Test
    void testAuthRepositoryAnnotations() throws NoSuchMethodException {
        assertAnnotation(AuthRepository.class.getMethod("login",
            de.uniks.stp25.settletp.model.dto.LoginDto.class), POST.class, "auth/login");
        assertAnnotation(AuthRepository.class.getMethod("refresh",
            de.uniks.stp25.settletp.model.dto.RefreshDto.class), POST.class, "auth/refresh");
        assertAnnotation(AuthRepository.class.getMethod("logout"), POST.class, "/auth/logout");
    }

    @Test
    void testUserRepositoryAnnotations() throws NoSuchMethodException {
        Class<?> dto1 = de.uniks.stp25.settletp.model.dto.CreateUserDto.class;
        Class<?> dto2 = de.uniks.stp25.settletp.model.dto.UpdateUserDto.class;

        assertAnnotation(UserRepository.class.getMethod("getUsers"), GET.class, "users");
        assertAnnotation(UserRepository.class.getMethod("postUser", dto1), POST.class, "users");
        assertAnnotation(UserRepository.class.getMethod("getUserById", String.class), GET.class,
            "users/{id}");
        assertAnnotation(UserRepository.class.getMethod("patchUser", String.class, dto2),
            PATCH.class, "users/{id}");
        assertAnnotation(UserRepository.class.getMethod("deleteUser", String.class), DELETE.class,
            "users/{id}");
    }

    @Test
    void testGamesRepositoryAnnotations() throws NoSuchMethodException {
        Class<?> dto1 = de.uniks.stp25.settletp.model.dto.CreateGameDto.class;
        Class<?> dto2 = de.uniks.stp25.settletp.model.dto.UpdateGameDto.class;

        assertAnnotation(GamesRepository.class.getMethod("getGames"), GET.class, "games");
        assertAnnotation(GamesRepository.class.getMethod("createGame", dto1), POST.class, "games");
        assertAnnotation(GamesRepository.class.getMethod("getGameById", String.class), GET.class,
            "games/{id}");
        assertAnnotation(GamesRepository.class.getMethod("updateGame", String.class, dto2),
            PATCH.class, "games/{id}");
        assertAnnotation(GamesRepository.class.getMethod("deleteGame", String.class), DELETE.class,
            "games/{id}");
    }

    private static void assertAnnotation(Method method, Class<? extends Annotation> expectedAnno,
        String expectedPath) {
        Annotation anno = method.getAnnotation(expectedAnno);
        assertNotNull(anno,
            () -> "Method " + method + " missing annotation " + expectedAnno.getSimpleName());

        String path;
        try {
            path = (String) expectedAnno.getMethod("value").invoke(anno);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        assertEquals(expectedPath, path, () -> "Wrong path on method " + method.getName());
    }
}

