package de.uniks.stp25.settletp.di.modules;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Singleton;

@Module
public class WebSocketModule {

    @Provides
    @Singleton
    public WebSocketBus provideWebSocketBus(WebSocketClient webSocketClient, Subscriber subscriber) {
        return new WebSocketBus(webSocketClient, subscriber);
    }
}
