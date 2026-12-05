package ui;

import domain.User;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import repository.RepositoryException;
import service.UserService;
import validators.ValidationException;

/**
 * Controller for the modal dialog used to add a new user or edit an existing one.
 */
public class EditUserController {

    @FXML
    private Label titleLabel;

    @FXML
    private TextField firstNameField;

    @FXML
    private TextField lastNameField;

    private UserService userService;
    private Stage dialogStage;
    private User currentUser;

    /**
     * Injects the required service, dialog stage, and optional user to edit.
     *
     * @param userService the user business service
     * @param dialogStage the modal stage hosting this view
     * @param user        the user to edit, or {@code null} when creating a new user
     */
    public void setService(UserService userService, Stage dialogStage, User user) {
        this.userService = userService;
        this.dialogStage = dialogStage;
        this.currentUser = user;

        if (user != null) {
            titleLabel.setText("Editeaza utilizator (ID: " + user.getId() + ")");
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
        } else {
            titleLabel.setText("Adauga utilizator nou");
        }
    }

    /**
     * Validates input fields and persists the new or updated user through {@link UserService}.
     */
    @FXML
    private void handleSave() {
        String firstName = firstNameField.getText() != null ? firstNameField.getText().trim() : "";
        String lastName = lastNameField.getText() != null ? lastNameField.getText().trim() : "";

        try {
            if (currentUser == null) {
                userService.addUser(firstName, lastName);
            } else {
                userService.updateUser(currentUser.getId(), firstName, lastName);
            }
            dialogStage.close();
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Closes the dialog without saving changes.
     */
    @FXML
    private void handleCancel() {
        dialogStage.close();
    }
}