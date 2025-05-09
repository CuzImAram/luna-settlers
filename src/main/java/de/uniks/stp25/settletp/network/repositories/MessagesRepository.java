package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.dto.CreateMessageDto;
import de.uniks.stp25.settletp.model.dto.UpdateMessageDto;
import retrofit2.Call;
import retrofit2.http.*;

import java.util.List;

public interface MessagesRepository {
    @GET("/{namespace}/{parent}/messages")
    Call<List<Message>> getMessages(@Path("namespace") String namespace, @Path("parent") String parent);

    @POST("/{namespace}/{parent}/messages")
    Call<Message> createMessage(@Path("namespace") String namespace, @Path("parent") String parent, @Body CreateMessageDto createMessageDto);

    @GET("/{namespace}/{parent}/messages/{id}")
    Call<Message> getMessageById(@Path("namespace") String namespace, @Path("parent") String parent, @Path("id") String id);

    @PATCH("/{namespace}/{parent}/messages/{id}")
    Call<Message> updateMessage(@Path("namespace") String namespace, @Path("parent") String parent, @Path("id") String id, @Body UpdateMessageDto updateMessageDto);

    @DELETE("/{namespace}/{parent}/messages/{id}")
    Call<Message> deleteMessage(@Path("namespace") String namespace, @Path("parent") String parent, @Path("id") String id);

}
