package de.uniks.stp25.settletp.model;

import java.util.List;

public record Group(
    String createdAt,
    String updatedAt,
    String _id,
    String name,
    List<String> members
) {

}
