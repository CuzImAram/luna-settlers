package de.uniks.stp25.settletp.mocking;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.dto.CreateMessageDto;
import de.uniks.stp25.settletp.model.dto.UpdateMessageDto;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestMessagesRepository implements MessagesRepository {

    @Override
    public Observable<List<Message>> getMessages(String namespace, String parent) {
        return null;
    }

    @Override
    public Observable<Message> createMessage(String namespace, String parent,
        CreateMessageDto createMessageDto) {
        return null;
    }

    @Override
    public Observable<Message> getMessageById(String namespace, String parent, String id) {
        return null;
    }

    @Override
    public Observable<Message> updateMessage(String namespace, String parent, String id,
        UpdateMessageDto updateMessageDto) {
        return null;
    }

    @Override
    public Observable<Message> deleteMessage(String namespace, String parent, String id) {
        return null;
    }
}
