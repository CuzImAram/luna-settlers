package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.*;
import static de.uniks.stp25.settletp.mocking.MockingUtil.*;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.dto.*;
import de.uniks.stp25.settletp.network.repositories.*;
import io.reactivex.rxjava3.core.*;
import io.reactivex.rxjava3.core.Observable;
import java.util.*;

public class TestMessagesRepository implements MessagesRepository {

    @Override
    public Observable<List<Message>> getMessages(String namespace, String parent) {
        if (namespace.equals("games") && parent.equals(GAME_1._id())) {
            return success(List.of(GAME_MESSAGE_1, GAME_MESSAGE_2));
        }
        if (namespace.equals("groups") && parent.equals(GROUP_1._id())) {
            return success(List.of(MESSAGE_1, MESSAGE_2));
        }
        return success(Collections.emptyList());
    }

    @Override
    public Observable<Message> createMessage(String namespace, String parent,
        CreateMessageDto createMessageDto) {
        Message m4 = new Message("2021-01-01T12:03:00Z", "2021-01-01T12:03:00Z", "m4",
            OWN_USER._id(),
            createMessageDto.body());
        if (namespace.equals("games") && parent.equals(GAME_1._id())) {
            return success(
                m4);
        }
        if (namespace.equals("groups") && parent.equals(GROUP_1._id())) {
            return success(
                m4);
        }
        return Observable.never();
    }

    @Override
    public Observable<Message> getMessageById(String namespace, String parent, String id) {
        return Observable.never();
    }

    @Override
    public Observable<Message> updateMessage(String namespace, String parent, String id,
        UpdateMessageDto updateMessageDto) {
        return Observable.never();
    }

    @Override
    public Observable<Message> deleteMessage(String namespace, String parent, String id) {
        return Observable.never();
    }
}
