package de.uniks.stp25.settletp.services.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.dto.CreateGroupDto;
import de.uniks.stp25.settletp.model.dto.UpdateGroupDto;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GroupsServiceTest {

    GroupsRepository repo;
    GroupsService service;

    @BeforeEach
    void setUp() {
        repo = mock(GroupsRepository.class);
        service = new GroupsService();
        service.groupsRepository = repo;
    }

    @Test
    void createGroup_success() {
        Group group = mock(Group.class);
        String name = "TestGroup";
        List<String> members = List.of("1", "2");
        when(repo.createGroup(any(CreateGroupDto.class))).thenReturn(Observable.just(group));

        Group result = service.createGroup(name, members).blockingFirst();
        assertEquals(group, result);

        verify(repo).createGroup(
            argThat(dto -> dto.name().equals(name) && dto.members().equals(members)));
    }

    @Test
    void createGroup_error() {
        when(repo.createGroup(any(CreateGroupDto.class)))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.createGroup("name", List.of()).test().assertError(RuntimeException.class);
    }

    @Test
    void getGroups_success() {
        List<Group> groups = List.of(mock(Group.class));
        when(repo.getGroups()).thenReturn(Observable.just(groups));

        List<Group> result = service.getGroups().blockingFirst();
        assertEquals(groups, result);
        verify(repo).getGroups();
    }

    @Test
    void getGroups_error() {
        when(repo.getGroups()).thenReturn(Observable.error(new RuntimeException("fail")));
        service.getGroups().test().assertError(RuntimeException.class);
    }

    @Test
    void getGroup_success() {
        String groupId = "id";
        Group group = mock(Group.class);
        when(repo.getGroupById(groupId)).thenReturn(Observable.just(group));

        Group result = service.getGroup(groupId).blockingFirst();
        assertEquals(group, result);
        verify(repo).getGroupById(groupId);
    }

    @Test
    void getGroup_error() {
        when(repo.getGroupById(anyString())).thenReturn(
            Observable.error(new RuntimeException("fail")));
        service.getGroup("id").test().assertError(RuntimeException.class);
    }

    @Test
    void updateGroup_success() {
        String groupId = "id";
        String name = "n";
        List<String> members = List.of("1", "2");
        Group group = mock(Group.class);

        when(repo.updateGroup(eq(groupId), any(UpdateGroupDto.class))).thenReturn(
            Observable.just(group));

        Group result = service.updateGroup(groupId, name, members).blockingFirst();
        assertEquals(group, result);

        verify(repo).updateGroup(eq(groupId),
            argThat(dto -> dto.name().equals(name) && dto.members().equals(members)));
    }

    @Test
    void updateGroup_error() {
        when(repo.updateGroup(anyString(), any(UpdateGroupDto.class)))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.updateGroup("id", "n", List.of()).test().assertError(RuntimeException.class);
    }

    @Test
    void deleteGroup_success() {
        String id = "id";
        Group group = mock(Group.class);
        when(repo.deleteGroup(id)).thenReturn(Observable.just(group));

        Group result = service.deleteGroup(id).blockingFirst();
        assertEquals(group, result);
        verify(repo).deleteGroup(id);
    }

    @Test
    void deleteGroup_error() {
        when(repo.deleteGroup(anyString()))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.deleteGroup("id").test().assertError(RuntimeException.class);
    }
}