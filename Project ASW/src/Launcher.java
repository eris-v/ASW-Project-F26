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
                new String[]{"MANAGE_USERS", "MANAGE_CATALOG", "APPROVE_PUBLISHERS", "MANAGE_PERMISSIONS", "VIEW_REPORTS"}, "Operations"
        ));
        db.addUser(new Admin(
                db.getNextUserId(), "Karim Moderator", "karim@aswlibrary.org", "mod123", "karim_mod",
                LocalDate.of(1993, 9, 8), true, AdminRole.CATALOG_MANAGER,
                new String[]{"MANAGE_CATALOG"}, "Catalog"
        ));
        Publisher publisher = new Publisher(
                db.getNextUserId(), "Omar Publisher", "omar@techpress.com", "pub123", "techpress",
                LocalDate.of(1985, 3, 20), true, "TechPress Media", "LIC-2026-001", 2.5
        );
        db.addUser(publisher);
        db.addUser(new Publisher(
                db.getNextUserId(), "Mona Press", "mona@academicpress.org", "pub456", "academic_press",
                LocalDate.of(1988, 4, 10), false, "Academic Press", "LIC-2026-009", 3.0
        ));

        Member sampleMember = new Member(
                db.getNextUserId(), "Ali Hassan", "ali@mail.com", "pass123", "ali_h",
                LocalDate.of(2002, 8, 15), true, new Free()
        );
        db.addUser(sampleMember);

        Book book1 = new Book(
                db.getNextItemId(), "Clean Code", new String[]{"Robert C. Martin"}, publisher,
                LocalDate.of(2008, 8, 1), Genre.COMPUTER_SCIENCE, "English",
                "https://aswlibrary.org/books/clean-code.pdf", FileFormat.PDF, 4.2, 3,
                978013235, 464, "1st", new String[]{"Meaningful Names", "Functions"}
        );
        Book book2 = new Book(
                db.getNextItemId(), "Design Patterns", new String[]{"Erich Gamma", "Richard Helm"}, publisher,
                LocalDate.of(1994, 10, 31), Genre.COMPUTER_SCIENCE, "English",
                "https://aswlibrary.org/books/design-patterns.epub", FileFormat.EPUB, 5.1, 2,
                978020163, 395, "1st", new String[]{"Creational", "Structural"}
        );
        Journal journal1 = new Journal(
                db.getNextItemId(), "IEEE Software Engineering", new String[]{"Dr. Lina M."}, publisher,
                LocalDate.of(2026, 3, 1), Genre.ENGINEERING, "English",
                "https://aswlibrary.org/journals/ieee-se.pdf", FileFormat.PDF, 8.4, 2,
                1045921, 43, 2, "Dr. Lina M.", "Monthly"
        );
        Paper paper1 = new Paper(
                db.getNextItemId(), "Attention Is All You Need", new String[]{"Ashish Vaswani", "Noam Shazeer"}, publisher,
                LocalDate.of(2017, 6, 12), Genre.SCIENCE, "English",
                "https://aswlibrary.org/papers/attention.pdf", FileFormat.PDF, 2.2, 0,
                1048550, "Transformer architecture based solely on attention mechanisms.",
                new String[]{"transformers", "deep-learning", "nlp"}, "Google Research"
        );
        publisher.publishItem(book1, db);
        publisher.publishItem(book2, db);
        publisher.publishItem(journal1, db);
        publisher.publishItem(paper1, db);

        sampleMember.borrowItem(book1, db);
        sampleMember.addBookmark(book2);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
