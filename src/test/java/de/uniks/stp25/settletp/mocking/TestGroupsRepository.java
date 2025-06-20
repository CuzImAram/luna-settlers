package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.GROUP_1;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.dto.CreateGroupDto;
import de.uniks.stp25.settletp.model.dto.UpdateGroupDto;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestGroupsRepository implements GroupsRepository {

    @Override
    public Observable<List<Group>> getGroups() {
        return success(List.of(GROUP_1));
    }

    @Override
    public Observable<Group> createGroup(CreateGroupDto createGroupDto) {
        return null;
    }

    @Override
    public Observable<Group> getGroupById(String groupId) {
        return null;
    }

    @Override
    public Observable<Group> updateGroup(String groupId, UpdateGroupDto updateGroupDto) {
        return null;
    }

    @Override
    public Observable<Group> deleteGroup(String groupId) {
        return null;
    }
}
