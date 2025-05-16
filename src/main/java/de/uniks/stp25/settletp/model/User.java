package de.uniks.stp25.settletp.model;

import com.squareup.moshi.Json;
import java.util.List;
import org.jetbrains.annotations.Nullable;

public record User(
    @Json(name = "_id") String id,
    String name,
    String status,
    String createdAt,
    String updatedAt,
    @Nullable String avatar
) {

}
