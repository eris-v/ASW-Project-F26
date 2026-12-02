import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class WelcomeController {

    @FXML
    private void handleLogin(ActionEvent event) throws IOException {
        switchScene(event, "/login.fxml", "Login");
    }

    @FXML
    private void handleRegister(ActionEvent event) throws IOException {
        switchScene(event, "/reg.fxml", "Register");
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
