package de.uniks.stp25.settletp.model;

/**
 * Represents a player (user) participating in a game lobby.
 * <p>
 * Two Member instances are considered equal if they originate from the same game and represent the
 * same user – their current <code>ready</code> status is explicitly ignored.  Dadurch können UI
 * Listen die gleiche logische Entität auch nach einer Ready-/Unready-Änderung wiedererkennen und
 * ihre Komponenten wiederverwenden, anstatt eine alte Zeile zu entfernen und eine neue
 * hin­zu­fügen.
 */
public record Member(
    String createdAt,
    String updatedAt,
    String gameId,
    String userId,
    boolean ready,
    String color,
    boolean spectator
) {

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Member other)) {
            return false;
        }
        // same logical player in the same game; ignore the ready flag and timestamps
        return java.util.Objects.equals(this.gameId, other.gameId)
            && java.util.Objects.equals(this.userId, other.userId);
    }

    @Override
    public int hashCode() {
        int result = 17;
        result = 31 * result + (gameId == null ? 0 : gameId.hashCode());
        result = 31 * result + (userId == null ? 0 : userId.hashCode());
        return result;
    }
}
