package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_1;
import static de.uniks.stp25.settletp.controller.TestConstants.GAME_MESSAGE_1;
import static de.uniks.stp25.settletp.controller.TestConstants.GAME_MESSAGE_2;
import static de.uniks.stp25.settletp.controller.TestConstants.GROUP_1;
import static de.uniks.stp25.settletp.controller.TestConstants.MESSAGE_1;
import static de.uniks.stp25.settletp.controller.TestConstants.MESSAGE_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.dto.CreateMessageDto;
import de.uniks.stp25.settletp.model.dto.UpdateMessageDto;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.Collections;
import java.util.List;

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
        if (namespace.equals("games") && parent.equals(GAME_1._id())) {
            return success(
                new Message("2021-01-01T12:03:00Z", "2021-01-01T12:03:00Z", "m4", OWN_USER._id(),
                    createMessageDto.body()));
        }
        if (namespace.equals("groups") && parent.equals(GROUP_1._id())) {
            return success(
                new Message("2021-01-01T12:03:00Z", "2021-01-01T12:03:00Z", "m4", OWN_USER._id(),
                    createMessageDto.body()));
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
