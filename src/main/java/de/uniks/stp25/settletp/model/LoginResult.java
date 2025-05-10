package de.uniks.stp25.settletp.model;

import java.util.List;
import org.jetbrains.annotations.Nullable;

public record LoginResult(
    String createdAt,
    String updatedAt,
    String _id,
    String name,
    String status,
    @Nullable String avatar,
    List<String> friends,
    String accessToken,
    String refreshToken) {

    public User toUser() {
        return new User(_id, name, status, friends, createdAt, updatedAt, avatar);
    }

}
