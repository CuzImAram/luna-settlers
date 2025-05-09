package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.dto.CreateGroupDto;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import retrofit2.Call;

import javax.inject.Inject;
import java.util.List;

public class GroupsService {
    GroupsRepository groupsRepository;

    @Inject
    public GroupsService(GroupsRepository groupsRepository) {
        this.groupsRepository = groupsRepository;
    }
    public void createGroup(String groupName, List<String> memberIds) {
        CreateGroupDto createGroupDto = new CreateGroupDto(groupName, memberIds);
        Call<Group> groupCall = groupsRepository.createGroup(createGroupDto);



    }
}
