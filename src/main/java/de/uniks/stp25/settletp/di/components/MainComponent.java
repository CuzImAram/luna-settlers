package de.uniks.stp25.settletp.di.components;

import dagger.Component;
import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.di.modules.MainModule;
import de.uniks.stp25.settletp.routing.Routing;

@Component(modules = {MainModule.class})
public interface MainComponent {

  Routing routing();

  void inject(App app);

  void inject(Routing routing);
}
