package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.dto.CreateGroupDto;
import de.uniks.stp25.settletp.model.dto.UpdateGroupDto;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javax.inject.Inject;

/**
 * Service class for managing groups. This class provides methods to create, retrieve, update, and
 * delete groups.
 */
public class GroupsService {

    GroupsRepository groupsRepository;

    /**
     * Constructor for GroupsService.
     *
     * @param groupsRepository The repository to interact with group data.
     */
    @Inject
    public GroupsService(GroupsRepository groupsRepository) {
        this.groupsRepository = groupsRepository;
    }

    /**
     * Creates a new group with the specified name and members.
     *
     * @param name    The name of the group.
     * @param members The list of members in the group.
     * @return An Observable emitting the created group.
     */
    public Observable<Group> createGroup(String name, List<String> members) {
        CreateGroupDto createGroupDto = new CreateGroupDto(name, members);
        return this.groupsRepository.createGroup(createGroupDto);
    }

    /**
     * Retrieves a list of all groups.
     *
     * @return An Observable emitting a list of groups.
     */
    public Observable<List<Group>> getGroups() {
        return this.groupsRepository.getGroups();
    }

    /**
     * Retrieves a group by its ID.
     *
     * @param groupId The ID of the group to retrieve.
     * @return An Observable emitting the group with the specified ID.
     */
    public Observable<Group> getGroup(String groupId) {
        return this.groupsRepository.getGroupById(groupId);
    }

    /**
     * Updates an existing group with the specified ID, name, and members.
     *
     * @param groupId The ID of the group to update.
     * @param name    The new name of the group.
     * @param members The new list of members in the group.
     * @return An Observable emitting the updated group.
     */
    public Observable<Group> updateGroup(String groupId, String name, List<String> members) {
        return this.groupsRepository.updateGroup(groupId, new UpdateGroupDto(name, members));
    }

    /**
     * Deletes a group with the specified ID.
     *
     * @param groupId The ID of the group to delete.
     * @return An Observable emitting the deleted group.
     */
    public Observable<Group> deleteGroup(String groupId) {
        return this.groupsRepository.deleteGroup(groupId);
    }
}
