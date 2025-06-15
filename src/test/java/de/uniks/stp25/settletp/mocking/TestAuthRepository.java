package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER_LOGIN_RESULT;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static de.uniks.stp25.settletp.mocking.MockingUtil.error;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import io.reactivex.rxjava3.core.Observable;
import java.io.IOException;
import java.net.UnknownHostException;
import retrofit2.Response;

public class TestAuthRepository implements AuthRepository {

    @Override
    public Observable<LoginResult> login(LoginDto loginDto) {
        switch (loginDto.name()) {
            case "own user":
                if (loginDto.password().equals("TestPass1234!")) {
                    return success(OWN_USER_LOGIN_RESULT);
                }
            case "RateLimit":
                return error("Rate limit reached", "Too Many Requests", 429);
            case "UnknownHost":
                return Observable.error(new UnknownHostException());
            case "IO":
                return Observable.error(new IOException());
            case "newUser":
                return success(new LoginResult(USER_2.createdAt(), USER_2.updatedAt(), USER_2._id(),
                    USER_2.name(),
                    USER_2.status(), USER_2.avatar(), "access", "refresh"));
        }
        if (loginDto.password().length() < 8) {
            return error("Password too short", "Unauthorized", 400);
        }
        return error("Invalid username or password.", "Unauthorized", 401);
    }

    @Override
    public Observable<LoginResult> refresh(RefreshDto refreshDto) {
        return success(null);
    }

    @Override
    public Observable<Response<Void>> logout() {
        return success(Response.success(null));
    }
}
