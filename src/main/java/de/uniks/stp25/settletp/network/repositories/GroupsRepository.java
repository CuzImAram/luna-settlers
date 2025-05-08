package de.uniks.stp25.settletp.network.repositories;

import retrofit2.Call;
import retrofit2.http.*;

public interface GroupsRepository {
    @GET("/groups")
    Call<List<Group>> getGroups();

    @POST("/groups")
    Call<Group> createGroup(CreateGroupDto createGroupDto);

    @GET("/groups/{id}")
    Call<Group> getGroupById(@Path("id") String groupId);

    @PATCH("/groups/{id}")
    Call<Group> updateGroup(@Path("id") String groupId, @Body UpdateGroupDto updateGroupDto);

    @DELETE("/groups/{id}")
    Call<Group> deleteGroup(@Path("id") String groupId);

}
