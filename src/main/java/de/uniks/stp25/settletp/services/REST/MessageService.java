package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.dto.CreateMessageDto;
import de.uniks.stp25.settletp.model.dto.UpdateMessageDto;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javax.inject.Inject;

/**
 * MessageService is a service class that provides methods to interact with the MessagesRepository.
 * It allows for creating, retrieving, updating, and deleting messages.
 */
public class MessageService {

    MessagesRepository messagesRepository;

    /**
     * Constructor for MessageService.
     *
     * @param messagesRepository The MessagesRepository instance to be used for message operations.
     */
    @Inject
    public MessageService(MessagesRepository messagesRepository) {
        this.messagesRepository = messagesRepository;
    }

    /**
     * Retrieves a list of messages for a given namespace and parent.
     *
     * @param namespace The namespace to filter messages.
     * @param parent    The parent identifier to filter messages.
     * @return An Observable that emits a list of messages.
     */
    public Observable<List<Message>> getMessages(String namespace, String parent) {
        return this.messagesRepository.getMessages(namespace, parent);
    }

    /**
     * Creates a new message with the given content for a specified namespace and parent.
     *
     * @param namespace The namespace to filter messages.
     * @param parent    The parent identifier to filter messages.
     * @param content   The content of the message to be created.
     * @return An Observable that emits the created message.
     */
    public Observable<Message> createMessage(String namespace, String parent, String content) {
        return this.messagesRepository.createMessage(namespace, parent,
            new CreateMessageDto(content));
    }

    /**
     * Retrieves a message by its ID for a specified namespace and parent.
     *
     * @param namespace The namespace to filter messages.
     * @param parent    The parent identifier to filter messages.
     * @param id        The ID of the message to be retrieved.
     * @return An Observable that emits the retrieved message.
     */
    public Observable<Message> getMessageById(String namespace, String parent, String id) {
        return this.messagesRepository.getMessageById(namespace, parent, id);
    }

    /**
     * Updates a message with the given ID for a specified namespace and parent.
     *
     * @param namespace The namespace to filter messages.
     * @param parent    The parent identifier to filter messages.
     * @param id        The ID of the message to be updated.
     * @param content   The new content of the message.
     * @return An Observable that emits the updated message.
     */
    public Observable<Message> updateMessage(String namespace, String parent, String id,
        String content) {
        return this.messagesRepository.updateMessage(namespace, parent, id,
            new UpdateMessageDto(content));
    }

    /**
     * Deletes a message with the given ID for a specified namespace and parent.
     *
     * @param namespace The namespace to filter messages.
     * @param parent    The parent identifier to filter messages.
     * @param id        The ID of the message to be deleted.
     * @return An Observable that emits the deleted message.
     */
    public Observable<Message> deleteMessage(String namespace, String parent, String id) {
        return this.messagesRepository.deleteMessage(namespace, parent, id);
    }
}
