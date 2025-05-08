package de.uniks.stp25.settletp.network.repositories;

import retrofit2.Call;
import retrofit2.http.*;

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
