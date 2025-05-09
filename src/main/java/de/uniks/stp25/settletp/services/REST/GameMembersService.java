package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.CreateMemberDto;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import retrofit2.Call;

import javax.inject.Inject;
import java.util.List;

public class GameMembersService {

    GameMembersRepository gameMembersRepository;

    @Inject
    public GameMembersService(GameMembersRepository gameMembersRepository) {
        // Constructor for Dagger injection
        this.gameMembersRepository = gameMembersRepository;
    }

    public void getGameMembers(String gameId) {
        Call<List<Member>> memberListCall = gameMembersRepository.getGameMembers(gameId);
        memberListCall.enqueue(new retrofit2.Callback<List<Member>>() {
            @Override
            public void onResponse(Call<List<Member>> call, retrofit2.Response<List<Member>> response) {
                if (response.isSuccessful()) {
                    List<Member> members = response.body();
                    // Handle the list of members
                } else {
                    // Handle the error
                }
            }

            @Override
            public void onFailure(Call<List<Member>> call, Throwable t) {
                // Handle the failure
            }
        });
    }

    public void createGameMember(String gameId, CreateMemberDto createMemberDto) {
        Call<Member> createMemberCall = gameMembersRepository.createGameMember(gameId, createMemberDto);
        enqueCall(createMemberCall);
    }
    public void getGameMemberById(String gameId, String userId) {
        Call<Member> memberCall = gameMembersRepository.getGameMemberById(gameId, userId);
        enqueCall(memberCall);
    }
    public void updateGameMember(String gameId, String userId, UpdateMemberDto updateMemberDto) {
        Call<Member> updateMemberCall = gameMembersRepository.updateGameMember(gameId, userId, updateMemberDto);
        enqueCall(updateMemberCall);
    }
    public void deleteGameMember(String gameId, String userId) {
        Call<Member> deleteMemberCall = gameMembersRepository.deleteGameMember(gameId, userId);
        enqueCall(deleteMemberCall);
    }

    private void enqueCall(Call<Member> memberCall) {
        memberCall.enqueue(new retrofit2.Callback<Member>() {
            @Override
            public void onResponse(Call<Member> call, retrofit2.Response<Member> response) {
                if (response.isSuccessful()) {
                    Member updatedMember = response.body();
                    // Handle the updated member
                } else {
                    // Handle the error
                }
            }

            @Override
            public void onFailure(Call<Member> call, Throwable t) {
                // Handle the failure
            }
        });
    }


}
