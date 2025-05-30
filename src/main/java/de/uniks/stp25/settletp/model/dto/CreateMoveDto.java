package de.uniks.stp25.settletp.model.dto;

import de.uniks.stp25.settletp.model.Building;

public record CreateMoveDto (
      String action,
      Building building
){
}
