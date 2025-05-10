package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.dto.CreateMessageDto;
import de.uniks.stp25.settletp.model.dto.UpdateMessageDto;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface MessagesRepository {

    @GET("/{namespace}/{parent}/messages")
    Observable<List<Message>> getMessages(@Path("namespace") String namespace,
        @Path("parent") String parent);

    @POST("/{namespace}/{parent}/messages")
    Observable<Message> createMessage(@Path("namespace") String namespace,
        @Path("parent") String parent, @Body CreateMessageDto createMessageDto);

    @GET("/{namespace}/{parent}/messages/{id}")
    Observable<Message> getMessageById(@Path("namespace") String namespace,
        @Path("parent") String parent, @Path("id") String id);

    @PATCH("/{namespace}/{parent}/messages/{id}")
    Observable<Message> updateMessage(@Path("namespace") String namespace,
        @Path("parent") String parent, @Path("id") String id,
        @Body UpdateMessageDto updateMessageDto);

    @DELETE("/{namespace}/{parent}/messages/{id}")
    Observable<Message> deleteMessage(@Path("namespace") String namespace,
        @Path("parent") String parent, @Path("id") String id);

}
