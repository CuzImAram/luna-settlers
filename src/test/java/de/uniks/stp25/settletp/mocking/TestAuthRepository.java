package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER_LOGIN_RESULT;
import static de.uniks.stp25.settletp.mocking.MockingUtil.error;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import io.reactivex.rxjava3.core.Observable;
import retrofit2.Response;

public class TestAuthRepository implements AuthRepository {

    @Override
    public Observable<LoginResult> login(LoginDto loginDto) {
        if ("own user".equals(loginDto.name()) && "1234".equals(loginDto.password())) {
            // If username and password match
            return success(OWN_USER_LOGIN_RESULT);
        } else {
            // Return an HTTP error
            return error("Invalid username or password.", "Unauthorized", 401);
        }
    }

    @Override
    public Observable<LoginResult> refresh(RefreshDto refreshDto) {
        return success(null);
    }

    @Override
    public Observable<Response<Void>> logout() {
        return null;
    }
}
