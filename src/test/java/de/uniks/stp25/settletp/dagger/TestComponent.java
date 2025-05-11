package de.uniks.stp25.settletp.dagger;


import dagger.Component;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.di.modules.MainModule;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import javax.inject.Singleton;

@Component(modules = {
    MainModule.class,
    TestModule.class
})
@Singleton
public interface TestComponent extends MainComponent {

    AuthRepository authRepository();

    UserRepository userRepository();

    TokenProvider tokenProvider();

    @Component.Builder
    interface Builder extends MainComponent.Builder {

        /**
         * BindsInstance aus MainComponent.Builder
         */

        @Override
        TestComponent build();
    }
}
