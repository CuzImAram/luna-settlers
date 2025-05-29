package de.uniks.stp25.settletp.di.components;

import dagger.BindsInstance;
import dagger.Component;
import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.di.modules.MainModule;
import de.uniks.stp25.settletp.di.modules.RESTModule;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.routing.Routes;
import javax.inject.Singleton;

@Component(modules = {MainModule.class, RESTModule.class})
@Singleton
public interface MainComponent {

    void inject(App app);

    Routes routing();

    TokenProvider tokenProvider();

    @Component.Builder
    interface Builder {

        @BindsInstance
        Builder mainApp(App app);

        MainComponent build();
    }
}
