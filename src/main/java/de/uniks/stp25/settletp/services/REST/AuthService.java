package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.RefreshDto;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import retrofit2.Call;
import retrofit2.Callback;

import javax.inject.Inject;

public class AuthService {

    AuthRepository authRepository;

    @Inject
    public AuthService(AuthRepository authRepository) {
        this.authRepository= authRepository;
    }

    public void login(String username, String password) {
        LoginDto loginDto = new LoginDto(username, password);
        Call<LoginResult> loginCall = this.authRepository.login(loginDto);

        loginCall.enqueue(new Callback<LoginResult>() {
            @Override
            public void onResponse(Call<LoginResult> call, retrofit2.Response<LoginResult> response) {
                if (response.isSuccessful()) {
                    LoginResult loginResult = response.body();
                    if (loginResult != null) {
                        // Handle successful login
                        System.out.println("Login successful: " + loginResult);
                    } else {
                        // Handle null response body
                        System.out.println("Login failed: No response body");
                    }
                } else {
                    // Handle unsuccessful login
                    System.out.println("Login failed: " + response.message());
                }
            }

            @Override
            public void onFailure(Call<LoginResult> call, Throwable t) {
                // Handle failure
                System.out.println("Login failed: " + t.getMessage());
            }
        });
    }

    /**
     * This method is used to refresh the access token using the refresh token.
     * It sends a POST request to the /auth/refresh endpoint with the refresh token.
     *
     * @param token The refresh token to be used for refreshing the access token.
     * @return LoginResult The new access token and other related information.
     */
    public void refresh(String token){
        RefreshDto refreshDto = new RefreshDto(token);
        Call<LoginResult> refreshCall = this.authRepository.refresh(refreshDto);

        refreshCall.enqueue(new Callback<LoginResult>() {
            @Override
            public void onResponse(Call<LoginResult> call, retrofit2.Response<LoginResult> response) {
                if (response.isSuccessful()) {
                    LoginResult loginResult = response.body();
                    if (loginResult != null) {
                        // Handle successful refresh
                        System.out.println("Refresh successful: " + loginResult);
                    } else {
                        // Handle null response body
                        System.out.println("Refresh failed: No response body");
                    }
                } else {
                    // Handle unsuccessful refresh
                    System.out.println("Refresh failed: " + response.message());
                }
            }

            @Override
            public void onFailure(Call<LoginResult> call, Throwable t) {
                // Handle failure
                System.out.println("Refresh failed: " + t.getMessage());
            }
        });
    }
}
