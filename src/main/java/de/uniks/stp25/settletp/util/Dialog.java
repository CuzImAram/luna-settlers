package de.uniks.stp25.settletp.util;

import com.google.gson.Gson;
import de.uniks.stp25.settletp.model.error.ErrorResponse;
import de.uniks.stp25.settletp.model.error.ValidationErrorResponse;
import java.io.IOException;
import java.util.Objects;
import javafx.scene.control.Alert;
import retrofit2.HttpException;

public class Dialog {

    public static void error(Throwable exception, String dialogHeader) {
        if (exception instanceof HttpException httpError) {
            String message;
            String json;
            try {
                json = Objects.requireNonNull(
                    Objects.requireNonNull(httpError.response()).errorBody()).string();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

            try {
                ErrorResponse response = new Gson().fromJson(json, ErrorResponse.class);
                message = response.message();
            } catch (Exception e) {
                try {
                    ValidationErrorResponse response = new Gson().fromJson(json,
                        ValidationErrorResponse.class);
                    message = String.join("\n", response.message());
                } catch (Exception e2) {
                    throw new RuntimeException(e2);
                }
            }
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(dialogHeader);
            alert.setContentText(message);
            alert.show();
        }
    }

}
