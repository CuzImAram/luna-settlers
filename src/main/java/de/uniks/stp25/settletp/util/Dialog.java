package de.uniks.stp25.settletp.util;

import com.google.gson.Gson;
import de.uniks.stp25.settletp.model.error.ErrorResponse;
import de.uniks.stp25.settletp.model.error.ValidationErrorResponse;

import java.io.IOException;
import java.util.Objects;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.StageStyle;
import retrofit2.HttpException;

/**
 * Utility class for displaying error dialogs.
 */
public class Dialog {

    /**
     * Displays an error dialog with the given exception and header.
     *
     * @param exception    The exception to display.
     * @param dialogHeader The header of the dialog.
     */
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
            Alert alert = styleAlert(new Alert(Alert.AlertType.ERROR));
            alert.setTitle("Error");
            alert.setHeaderText(dialogHeader);
            alert.setContentText(message);
            alert.show();
        }
    }

    public static void showErrorAlert(String errorTitle, String errorMessage) {
        Alert alert = styleAlert(new Alert(Alert.AlertType.ERROR));
        alert.setTitle("Error");
        alert.setHeaderText(errorTitle);
        alert.setContentText(errorMessage);
        alert.show();
    }

    /**
     * Applies dark-pane styling to the given alert using general.css.
     */
    public static Alert styleAlert(Alert alert) {
        alert.initStyle(StageStyle.UNDECORATED);
        DialogPane pane = alert.getDialogPane();
        Button okButton = (Button) pane.lookupButton(ButtonType.OK);
        pane.getStylesheets().add(
                Objects.requireNonNull(Dialog.class.getResource(
                        "/de/uniks/stp25/settletp/style/general.css"
                )).toExternalForm()
        );
        pane.getStyleClass().add("dialog-pane");
        pane.getStyleClass().add("message-bar");
        okButton.getStyleClass().add("auth-button");
        alert.setGraphic(null);
        return alert;
    }

}
