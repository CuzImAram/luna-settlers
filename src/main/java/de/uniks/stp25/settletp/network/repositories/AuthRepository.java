package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import io.reactivex.rxjava3.core.Observable;
import retrofit2.Response;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface AuthRepository {

    @POST("auth/login")
    Observable<LoginResult> login(@Body LoginDto loginDto);

    @POST("auth/refresh")
    Observable<LoginResult> refresh(@Body RefreshDto refreshDto);

    @POST("/auth/logout")
    Observable<Response<Void>> logout();
}