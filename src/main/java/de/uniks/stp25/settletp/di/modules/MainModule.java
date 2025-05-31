package de.uniks.stp25.settletp.di.modules;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.routing.Routes;
import io.reactivex.rxjava3.core.Scheduler;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;

@Module
public class MainModule {

    Routes routes;

    @Provides
    FulibFxApp app(App app) {
        return app;
    }

    @SuppressWarnings("SameReturnValue") // no other value is needed
    @Provides
    @Singleton
    Scheduler fx_scheduler() {
        return FulibFxApp.FX_SCHEDULER;
    }


}
