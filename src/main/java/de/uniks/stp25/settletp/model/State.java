package de.uniks.stp25.settletp.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record State(
    @JsonProperty("updatedAt")
    String updatedAt,

    @JsonProperty("gameId")
    String gameId,

    @JsonProperty("expectedMoves")
    List<ExpectedMove> expectedMoves,

    @JsonProperty("robber")
    Point3D robber,

    @JsonProperty("winner")
    String winner,

    @JsonProperty("longestRoadHolder")
    String longestRoadHolder
) {

}
