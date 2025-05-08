package de.uniks.stp25.settletp.model.error;

public record ErrorResponse(
    int statusCode,
    String error,
    String message
) {

}
