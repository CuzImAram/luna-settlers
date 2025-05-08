package de.uniks.stp25.settletp.network.repositories;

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