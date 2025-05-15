package de.uniks.stp25.settletp.model;

import java.util.List;
import org.jetbrains.annotations.Nullable;

public record User(
    String _id,
    String name,
    String status,
    List<String> friends,
    String createdAt,
    String updatedAt,
    @Nullable String avatar
) {

}
