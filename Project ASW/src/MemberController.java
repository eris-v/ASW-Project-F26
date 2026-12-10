import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MemberController {

    private static final String ALL_TYPES = "All Types";
    private static final String ALL_GENRES = "All Genres";
    private static final String ALL_FORMATS = "All Formats";

    private static final String TIER_FREE = "Free ($0.00/mo)";
    private static final String TIER_PRO = "Pro ($9.99/mo)";
    private static final String TIER_ULTIMATE = "Ultimate ($19.99/mo)";

    @FXML private Label welcomeLabel;
    @FXML private Label statusLabel;

    // My Library tab
    @FXML private ListView<Loan> activeLoansListView;
    @FXML private ListView<Item> bookmarksListView;

    // Browse Items tab
    @FXML private TextField searchField;
    @FXML private ComboBox<String> typeFilterCombo;
    @FXML private ComboBox<String> genreFilterCombo;
    @FXML private ComboBox<String> formatFilterCombo;
    @FXML private CheckBox availableOnlyCheckBox;
    @FXML private ListView<Item> browseListView;

    // Manage Profile tab
    @FXML private TextField profileNameField;
    @FXML private TextField profileEmailField;
    @FXML private DatePicker profileDobPicker;
    @FXML private TextField profileUsernameField;
    @FXML private PasswordField oldPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    // Manage Subscription tab
    @FXML private Label currentPlanLabel;
    @FXML private Label billingInfoLabel;
    @FXML private ComboBox<String> tierCombo;
    @FXML private ComboBox<String> billingCycleCombo;
    @FXML private Label tierPreviewLabel;
    @FXML private TextField paymentMethodField;
    @FXML private CheckBox priorityWaitListCheckBox;
    @FXML private Button renewSubButton;

    private Member currentMember;

    @FXML
    public void initialize() {
        setupListViews();
        setupBrowseFilters();
        setupSubscriptionControls();

        User user = LoginController.getCurrentUser();
        if (user instanceof Member member) {
            currentMember = member;
            refreshHeader();
            refreshLibraryLists();
            refreshProfileFields();
            refreshSubscriptionView();
        }
        applyBrowseFilters();
    }

    private void setupListViews() {
        activeLoansListView.setPlaceholder(new Label("No active loans."));
        bookmarksListView.setPlaceholder(new Label("No bookmarks yet."));
        browseListView.setPlaceholder(new Label("No matching items found."));

        activeLoansListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Loan loan, boolean empty) {
                super.updateItem(loan, empty);
                if (empty || loan == null) {
                    setText(null);
                } else {
                    Item item = loan.getItem();
                    String title = (item != null) ? item.getTitle() : "Unknown Item";
                    String authors = (item != null && item.getAuthors() != null)
                            ? String.join(", ", item.getAuthors())
                            : "Unknown Author";
                    String dueInfo = loan.isOverdue()
                            ? "OVERDUE (Due: " + loan.getDueDate() + ")"
                            : "Due: " + loan.getDueDate() + " (" + loan.calculateDaysRemaining() + " days left)";
                    setText(title + " — " + authors + "\n" + dueInfo);
                }
            }
        });

        bookmarksListView.setCellFactory(list -> createItemCell());
        browseListView.setCellFactory(list -> createItemCell());
    }

    private ListCell<Item> createItemCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String type = item.getClass().getSimpleName();
                    String authors = (item.getAuthors() != null)
                            ? String.join(", ", item.getAuthors())
                            : "Unknown Author";
                    String availability = item.isAvailable()
                            ? "Available (" + item.getAvailableLicenses() + ")"
                            : "Unavailable";
                    setText("[" + type + "] " + item.getTitle() + " — " + authors + "\n"
                            + item.getGenre() + " | " + item.getFileFormat() + " | " + availability);
                }
            }
        };
    }

    private void setupBrowseFilters() {
        typeFilterCombo.setItems(FXCollections.observableArrayList(ALL_TYPES, "Book", "Journal", "Paper"));
        typeFilterCombo.setValue(ALL_TYPES);

        List<String> genres = new ArrayList<>();
        genres.add(ALL_GENRES);
        for (Genre g : Genre.values()) {
            genres.add(g.name());
        }
        genreFilterCombo.setItems(FXCollections.observableArrayList(genres));
        genreFilterCombo.setValue(ALL_GENRES);

        List<String> formats = new ArrayList<>();
        formats.add(ALL_FORMATS);
        for (FileFormat f : FileFormat.values()) {
            formats.add(f.name());
        }
        formatFilterCombo.setItems(FXCollections.observableArrayList(formats));
        formatFilterCombo.setValue(ALL_FORMATS);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyBrowseFilters());
        typeFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyBrowseFilters());
        genreFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyBrowseFilters());
        formatFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyBrowseFilters());
        availableOnlyCheckBox.selectedProperty().addListener((obs, oldVal, newVal) -> applyBrowseFilters());
    }

    private void setupSubscriptionControls() {
        tierCombo.setItems(FXCollections.observableArrayList(TIER_FREE, TIER_PRO, TIER_ULTIMATE));
        billingCycleCombo.setItems(FXCollections.observableArrayList("MONTHLY", "ANNUAL"));
        billingCycleCombo.setValue("MONTHLY");

        tierCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateTierPreview());
        tierCombo.setValue(TIER_FREE);
        updateTierPreview();
    }

    private void refreshHeader() {
        if (currentMember == null) {
            return;
        }
        String tier = (currentMember.getMembership() != null)
                ? " (" + currentMember.getMembership().getTierName() + ")"
                : "";
        welcomeLabel.setText("Welcome, " + currentMember.getName() + tier);
    }

    private void refreshLibraryLists() {
        if (currentMember == null) {
            return;
        }
        activeLoansListView.setItems(FXCollections.observableArrayList(currentMember.getActiveLoans()));
        bookmarksListView.setItems(FXCollections.observableArrayList(currentMember.getBookmarks()));
    }

    private void applyBrowseFilters() {
        String query = (searchField.getText() != null) ? searchField.getText().trim().toLowerCase() : "";
        String selectedType = typeFilterCombo.getValue();
        String selectedGenre = genreFilterCombo.getValue();
        String selectedFormat = formatFilterCombo.getValue();
        boolean availableOnly = availableOnlyCheckBox.isSelected();

        List<Item> filtered = new ArrayList<>();
        for (Item item : Database.getInstance().getItems()) {
            if (availableOnly && !item.isAvailable()) {
                continue;
            }
            if (selectedType != null && !ALL_TYPES.equals(selectedType)
                    && !item.getClass().getSimpleName().equalsIgnoreCase(selectedType)) {
                continue;
            }
            if (selectedGenre != null && !ALL_GENRES.equals(selectedGenre)
                    && (item.getGenre() == null || !item.getGenre().name().equals(selectedGenre))) {
                continue;
            }
            if (selectedFormat != null && !ALL_FORMATS.equals(selectedFormat)
                    && (item.getFileFormat() == null || !item.getFileFormat().name().equals(selectedFormat))) {
                continue;
            }
            if (!query.isEmpty() && !matchesQuery(item, query)) {
                continue;
            }
            filtered.add(item);
        }
        browseListView.setItems(FXCollections.observableArrayList(filtered));
    }

    private boolean matchesQuery(Item item, String lowerQuery) {
        if (item.getTitle() != null && item.getTitle().toLowerCase().contains(lowerQuery)) {
            return true;
        }
        if (item.getAuthors() != null) {
            for (String author : item.getAuthors()) {
                if (author != null && author.toLowerCase().contains(lowerQuery)) {
                    return true;
                }
            }
        }
        if (item instanceof Paper paper && paper.hasKeyword(lowerQuery)) {
            return true;
        }
        return item.getGenre() != null && item.getGenre().name().toLowerCase().contains(lowerQuery);
    }

    private void refreshProfileFields() {
        if (currentMember == null) {
            return;
        }
        profileNameField.setText(currentMember.getName());
        profileEmailField.setText(currentMember.getEmail());
        profileDobPicker.setValue(currentMember.getBirthDate());
        profileUsernameField.setText(currentMember.getUsername());
    }

    private void refreshSubscriptionView() {
        if (currentMember == null || currentMember.getMembership() == null) {
            currentPlanLabel.setText("No active membership.");
            billingInfoLabel.setText("");
            renewSubButton.setDisable(true);
            return;
        }
        Membership m = currentMember.getMembership();
        currentPlanLabel.setText(m.getTierBenefits());

        if (m instanceof Pro pro) {
            billingInfoLabel.setText("Billing: " + pro.getBillingCycle()
                    + " | Next Renewal: " + pro.getRenewalDate()
                    + " | Payment: " + pro.getPaymentMethod());
            tierCombo.setValue(TIER_PRO);
            billingCycleCombo.setValue(pro.getBillingCycle() != null ? pro.getBillingCycle() : "MONTHLY");
            paymentMethodField.setText(pro.getPaymentMethod() != null ? pro.getPaymentMethod() : "");
            priorityWaitListCheckBox.setSelected(false);
            renewSubButton.setDisable(false);
        } else if (m instanceof Ultimate ultimate) {
            billingInfoLabel.setText("Billing: " + ultimate.getBillingCycle()
                    + " | Next Renewal: " + ultimate.getRenewalDate()
                    + " | Payment: " + ultimate.getPaymentMethod()
                    + " | Priority Waitlist: " + (ultimate.isPriorityWaitList() ? "Enabled" : "Disabled"));
            tierCombo.setValue(TIER_ULTIMATE);
            billingCycleCombo.setValue(ultimate.getBillingCycle() != null ? ultimate.getBillingCycle() : "MONTHLY");
            paymentMethodField.setText(ultimate.getPaymentMethod() != null ? ultimate.getPaymentMethod() : "");
            priorityWaitListCheckBox.setSelected(ultimate.isPriorityWaitList());
            renewSubButton.setDisable(false);
        } else {
            billingInfoLabel.setText("Free tier — upgrade anytime for more loans, longer durations, and offline downloads.");
            tierCombo.setValue(TIER_FREE);
            priorityWaitListCheckBox.setSelected(false);
            renewSubButton.setDisable(true);
        }
        updateTierPreview();
    }

    private void updateTierPreview() {
        String selected = tierCombo.getValue();
        boolean isPaid = TIER_PRO.equals(selected) || TIER_ULTIMATE.equals(selected);
        boolean isUltimate = TIER_ULTIMATE.equals(selected);

        billingCycleCombo.setDisable(!isPaid);
        paymentMethodField.setDisable(!isPaid);
        priorityWaitListCheckBox.setDisable(!isUltimate);

        if (TIER_PRO.equals(selected)) {
            tierPreviewLabel.setText(new Pro("MONTHLY", LocalDate.now().plusMonths(1), "").getTierBenefits());
        } else if (TIER_ULTIMATE.equals(selected)) {
            tierPreviewLabel.setText(new Ultimate("MONTHLY", LocalDate.now().plusMonths(1), "", true).getTierBenefits());
        } else {
            tierPreviewLabel.setText(new Free().getTierBenefits());
        }
    }

    // --- My Library handlers ---

    @FXML
    private void handleReturnLoan() {
        Loan selected = activeLoansListView.getSelectionModel().getSelectedItem();
        if (currentMember == null || selected == null) {
            statusLabel.setText("Select an active loan to return.");
            return;
        }
        String title = (selected.getItem() != null) ? selected.getItem().getTitle() : "item";
        if (currentMember.returnItem(selected)) {
            statusLabel.setText("Returned: " + title);
            refreshLibraryLists();
            applyBrowseFilters();
        } else {
            statusLabel.setText("Could not return: " + title);
        }
    }

    @FXML
    private void handleRenewLoan() {
        Loan selected = activeLoansListView.getSelectionModel().getSelectedItem();
        if (currentMember == null || selected == null) {
            statusLabel.setText("Select an active loan to renew.");
            return;
        }
        String title = (selected.getItem() != null) ? selected.getItem().getTitle() : "item";
        if (selected.renewLoan()) {
            statusLabel.setText("Renewed: " + title + " (new due date: " + selected.getDueDate() + ")");
            refreshLibraryLists();
        } else {
            statusLabel.setText("Renewal limit reached for your membership tier.");
        }
    }

    @FXML
    private void handleBorrowBookmark() {
        Item selected = bookmarksListView.getSelectionModel().getSelectedItem();
        borrowSelectedItem(selected, "Select a bookmarked item to borrow.");
    }

    @FXML
    private void handleRemoveBookmark() {
        Item selected = bookmarksListView.getSelectionModel().getSelectedItem();
        if (currentMember == null || selected == null) {
            statusLabel.setText("Select a bookmark to remove.");
            return;
        }
        currentMember.removeBookmark(selected);
        statusLabel.setText("Removed bookmark: " + selected.getTitle());
        refreshLibraryLists();
    }

    // --- Browse Items handlers ---

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        typeFilterCombo.setValue(ALL_TYPES);
        genreFilterCombo.setValue(ALL_GENRES);
        formatFilterCombo.setValue(ALL_FORMATS);
        availableOnlyCheckBox.setSelected(false);
        applyBrowseFilters();
        statusLabel.setText("Filters reset.");
    }

    @FXML
    private void handleBorrowFromCatalog() {
        Item selected = browseListView.getSelectionModel().getSelectedItem();
        borrowSelectedItem(selected, "Select an item from the catalog to borrow.");
    }

    private void borrowSelectedItem(Item selected, String emptyMessage) {
        if (currentMember == null || selected == null) {
            statusLabel.setText(emptyMessage);
            return;
        }
        Loan loan = currentMember.borrowItem(selected);
        if (loan != null) {
            statusLabel.setText("Borrowed: " + selected.getTitle() + " (due " + loan.getDueDate() + ")");
            refreshLibraryLists();
            applyBrowseFilters();
        } else {
            statusLabel.setText("Could not borrow \"" + selected.getTitle() + "\" (unavailable or borrow limit reached).");
        }
    }

    @FXML
    private void handleBookmarkFromCatalog() {
        Item selected = browseListView.getSelectionModel().getSelectedItem();
        if (currentMember == null || selected == null) {
            statusLabel.setText("Select an item to bookmark.");
            return;
        }
        if (currentMember.getBookmarks().contains(selected)) {
            statusLabel.setText("\"" + selected.getTitle() + "\" is already bookmarked.");
            return;
        }
        currentMember.addBookmark(selected);
        statusLabel.setText("Bookmarked: " + selected.getTitle());
        refreshLibraryLists();
    }

    @FXML
    private void handleJoinWaitList() {
        Item selected = browseListView.getSelectionModel().getSelectedItem();
        if (currentMember == null || selected == null) {
            statusLabel.setText("Select an unavailable item to join its waitlist.");
            return;
        }
        if (selected.isAvailable()) {
            statusLabel.setText("\"" + selected.getTitle() + "\" is currently available — you can borrow it now.");
            return;
        }
        if (currentMember.getMembership() instanceof Ultimate ultimate) {
            if (ultimate.joinPriorityWaitList(selected, currentMember)) {
                statusLabel.setText("Joined priority waitlist for: " + selected.getTitle());
            } else {
                statusLabel.setText("Already on waitlist or priority waitlist is disabled.");
            }
        } else {
            statusLabel.setText("Priority waitlist is an Ultimate plan feature.");
        }
    }

    // --- Manage Profile handlers ---

    @FXML
    private void handleSaveProfile() {
        if (currentMember == null) {
            return;
        }
        String name = profileNameField.getText().trim();
        String email = profileEmailField.getText().trim();
        LocalDate dob = profileDobPicker.getValue();
        String username = profileUsernameField.getText().trim();

        if (name.isEmpty() || email.isEmpty() || dob == null || username.isEmpty()) {
            statusLabel.setText("All profile fields are required.");
            return;
        }

        Database db = Database.getInstance();
        User byUsername = db.findUserByUsername(username);
        if (byUsername != null && !byUsername.getUserID().equals(currentMember.getUserID())) {
            statusLabel.setText("That username is already taken.");
            return;
        }
        User byEmail = db.findUserByEmail(email);
        if (byEmail != null && !byEmail.getUserID().equals(currentMember.getUserID())) {
            statusLabel.setText("That email is already in use.");
            return;
        }

        currentMember.setName(name);
        currentMember.setEmail(email);
        currentMember.setBirthDate(dob);
        currentMember.setUsername(username);
        db.updateUser(currentMember);

        refreshHeader();
        statusLabel.setText("Profile updated successfully.");
    }

    @FXML
    private void handleChangePassword() {
        if (currentMember == null) {
            return;
        }
        String oldPass = oldPasswordField.getText();
        String newPass = newPasswordField.getText();
        String confirmPass = confirmPasswordField.getText();

        if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
            statusLabel.setText("Please fill in all password fields.");
            return;
        }
        if (!newPass.equals(confirmPass)) {
            statusLabel.setText("New password and confirmation do not match.");
            return;
        }
        if (currentMember.changePassword(oldPass, newPass)) {
            oldPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            statusLabel.setText("Password updated successfully.");
        } else {
            statusLabel.setText("Current password is incorrect.");
        }
    }

    // --- Manage Subscription handlers ---

    @FXML
    private void handleApplySubscription() {
        if (currentMember == null) {
            return;
        }
        String selected = tierCombo.getValue();
        String cycle = (billingCycleCombo.getValue() != null) ? billingCycleCombo.getValue() : "MONTHLY";
        String payment = paymentMethodField.getText().trim();
        LocalDate nextRenewal = "ANNUAL".equalsIgnoreCase(cycle)
                ? LocalDate.now().plusYears(1)
                : LocalDate.now().plusMonths(1);

        Membership newTier;
        if (TIER_PRO.equals(selected)) {
            if (payment.isEmpty()) {
                statusLabel.setText("Enter a payment method to subscribe to Pro.");
                return;
            }
            newTier = new Pro(cycle, nextRenewal, payment);
        } else if (TIER_ULTIMATE.equals(selected)) {
            if (payment.isEmpty()) {
                statusLabel.setText("Enter a payment method to subscribe to Ultimate.");
                return;
            }
            newTier = new Ultimate(cycle, nextRenewal, payment, priorityWaitListCheckBox.isSelected());
        } else {
            newTier = new Free();
        }

        if (currentMember.upgradeMembership(newTier)) {
            refreshHeader();
            refreshSubscriptionView();
            statusLabel.setText("Subscription updated to " + newTier.getTierName() + ".");
        } else {
            statusLabel.setText("Could not update subscription.");
        }
    }

    @FXML
    private void handleRenewSubscription() {
        if (currentMember == null) {
            return;
        }
        Membership m = currentMember.getMembership();
        boolean renewed = false;
        if (m instanceof Pro pro) {
            renewed = pro.processSubscriptionRenewal();
        } else if (m instanceof Ultimate ultimate) {
            renewed = ultimate.processSubscriptionRenewal();
        }
        if (renewed) {
            Database.getInstance().updateUser(currentMember);
            refreshSubscriptionView();
            statusLabel.setText("Subscription renewed successfully.");
        } else {
            statusLabel.setText("Only active paid plans with a payment method can be renewed.");
        }
    }

    // --- Logout ---

    @FXML
    private void handleLogout(ActionEvent event) throws IOException {
        if (currentMember != null) {
            currentMember.logout();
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
