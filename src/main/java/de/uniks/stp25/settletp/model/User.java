package de.uniks.stp25.settletp.model;

import com.squareup.moshi.Json;
import java.util.List;

public record User(
    @Json(name = "_id") String id,
    String name,
    String status,
    List<String> friends,
    String createdAt,
    String updatedAt,
    //@Nullable String avatar,
    String accessToken,
    String refreshToken

) {

}
