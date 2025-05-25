package de.uniks.stp25.settletp.controller;

import dagger.Component;
import de.uniks.stp25.settletp.controller.auth.LoginController;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.di.modules.MainModule;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.services.REST.UserService;
import javax.inject.Singleton;

@Component(modules = {
    MainModule.class,
    TestModule.class
})
@Singleton
public interface TestComponent extends MainComponent {

    AuthRepository authRepository();

    UserRepository userRepository();
    javax.inject.Provider<de.uniks.stp25.settletp.controller.auth.RegisterController> registerController();

    TokenProvider tokenProvider();

    AuthService authService();

    UserService userService();

    void inject(LoginControllerTest loginControllerTest);

    void inject(LoginController loginController);


    @Component.Builder
    interface Builder extends MainComponent.Builder {

        @Override
        TestComponent build();
    }
}
