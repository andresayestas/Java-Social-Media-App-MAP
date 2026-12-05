package ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.util.Optional;

/**
 * Utility class for displaying standardized JavaFX alert dialogs.
 */
public final class MessageAlert {

    private MessageAlert() {
    }

    /**
     * Displays an alert dialog of the specified type owned by the given window.
     *
     * @param owner   the parent window of the alert, or null if standalone
     * @param type    the type of alert to display
     * @param header  the header text of the dialog
     * @param text    the detailed body message
     * @param buttons optional custom button types
     * @return an Optional containing the button pressed by the user
     */
    public static Optional<ButtonType> showMessage(Window owner, Alert.AlertType type, String header, String text, ButtonType... buttons) {
        Alert message = new Alert(type, text, buttons);
        message.setHeaderText(header);
        if (owner != null) {
            message.initOwner(owner);
        }
        return message.showAndWait();
    }

    /**
     * Displays an error alert dialog with a specific error message.
     *
     * @param owner the parent window of the alert
     * @param text  the error message to display
     */
    public static void showErrorMessage(Window owner, String text) {
        showMessage(owner, Alert.AlertType.ERROR, "Eroare", text);
    }

    /**
     * Displays an informational alert dialog.
     *
     * @param owner  the parent window of the alert
     * @param header the header text of the dialog
     * @param text   the informational message to display
     */
    public static void showInfoMessage(Window owner, String header, String text) {
        showMessage(owner, Alert.AlertType.INFORMATION, header, text);
    }

    /**
     * Displays a confirmation dialog with Yes and No buttons.
     *
     * @param owner  the parent window of the alert
     * @param header the header text of the dialog
     * @param text   the confirmation question to display
     * @return true if the user clicked Yes, false otherwise
     */
    public static boolean showConfirmMessage(Window owner, String header, String text) {
        return showMessage(owner, Alert.AlertType.CONFIRMATION, header, text, ButtonType.YES, ButtonType.NO)
                .orElse(ButtonType.NO) == ButtonType.YES;
    }
}