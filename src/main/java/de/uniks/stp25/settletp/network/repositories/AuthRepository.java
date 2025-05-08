package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface AuthRepository {
    @POST("/auth/login")
    Call<LoginResult> login(@Body LoginDto loginDto);

    @POST("/auth/refresh")
    Call<LoginResult> refresh(@Body RefreshDto refreshDto);
/*
    @POST("/auth/logout")
    Call<>*/
}