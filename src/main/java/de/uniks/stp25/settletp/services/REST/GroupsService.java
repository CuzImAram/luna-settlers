package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.dto.CreateGroupDto;
import de.uniks.stp25.settletp.model.dto.UpdateGroupDto;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import io.reactivex.rxjava3.core.Observable;

import javax.inject.Inject;
import java.util.List;

public class GroupsService {
    GroupsRepository groupsRepository;

    @Inject
    public GroupsService(GroupsRepository groupsRepository) {
        this.groupsRepository = groupsRepository;
    }
   public Observable<Group> createGroup(String name, List<String> members) {
        CreateGroupDto createGroupDto = new CreateGroupDto(name, members);
        return this.groupsRepository.createGroup(createGroupDto);
   }
   public Observable<List<Group>> getGroups() {
        return this.groupsRepository.getGroups();
   }
   public Observable<Group> getGroup(String groupId) {
        return this.groupsRepository.getGroupById(groupId);
   }
    public Observable<Group> updateGroup(String groupId, String name, List<String> members) {
          return this.groupsRepository.updateGroup(groupId, new UpdateGroupDto(name, members));
    }
    public Observable<Group> deleteGroup(String groupId) {
        return this.groupsRepository.deleteGroup(groupId);
    }
}
