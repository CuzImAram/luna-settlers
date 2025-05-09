package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.CreateUserDto;
import de.uniks.stp25.settletp.model.dto.UpdateUserDto;
import retrofit2.Call;
import retrofit2.http.*;

public interface UserRepository {
    @GET("/users")
    Call<User> getUser();

    @POST("/users")
    Call<User> postUser(@Body CreateUserDto createUserDto);

    @GET("/users/{id}")
    Call<User> getUserById(@Path("id") String id);

    @PATCH("/users/{id}")
    Call<User> patchUser(@Path("id") String id, @Body UpdateUserDto updateUserDto);

    @DELETE("/users/{id}")
    Call<User> deleteUser(@Path("id") String id);

}
