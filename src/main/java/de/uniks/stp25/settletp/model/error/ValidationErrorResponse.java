package de.uniks.stp25.settletp.model.error;

import java.util.List;

public record ValidationErrorResponse(
    int number,
    String error,
    List<String> message
) {

}
