package de.uniks.stp25.settletp.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record User(
    String _id,
    String name,
    String status,
    String createdAt,
    String updatedAt,
    @Nullable String avatar
) {

}
