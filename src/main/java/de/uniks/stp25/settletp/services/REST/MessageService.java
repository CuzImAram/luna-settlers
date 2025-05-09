package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.dto.CreateMessageDto;
import de.uniks.stp25.settletp.model.dto.UpdateMessageDto;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import io.reactivex.rxjava3.core.Observable;

import javax.inject.Inject;
import java.util.List;

public class MessageService {

    MessagesRepository messagesRepository;

    @Inject
    public MessageService(MessagesRepository messagesRepository) {
        this.messagesRepository = messagesRepository;
    }

    public Observable<List<Message>> getMessages(String namespace, String parent) {
        return this.messagesRepository.getMessages(namespace, parent);
    }
    public Observable<Message> createMessage(String namespace, String parent, String content) {
        return this.messagesRepository.createMessage(namespace, parent, new CreateMessageDto(content));
    }
    public Observable<Message> getMessageById(String namespace, String parent, String id) {
        return this.messagesRepository.getMessageById(namespace, parent, id);
    }
    public Observable<Message> updateMessage(String namespace, String parent, String id, String content) {
        return this.messagesRepository.updateMessage(namespace, parent, id, new UpdateMessageDto(content));
    }
    public Observable<Message> deleteMessage(String namespace, String parent, String id) {
        return this.messagesRepository.deleteMessage(namespace, parent, id);
    }
}
