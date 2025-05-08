package de.uniks.stp25.settletp.di.components;

import dagger.Component;
import de.uniks.stp25.settletp.di.modules.ChatWebSocketModule;
import de.uniks.stp25.settletp.network.websocket.ChatMessagesWebSocket;
import de.uniks.stp25.settletp.network.websocket.ChatWebSocketClient;
import de.uniks.stp25.settletp.services.ChatMessageService;

import javax.inject.Singleton;

@Component(modules = ChatWebSocketModule.class)
@Singleton
public interface ChatMessageWSComponent{
    ChatMessagesWebSocket chatMessagesWebSocket();
    ChatMessageService chatMessageService();
    ChatWebSocketClient chatWebSocketClient();
    @Component.Builder
    interface Builder {
        ChatMessageWSComponent build();
    }
}
