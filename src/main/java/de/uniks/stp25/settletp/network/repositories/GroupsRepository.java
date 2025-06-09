package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.dto.CreateGroupDto;
import de.uniks.stp25.settletp.model.dto.UpdateGroupDto;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface GroupsRepository {

    @GET("groups")
    Observable<List<Group>> getGroups();

    @POST("groups")
    Observable<Group> createGroup(@Body CreateGroupDto createGroupDto);

    @GET("groups/{id}")
    Observable<Group> getGroupById(@Path("id") String groupId);

    @PATCH("groups/{id}")
    Observable<Group> updateGroup(@Path("id") String groupId, @Body UpdateGroupDto updateGroupDto);

    @DELETE("groups/{id}")
    Observable<Group> deleteGroup(@Path("id") String groupId);

}
