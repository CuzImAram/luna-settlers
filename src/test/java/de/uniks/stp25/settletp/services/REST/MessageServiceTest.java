package de.uniks.stp25.settletp.services.REST;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.dto.CreateMessageDto;
import de.uniks.stp25.settletp.model.dto.UpdateMessageDto;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MessageServiceTest {

    MessagesRepository repo;
    MessageService service;

    @BeforeEach
    void setUp() {
        repo = mock(MessagesRepository.class);
        service = new MessageService();
        service.messagesRepository = repo;
    }

    @Test
    void getMessages_success() {
        List<Message> messages = List.of(mock(Message.class));
        when(repo.getMessages("ns", "parent")).thenReturn(Observable.just(messages));

        List<Message> result = service.getMessages("ns", "parent").blockingFirst();
        assertEquals(messages, result);
        verify(repo).getMessages("ns", "parent");
    }

    @Test
    void getMessages_error() {
        when(repo.getMessages(anyString(), anyString()))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.getMessages("a", "b").test().assertError(RuntimeException.class);
    }

    @Test
    void createMessage_success() {
        Message message = mock(Message.class);
        when(repo.createMessage(eq("ns"), eq("parent"), any(CreateMessageDto.class)))
            .thenReturn(Observable.just(message));

        Message result = service.createMessage("ns", "parent", "hi").blockingFirst();
        assertEquals(message, result);
        verify(repo).createMessage(eq("ns"), eq("parent"),
            argThat(dto -> dto.body().equals("hi")));
    }

    @Test
    void createMessage_error() {
        when(repo.createMessage(anyString(), anyString(), any(CreateMessageDto.class)))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.createMessage("ns", "parent", "x").test().assertError(RuntimeException.class);
    }

    @Test
    void getMessageById_success() {
        Message message = mock(Message.class);
        when(repo.getMessageById("ns", "parent", "id"))
            .thenReturn(Observable.just(message));

        Message result = service.getMessageById("ns", "parent", "id").blockingFirst();
        assertEquals(message, result);
        verify(repo).getMessageById("ns", "parent", "id");
    }

    @Test
    void getMessageById_error() {
        when(repo.getMessageById(anyString(), anyString(), anyString()))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.getMessageById("a", "b", "c").test().assertError(RuntimeException.class);
    }

    @Test
    void updateMessage_success() {
        Message message = mock(Message.class);
        when(repo.updateMessage(eq("ns"), eq("parent"), eq("id"), any(UpdateMessageDto.class)))
            .thenReturn(Observable.just(message));

        Message result = service.updateMessage("ns", "parent", "id", "new content").blockingFirst();
        assertEquals(message, result);
        verify(repo).updateMessage(eq("ns"), eq("parent"), eq("id"),
            argThat(dto -> dto.body().equals("new content")));
    }

    @Test
    void updateMessage_error() {
        when(repo.updateMessage(anyString(), anyString(), anyString(), any(UpdateMessageDto.class)))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.updateMessage("ns", "parent", "id", "fail").test()
            .assertError(RuntimeException.class);
    }

    @Test
    void deleteMessage_success() {
        Message message = mock(Message.class);
        when(repo.deleteMessage("ns", "parent", "id"))
            .thenReturn(Observable.just(message));

        Message result = service.deleteMessage("ns", "parent", "id").blockingFirst();
        assertEquals(message, result);
        verify(repo).deleteMessage("ns", "parent", "id");
    }

    @Test
    void deleteMessage_error() {
        when(repo.deleteMessage(anyString(), anyString(), anyString()))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.deleteMessage("a", "b", "c").test().assertError(RuntimeException.class);
    }
}