package de.uniks.stp25.settletp.di.modules;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.network.websocket.ChatMessagesWebSocket;
import de.uniks.stp25.settletp.services.ChatMessageService;

import javax.inject.Named;
import javax.inject.Singleton;

@Module
public class ChatWebSocketModule {

    @Provides
    @Named("wsUri")
    String provideUri() {
        return "wss://pioneers.uniks.de/ws/v1/events";
    }

    @Provides
    @Named("jwt")
    String provideJwt() {
        // Hier ggf. dynamisch setzen
        return "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiI2ODFjNTlhYTc3YWJkZDFlMTI3MDRkMjYiLCJwcmVmZXJyZWRfdXNlcm5hbWUiOiJUZXN0R2FtZTIiLCJpYXQiOjE3NDY3MTI5MTIsImV4cCI6MTc0NjcxNjUxMn0.CfjhpoIy7ZgCi6mHhWlFHdnm84_QLzFvKRSsHqu5ghs";
    }

    @Provides
    @Singleton
    ChatMessagesWebSocket provideChatMessagesWebSocket(
            @Named("wsUri") String uri,
            @Named("jwt") String jwt) {
        ChatMessagesWebSocket webSocket = new ChatMessagesWebSocket(uri, jwt);
        webSocket.connect();
        return webSocket;
    }
}
