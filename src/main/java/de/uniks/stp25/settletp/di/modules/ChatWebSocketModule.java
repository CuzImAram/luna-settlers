package de.uniks.stp25.settletp.di.modules;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.network.websocket.ChatMessagesWebSocket;
import de.uniks.stp25.settletp.network.websocket.ChatWebSocketClient;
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
        return "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiI2ODFjNTlhYTc3YWJkZDFlMTI3MDRkMjYiLCJwcmVmZXJyZWRfdXNlcm5hbWUiOiJUZXN0R2FtZTIiLCJpYXQiOjE3NDY3MTcwMTgsImV4cCI6MTc0NjcyMDYxOH0.CYg_r0lhNvj0bHXTK4Ka3fQWzMn3La8O6nwNPjqv-Qk";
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

    @Provides
    @Singleton
    ChatMessageService provideChatMessageService() {
        return new ChatMessageService();
    }
    @Provides
    @Singleton
    ChatWebSocketClient provideWebSocketClient(ChatMessagesWebSocket socket) {
        return new ChatWebSocketClient(socket);
    }
}
