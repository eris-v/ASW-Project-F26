import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class AdminController {

    private static final String ALL_ROLES = "All Roles";
    private static final List<String> STANDARD_PERMS = List.of(
            "MANAGE_USERS", "MANAGE_CATALOG", "APPROVE_PUBLISHERS", "MANAGE_PERMISSIONS", "VIEW_REPORTS"
    );

    @FXML private Label welcomeLabel;
    @FXML private Label statusLabel;

    // Users tab
    @FXML private TextField userSearchField;
    @FXML private ComboBox<String> userRoleFilterCombo;
    @FXML private ListView<User> usersListView;
    @FXML private TextField suspendIdField;

    // Publishers tab
    @FXML private ListView<Publisher> publishersListView;
    @FXML private TextField pubNameField;
    @FXML private TextField pubEmailField;
    @FXML private TextField pubUsernameField;
    @FXML private PasswordField pubPasswordField;
    @FXML private TextField pubCompanyField;
    @FXML private TextField pubLicenseField;
    @FXML private TextField pubRoyaltyField;

    // Catalog tab
    @FXML private TextField catalogSearchField;
    @FXML private ListView<Item> catalogListView;
    @FXML private TextField removeItemIdField;

    // Permissions tab
    @FXML private ListView<Admin> adminsListView;
    @FXML private Label selectedAdminLabel;
    @FXML private ComboBox<AdminRole> adminRoleCombo;
    @FXML private TextField adminDeptField;
    @FXML private CheckBox permManageUsers;
    @FXML private CheckBox permManageCatalog;
    @FXML private CheckBox permApprovePublishers;
    @FXML private CheckBox permManagePermissions;
    @FXML private CheckBox permViewReports;
    @FXML private TextField customPermsField;

    // System Report tab
    @FXML private TextArea reportTextArea;

    private Admin currentAdmin;

    @FXML
    public void initialize() {
        setupListViews();
        setupFilters();
        setupPermissionsControls();

        User user = LoginController.getCurrentUser();
        if (user instanceof Admin admin) {
            currentAdmin = admin;
            welcomeLabel.setText("Admin: " + admin.getName()
                    + " (" + admin.getRole() + " | " + admin.getDepartment() + ")");
        }

        refreshAll();
        handleGenerateReport();
    }

    private void setupListViews() {
        usersListView.setPlaceholder(new Label("No users found."));
        publishersListView.setPlaceholder(new Label("No publishers found."));
        catalogListView.setPlaceholder(new Label("Catalog is empty."));
        adminsListView.setPlaceholder(new Label("No admins found."));

        usersListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(User u, boolean empty) {
                super.updateItem(u, empty);
                if (empty || u == null) {
                    setText(null);
                } else {
                    String status = u.isActive() ? "ACTIVE" : "SUSPENDED";
                    setText("[ID " + u.getUserID() + "] [" + u.getClass().getSimpleName() + "] "
                            + u.getName() + " (@" + u.getUsername() + ") — " + u.getEmail()
                            + " | " + status);
                }
            }
        });

        publishersListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Publisher p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) {
                    setText(null);
                } else {
                    String status = p.isActive() ? "APPROVED" : "PENDING APPROVAL";
                    setText("[ID " + p.getUserID() + "] " + p.getCompanyName()
                            + " (" + p.getName() + " / @" + p.getUsername() + ") | " + status
                            + "\nLicense: " + p.getLicense()
                            + " | Royalty: $" + p.getRoyaltyRate()
                            + " | Published Items: " + p.getPublishedItems().size());
                }
            }
        });

        catalogListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String pubName = (item.getPublisher() != null)
                            ? item.getPublisher().getCompanyName()
                            : "Unknown Publisher";
                    String authors = (item.getAuthors() != null)
                            ? String.join(", ", item.getAuthors())
                            : "Unknown Author";
                    setText("[ID " + item.getItemID() + "] [" + item.getClass().getSimpleName() + "] "
                            + item.getTitle() + " — " + authors
                            + "\nPublisher: " + pubName + " | " + item.getGenre()
                            + " | " + item.getFileFormat() + " | Licenses: " + item.getAvailableLicenses());
                }
            }
        });

        adminsListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Admin a, boolean empty) {
                super.updateItem(a, empty);
                if (empty || a == null) {
                    setText(null);
                } else {
                    String perms = (a.getPermissions() != null && a.getPermissions().length > 0)
                            ? String.join(", ", a.getPermissions())
                            : "None";
                    setText("[ID " + a.getUserID() + "] " + a.getName() + " (@" + a.getUsername() + ") — "
                            + a.getRole() + " | " + a.getDepartment()
                            + "\nPermissions: " + perms);
                }
            }
        });
    }

    private void setupFilters() {
        userRoleFilterCombo.setItems(FXCollections.observableArrayList(ALL_ROLES, "Member", "Publisher", "Admin"));
        userRoleFilterCombo.setValue(ALL_ROLES);

        userSearchField.textProperty().addListener((obs, o, n) -> refreshUsersList());
        userRoleFilterCombo.valueProperty().addListener((obs, o, n) -> refreshUsersList());
        catalogSearchField.textProperty().addListener((obs, o, n) -> refreshCatalogList());
    }

    private void setupPermissionsControls() {
        adminRoleCombo.setItems(FXCollections.observableArrayList(AdminRole.values()));
        adminsListView.getSelectionModel().selectedItemProperty().addListener((obs, oldAdmin, selected) -> {
            if (selected != null) {
                populatePermissionEditor(selected);
            }
        });
    }

    private void populatePermissionEditor(Admin admin) {
        selectedAdminLabel.setText("Editing: " + admin.getName() + " (@" + admin.getUsername() + ")");
        adminRoleCombo.setValue(admin.getRole());
        adminDeptField.setText(admin.getDepartment() != null ? admin.getDepartment() : "");

        Set<String> perms = new LinkedHashSet<>();
        if (admin.getPermissions() != null) {
            for (String p : admin.getPermissions()) {
                if (p != null && !p.isBlank()) {
                    perms.add(p.trim());
                }
            }
        }

        permManageUsers.setSelected(perms.contains("MANAGE_USERS"));
        permManageCatalog.setSelected(perms.contains("MANAGE_CATALOG"));
        permApprovePublishers.setSelected(perms.contains("APPROVE_PUBLISHERS"));
        permManagePermissions.setSelected(perms.contains("MANAGE_PERMISSIONS"));
        permViewReports.setSelected(perms.contains("VIEW_REPORTS"));

        List<String> extras = new ArrayList<>();
        for (String p : perms) {
            if (!STANDARD_PERMS.contains(p)) {
                extras.add(p);
            }
        }
        customPermsField.setText(String.join(", ", extras));
    }

    private void refreshAll() {
        refreshUsersList();
        refreshPublishersList();
        refreshCatalogList();
        refreshAdminsList();
    }

    private void refreshUsersList() {
        String query = (userSearchField.getText() != null) ? userSearchField.getText().trim().toLowerCase() : "";
        String roleFilter = userRoleFilterCombo.getValue();

        List<User> filtered = new ArrayList<>();
        for (User u : Database.getInstance().getUsers()) {
            if (roleFilter != null && !ALL_ROLES.equals(roleFilter)
                    && !u.getClass().getSimpleName().equalsIgnoreCase(roleFilter)) {
                continue;
            }
            if (!query.isEmpty()) {
                boolean matches = (u.getName() != null && u.getName().toLowerCase().contains(query))
                        || (u.getUsername() != null && u.getUsername().toLowerCase().contains(query))
                        || (u.getEmail() != null && u.getEmail().toLowerCase().contains(query))
                        || String.valueOf(u.getUserID()).equals(query);
                if (!matches) {
                    continue;
                }
            }
            filtered.add(u);
        }
        usersListView.setItems(FXCollections.observableArrayList(filtered));
    }

    private void refreshPublishersList() {
        publishersListView.setItems(FXCollections.observableArrayList(Database.getInstance().getAllPublishers()));
    }

    private void refreshCatalogList() {
        String query = (catalogSearchField.getText() != null) ? catalogSearchField.getText().trim().toLowerCase() : "";
        List<Item> filtered = new ArrayList<>();
        for (Item item : Database.getInstance().getItems()) {
            if (!query.isEmpty()) {
                boolean matchesTitle = item.getTitle() != null && item.getTitle().toLowerCase().contains(query);
                boolean matchesId = String.valueOf(item.getItemID()).equals(query);
                boolean matchesAuthor = item.getAuthors() != null
                        && Arrays.stream(item.getAuthors()).anyMatch(a -> a != null && a.toLowerCase().contains(query));
                if (!matchesTitle && !matchesId && !matchesAuthor) {
                    continue;
                }
            }
            filtered.add(item);
        }
        catalogListView.setItems(FXCollections.observableArrayList(filtered));
    }

    private void refreshAdminsList() {
        Admin previouslySelected = adminsListView.getSelectionModel().getSelectedItem();
        List<Admin> admins = Database.getInstance().getAllAdmins();
        adminsListView.setItems(FXCollections.observableArrayList(admins));
        if (previouslySelected != null && admins.contains(previouslySelected)) {
            adminsListView.getSelectionModel().select(previouslySelected);
        } else if (!admins.isEmpty()) {
            adminsListView.getSelectionModel().select(0);
        }
    }

    // --- Users Tab Handlers ---

    @FXML
    private void handleSuspendUser() {
        User selected = usersListView.getSelectionModel().getSelectedItem();
        if (currentAdmin == null || selected == null) {
            statusLabel.setText("Select a user to suspend.");
            return;
        }
        if (selected.getUserID().equals(currentAdmin.getUserID())) {
            statusLabel.setText("You cannot suspend your own admin account.");
            return;
        }
        currentAdmin.suspendUser(selected, Database.getInstance());
        statusLabel.setText("Suspended user: " + selected.getUsername() + " (ID " + selected.getUserID() + ")");
        refreshAll();
    }

    @FXML
    private void handleSuspendUserById() {
        if (currentAdmin == null) {
            return;
        }
        String raw = suspendIdField.getText().trim();
        if (raw.isEmpty()) {
            statusLabel.setText("Enter a User ID to suspend.");
            return;
        }
        try {
            int id = Integer.parseInt(raw);
            if (Integer.valueOf(id).equals(currentAdmin.getUserID())) {
                statusLabel.setText("You cannot suspend your own admin account.");
                return;
            }
            if (currentAdmin.suspendUserById(id, Database.getInstance())) {
                suspendIdField.clear();
                statusLabel.setText("Suspended user with ID: " + id);
                refreshAll();
            } else {
                statusLabel.setText("No user found with ID: " + id);
            }
        } catch (NumberFormatException e) {
            statusLabel.setText("User ID must be a number.");
        }
    }

    @FXML
    private void handleActivateUser() {
        User selected = usersListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Select a user to activate.");
            return;
        }
        selected.activateAccount();
        statusLabel.setText("Activated user: " + selected.getUsername());
        refreshAll();
    }

    // --- Publishers Tab Handlers ---

    @FXML
    private void handleApprovePublisher() {
        Publisher selected = publishersListView.getSelectionModel().getSelectedItem();
        if (currentAdmin == null || selected == null) {
            statusLabel.setText("Select a publisher to approve.");
            return;
        }
        if (currentAdmin.approvePublisher(selected, Database.getInstance())) {
            statusLabel.setText("Approved publisher: " + selected.getCompanyName());
            refreshAll();
        } else {
            statusLabel.setText("Cannot approve publisher (missing valid license).");
        }
    }

    @FXML
    private void handleSuspendPublisher() {
        Publisher selected = publishersListView.getSelectionModel().getSelectedItem();
        if (currentAdmin == null || selected == null) {
            statusLabel.setText("Select a publisher to suspend.");
            return;
        }
        currentAdmin.suspendUser(selected, Database.getInstance());
        statusLabel.setText("Suspended publisher: " + selected.getCompanyName());
        refreshAll();
    }

    @FXML
    private void handleAddAndApprovePublisher() {
        if (currentAdmin == null) {
            return;
        }
        String name = pubNameField.getText().trim();
        String email = pubEmailField.getText().trim();
        String username = pubUsernameField.getText().trim();
        String password = pubPasswordField.getText();
        String company = pubCompanyField.getText().trim();
        String license = pubLicenseField.getText().trim();
        String royaltyRaw = pubRoyaltyField.getText().trim();

        if (name.isEmpty() || email.isEmpty() || username.isEmpty() || password.isEmpty()
                || company.isEmpty() || license.isEmpty() || royaltyRaw.isEmpty()) {
            statusLabel.setText("Fill in all publisher fields.");
            return;
        }

        double royalty;
        try {
            royalty = Double.parseDouble(royaltyRaw);
        } catch (NumberFormatException e) {
            statusLabel.setText("Royalty rate must be a valid number.");
            return;
        }

        Database db = Database.getInstance();
        if (db.findUserByUsername(username) != null) {
            statusLabel.setText("Username is already taken.");
            return;
        }

        Publisher newPub = new Publisher(
                db.getNextUserId(), name, email, password, username,
                LocalDate.of(1990, 1, 1), false, company, license, royalty
        );
        if (currentAdmin.approvePublisher(newPub, db)) {
            pubNameField.clear();
            pubEmailField.clear();
            pubUsernameField.clear();
            pubPasswordField.clear();
            pubCompanyField.clear();
            pubLicenseField.clear();
            pubRoyaltyField.clear();
            statusLabel.setText("Added & approved publisher: " + company);
            refreshAll();
        } else {
            statusLabel.setText("Failed to approve publisher.");
        }
    }

    // --- Catalog Tab Handlers ---

    @FXML
    private void handleRemoveSelectedItem() {
        Item selected = catalogListView.getSelectionModel().getSelectedItem();
        if (currentAdmin == null || selected == null) {
            statusLabel.setText("Select a catalog item to remove.");
            return;
        }
        if (currentAdmin.removeCatalogItem(selected.getItemID(), Database.getInstance())) {
            statusLabel.setText("Removed catalog item: " + selected.getTitle() + " (ID " + selected.getItemID() + ")");
            refreshAll();
        } else {
            statusLabel.setText("Could not remove item.");
        }
    }

    @FXML
    private void handleRemoveItemById() {
        if (currentAdmin == null) {
            return;
        }
        String raw = removeItemIdField.getText().trim();
        if (raw.isEmpty()) {
            statusLabel.setText("Enter an Item ID to remove.");
            return;
        }
        try {
            int id = Integer.parseInt(raw);
            if (currentAdmin.removeCatalogItem(id, Database.getInstance())) {
                removeItemIdField.clear();
                statusLabel.setText("Removed catalog item ID: " + id);
                refreshAll();
            } else {
                statusLabel.setText("No catalog item found with ID: " + id);
            }
        } catch (NumberFormatException e) {
            statusLabel.setText("Item ID must be a number.");
        }
    }

    // --- Permissions Tab Handlers ---

    @FXML
    private void handleSavePermissions() {
        Admin target = adminsListView.getSelectionModel().getSelectedItem();
        if (currentAdmin == null || target == null) {
            statusLabel.setText("Select an admin to update permissions.");
            return;
        }

        List<String> perms = new ArrayList<>();
        if (permManageUsers.isSelected()) perms.add("MANAGE_USERS");
        if (permManageCatalog.isSelected()) perms.add("MANAGE_CATALOG");
        if (permApprovePublishers.isSelected()) perms.add("APPROVE_PUBLISHERS");
        if (permManagePermissions.isSelected()) perms.add("MANAGE_PERMISSIONS");
        if (permViewReports.isSelected()) perms.add("VIEW_REPORTS");

        String extraRaw = customPermsField.getText();
        if (extraRaw != null && !extraRaw.isBlank()) {
            for (String token : extraRaw.split(",")) {
                String trimmed = token.trim();
                if (!trimmed.isEmpty() && !perms.contains(trimmed)) {
                    perms.add(trimmed);
                }
            }
        }

        if (adminRoleCombo.getValue() != null) {
            target.setRole(adminRoleCombo.getValue());
        }
        String dept = adminDeptField.getText().trim();
        if (!dept.isEmpty()) {
            target.setDepartment(dept);
        }

        currentAdmin.managePermissions(target, perms.toArray(new String[0]), Database.getInstance());
        if (target.getUserID().equals(currentAdmin.getUserID())) {
            welcomeLabel.setText("Admin: " + currentAdmin.getName()
                    + " (" + currentAdmin.getRole() + " | " + currentAdmin.getDepartment() + ")");
        }
        statusLabel.setText("Updated permissions for " + target.getUsername() + ".");
        refreshAdminsList();
    }

    // --- System Report Tab Handler ---

    @FXML
    private void handleGenerateReport() {
        if (currentAdmin == null) {
            return;
        }
        Database db = Database.getInstance();
        String summary = currentAdmin.generateSystemReport(db);

        StringBuilder details = new StringBuilder();
        details.append(summary).append("\n\n");
        details.append("=== Breakdown ===\n");
        details.append("Total Users: ").append(db.getUsers().size()).append("\n");
        details.append("  - Members: ").append(db.getAllMembers().size()).append("\n");
        details.append("  - Publishers: ").append(db.getAllPublishers().size())
                .append(" (Pending: ")
                .append(db.getAllPublishers().stream().filter(p -> !p.isActive()).count())
                .append(")\n");
        details.append("  - Admins: ").append(db.getAllAdmins().size()).append("\n\n");
        details.append("Catalog Items: ").append(db.getItems().size())
                .append(" (Available: ").append(db.getAvailableItems().size()).append(")\n");
        details.append("Checkouts: ").append(db.getCheckouts().size()).append("\n");
        details.append("Active Loans: ").append(db.getActiveLoans().size()).append("\n");
        details.append("Overdue Loans: ").append(db.getOverdueLoans().size()).append("\n");

        reportTextArea.setText(details.toString());
        statusLabel.setText("System report generated.");
    }

    // --- Logout ---

    @FXML
    private void handleLogout(ActionEvent event) throws IOException {
        if (currentAdmin != null) {
            currentAdmin.logout();
        }
        URL resource = getClass().getResource("/welcome.fxml");
        if (resource == null) {
            throw new IOException("Could not find FXML file: /welcome.fxml");
        }
        Parent root = FXMLLoader.load(resource);
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setTitle("Welcome - E-Library");
        stage.setScene(new Scene(root));
        stage.show();
    }
}
