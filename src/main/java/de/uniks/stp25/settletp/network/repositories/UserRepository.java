package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.CreateUserDto;
import de.uniks.stp25.settletp.model.dto.UpdateUserDto;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface UserRepository {

    @GET("users")
    Observable<List<User>> getUsers();

    @POST("users")
    Observable<User> postUser(@Body CreateUserDto createUserDto);

    @GET("users/{id}")
    Observable<User> getUserById(@Path("id") String id);

    @PATCH("users/{id}")
    Observable<User> patchUser(@Path("id") String id, @Body UpdateUserDto updateUserDto);

    @DELETE("users/{id}")
    Observable<User> deleteUser(@Path("id") String id);

}
