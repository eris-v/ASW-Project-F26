import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.time.LocalDate;

public class Launcher extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        seedSampleUsers();

        Parent root = FXMLLoader.load(getClass().getResource("/welcome.fxml"));
        primaryStage.setTitle("Welcome - E-Library");
        primaryStage.setScene(new Scene(root));
        primaryStage.show();
    }

    private void seedSampleUsers() {
        Database db = Database.getInstance();
        if (!db.getUsers().isEmpty()) {
            return;
        }

        db.addUser(new Admin(
                db.getNextUserId(), "Sara Admin", "sara@aswlibrary.org", "admin123", "sara_admin",
                LocalDate.of(1990, 5, 12), true, AdminRole.SUPER_ADMIN,
                new String[]{"MANAGE_USERS", "MANAGE_CATALOG"}, "Operations"
        ));
        db.addUser(new Publisher(
                db.getNextUserId(), "Omar Publisher", "omar@techpress.com", "pub123", "techpress",
                LocalDate.of(1985, 3, 20), true, "TechPress Media", "LIC-2026-001", 2.5
        ));
        db.addUser(new Member(
                db.getNextUserId(), "Ali Hassan", "ali@mail.com", "pass123", "ali_h",
                LocalDate.of(2002, 8, 15), true, new Free()
        ));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
