import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;

public class RegisterController {

    @FXML
    private TextField nameField;

    @FXML
    private TextField emailField;

    @FXML
    private DatePicker dobPicker;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label statusLabel;

    @FXML
    private void handleRegister(ActionEvent event) throws IOException {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        LocalDate birthDate = dobPicker.getValue();
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (name.isEmpty() || email.isEmpty() || birthDate == null || username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please fill in all fields.");
            return;
        }

        Database db = Database.getInstance();
        if (db.findUserByUsername(username) != null) {
            statusLabel.setText("Username is already taken.");
            return;
        }
        if (db.findUserByEmail(email) != null) {
            statusLabel.setText("Email is already registered.");
            return;
        }

        Member newMember = new Member(
                db.getNextUserId(),
                name,
                email,
                password,
                username,
                birthDate,
                true,
                new Free()
        );

        if (!db.addUser(newMember)) {
            statusLabel.setText("Registration failed. Please try again.");
            return;
        }

        switchScene(event, "/login.fxml", "Login");
    }

    @FXML
    private void handleBack(ActionEvent event) throws IOException {
        switchScene(event, "/welcome.fxml", "Welcome");
    }

    private void switchScene(ActionEvent event, String fxmlPath, String title) throws IOException {
        URL resource = getClass().getResource(fxmlPath);
        if (resource == null) {
            throw new IOException("Could not find FXML file: " + fxmlPath);
        }
        Parent root = FXMLLoader.load(resource);
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setTitle(title);
        stage.setScene(new Scene(root));
        stage.show();
    }
}
