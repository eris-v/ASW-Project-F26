import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class LoginController {

    private static User currentUser;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    public static User getCurrentUser() {
        return currentUser;
    }

    @FXML
    private void handleLogin(ActionEvent event) throws IOException {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter username and password.");
            return;
        }

        User user = Database.getInstance().findUserByUsername(username);
        if (user == null) {
            errorLabel.setText("Invalid username or password.");
            return;
        }
        if (!user.isActive()) {
            errorLabel.setText("This account is inactive.");
            return;
        }
        if (!user.login(username, password)) {
            errorLabel.setText("Invalid username or password.");
            return;
        }

        currentUser = user;

        if (user instanceof Admin) {
            switchScene(event, "/admin.fxml", "Admin Dashboard");
        } else if (user instanceof Publisher) {
            switchScene(event, "/publisher.fxml", "Publisher Dashboard");
        } else if (user instanceof Member) {
            switchScene(event, "/member.fxml", "Member Dashboard");
        } else {
            errorLabel.setText("Unknown user type.");
        }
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
