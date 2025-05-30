package de.uniks.stp25.settletp.model;

import java.util.List;

public record State (
        String updatedAt,
        String gameID,
        List<ExpectedMove> expectedMoves
)
{
}
