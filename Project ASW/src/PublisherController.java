import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PublisherController {

    @FXML private Label welcomeLabel;
    @FXML private Label statusLabel;

    // My Published Items tab
    @FXML private TextField itemSearchField;
    @FXML private ListView<Item> publishedItemsListView;
    @FXML private Label selectedItemLabel;
    @FXML private TextField editTitleField;
    @FXML private TextField editAuthorsField;
    @FXML private TextField editLanguageField;
    @FXML private TextField editUrlField;
    @FXML private ComboBox<Genre> editGenreCombo;
    @FXML private ComboBox<FileFormat> editFormatCombo;
    @FXML private TextField editLicensesField;

    // Publish New Item tab
    @FXML private ComboBox<String> newTypeCombo;
    @FXML private ComboBox<Genre> newGenreCombo;
    @FXML private TextField newTitleField;
    @FXML private TextField newAuthorsField;
    @FXML private DatePicker newPubDatePicker;
    @FXML private TextField newLanguageField;
    @FXML private TextField newUrlField;
    @FXML private ComboBox<FileFormat> newFormatCombo;
    @FXML private TextField newSizeField;
    @FXML private TextField newLicensesField;

    @FXML private VBox bookFieldsBox;
    @FXML private TextField bookIsbnField;
    @FXML private TextField bookPagesField;
    @FXML private TextField bookEditionField;
    @FXML private TextField bookChaptersField;

    @FXML private VBox journalFieldsBox;
    @FXML private TextField journalIssnField;
    @FXML private TextField journalVolumeField;
    @FXML private TextField journalIssueField;
    @FXML private TextField journalEditorField;
    @FXML private TextField journalFrequencyField;

    @FXML private VBox paperFieldsBox;
    @FXML private TextField paperDoiField;
    @FXML private TextField paperInstitutionField;
    @FXML private TextField paperKeywordsField;
    @FXML private TextArea paperAbstractArea;

    // Royalties & Info tab
    @FXML private Label publisherInfoLabel;
    @FXML private Label royaltiesSummaryLabel;
    @FXML private TextArea royaltiesBreakdownArea;

    private Publisher currentPublisher;

    @FXML
    public void initialize() {
        setupControls();

        User user = LoginController.getCurrentUser();
        if (user instanceof Publisher publisher) {
            currentPublisher = publisher;
            welcomeLabel.setText("Publisher: " + publisher.getCompanyName() + " (" + publisher.getName() + ")");
        }

        refreshPublishedList();
        refreshRoyaltiesView();
    }

    private void setupControls() {
        publishedItemsListView.setPlaceholder(new Label("No published items yet."));
        publishedItemsListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Item item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String authors = (item.getAuthors() != null)
                            ? String.join(", ", item.getAuthors())
                            : "Unknown Author";
                    setText("[ID " + item.getItemID() + "] [" + item.getClass().getSimpleName() + "] "
                            + item.getTitle() + " — " + authors + "\n"
                            + item.getGenre() + " | " + item.getFileFormat()
                            + " | Licenses: " + item.getAvailableLicenses());
                }
            }
        });

        publishedItemsListView.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
            if (selected != null) {
                populateItemEditor(selected);
            }
        });

        itemSearchField.textProperty().addListener((obs, o, n) -> refreshPublishedList());

        editGenreCombo.setItems(FXCollections.observableArrayList(Genre.values()));
        editFormatCombo.setItems(FXCollections.observableArrayList(FileFormat.values()));

        newGenreCombo.setItems(FXCollections.observableArrayList(Genre.values()));
        newGenreCombo.setValue(Genre.COMPUTER_SCIENCE);
        newFormatCombo.setItems(FXCollections.observableArrayList(FileFormat.values()));
        newFormatCombo.setValue(FileFormat.PDF);
        newPubDatePicker.setValue(LocalDate.now());
        newLanguageField.setText("English");

        newTypeCombo.setItems(FXCollections.observableArrayList("Book", "Journal", "Paper"));
        newTypeCombo.valueProperty().addListener((obs, o, selectedType) -> toggleTypeFields(selectedType));
        newTypeCombo.setValue("Book");
    }

    private void toggleTypeFields(String type) {
        boolean isBook = "Book".equals(type);
        boolean isJournal = "Journal".equals(type);
        boolean isPaper = "Paper".equals(type);

        bookFieldsBox.setVisible(isBook);
        bookFieldsBox.setManaged(isBook);
        journalFieldsBox.setVisible(isJournal);
        journalFieldsBox.setManaged(isJournal);
        paperFieldsBox.setVisible(isPaper);
        paperFieldsBox.setManaged(isPaper);
    }

    private void populateItemEditor(Item item) {
        selectedItemLabel.setText("Editing [ID " + item.getItemID() + "] " + item.getTitle());
        editTitleField.setText(item.getTitle() != null ? item.getTitle() : "");
        editAuthorsField.setText(item.getAuthors() != null ? String.join(", ", item.getAuthors()) : "");
        editLanguageField.setText(item.getLanguage() != null ? item.getLanguage() : "");
        editUrlField.setText(item.getFileURL() != null ? item.getFileURL() : "");
        editGenreCombo.setValue(item.getGenre());
        editFormatCombo.setValue(item.getFileFormat());
        editLicensesField.setText(item.getAvailableLicenses() != null ? String.valueOf(item.getAvailableLicenses()) : "0");
    }

    private void clearItemEditor() {
        selectedItemLabel.setText("Select an item to manage.");
        editTitleField.clear();
        editAuthorsField.clear();
        editLanguageField.clear();
        editUrlField.clear();
        editLicensesField.clear();
    }

    private void refreshPublishedList() {
        if (currentPublisher == null) {
            return;
        }
        String query = (itemSearchField.getText() != null) ? itemSearchField.getText().trim().toLowerCase() : "";
        Item previouslySelected = publishedItemsListView.getSelectionModel().getSelectedItem();

        List<Item> filtered = new ArrayList<>();
        for (Item item : currentPublisher.getPublishedItems()) {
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

        publishedItemsListView.setItems(FXCollections.observableArrayList(filtered));
        if (previouslySelected != null && filtered.contains(previouslySelected)) {
            publishedItemsListView.getSelectionModel().select(previouslySelected);
        } else if (!filtered.isEmpty()) {
            publishedItemsListView.getSelectionModel().select(0);
        } else {
            clearItemEditor();
        }
    }

    private void refreshRoyaltiesView() {
        if (currentPublisher == null) {
            return;
        }
        int count = currentPublisher.getPublishedItems().size();
        double rate = (currentPublisher.getRoyaltyRate() != null) ? currentPublisher.getRoyaltyRate() : 0.0;
        double total = currentPublisher.calculateRoyalties();

        publisherInfoLabel.setText("Company: " + currentPublisher.getCompanyName()
                + " | License: " + currentPublisher.getLicense()
                + " | Status: " + (currentPublisher.isActive() ? "APPROVED" : "INACTIVE"));
        royaltiesSummaryLabel.setText(String.format(
                "Published Items: %d | Royalty Rate: $%.2f per item | Total Royalties: $%.2f",
                count, rate, total
        ));

        StringBuilder sb = new StringBuilder();
        if (count == 0) {
            sb.append("No published items yet.\n");
        } else {
            for (Item item : currentPublisher.getPublishedItems()) {
                sb.append(String.format("[ID %d] [%s] %s — Licenses: %d | Royalty: $%.2f%n",
                        item.getItemID(),
                        item.getClass().getSimpleName(),
                        item.getTitle(),
                        item.getAvailableLicenses(),
                        rate));
            }
            sb.append(String.format("%nTotal Calculated Royalties: $%.2f%n", total));
        }
        royaltiesBreakdownArea.setText(sb.toString());
    }

    // --- My Published Items Handlers ---

    @FXML
    private void handleUpdateMetadata() {
        Item selected = publishedItemsListView.getSelectionModel().getSelectedItem();
        if (currentPublisher == null || selected == null) {
            statusLabel.setText("Select a published item to update.");
            return;
        }
        String title = editTitleField.getText().trim();
        String authorsRaw = editAuthorsField.getText().trim();
        String language = editLanguageField.getText().trim();
        String url = editUrlField.getText().trim();

        if (title.isEmpty() || language.isEmpty() || url.isEmpty()) {
            statusLabel.setText("Title, language, and file URL cannot be empty.");
            return;
        }

        selected.setTitle(title);
        selected.setLanguage(language);
        selected.setFileURL(url);
        if (!authorsRaw.isEmpty()) {
            selected.setAuthors(splitCsv(authorsRaw));
        }
        if (editGenreCombo.getValue() != null) {
            selected.setGenre(editGenreCombo.getValue());
        }
        if (editFormatCombo.getValue() != null) {
            selected.setFileFormat(editFormatCombo.getValue());
        }

        currentPublisher.updateMetadata(selected, Database.getInstance());
        statusLabel.setText("Updated metadata for: " + selected.getTitle());
        refreshPublishedList();
        refreshRoyaltiesView();
    }

    @FXML
    private void handleUpdateLicenses() {
        Item selected = publishedItemsListView.getSelectionModel().getSelectedItem();
        if (currentPublisher == null || selected == null) {
            statusLabel.setText("Select a published item to update licenses.");
            return;
        }
        try {
            int count = Integer.parseInt(editLicensesField.getText().trim());
            if (count < 0) {
                statusLabel.setText("License count must be 0 or greater.");
                return;
            }
            currentPublisher.updateLicenseCount(selected.getItemID(), count, Database.getInstance());
            statusLabel.setText("Updated licenses for \"" + selected.getTitle() + "\" to " + count + ".");
            refreshPublishedList();
            refreshRoyaltiesView();
        } catch (NumberFormatException e) {
            statusLabel.setText("License count must be a valid integer.");
        }
    }

    @FXML
    private void handleRemoveItem() {
        Item selected = publishedItemsListView.getSelectionModel().getSelectedItem();
        if (currentPublisher == null || selected == null) {
            statusLabel.setText("Select a published item to remove.");
            return;
        }
        String title = selected.getTitle();
        if (currentPublisher.removeItem(selected.getItemID(), Database.getInstance())) {
            statusLabel.setText("Removed item: " + title);
            refreshPublishedList();
            refreshRoyaltiesView();
        } else {
            statusLabel.setText("Could not remove item.");
        }
    }

    // --- Publish New Item Handler ---

    @FXML
    private void handlePublishItem() {
        if (currentPublisher == null) {
            return;
        }
        String type = newTypeCombo.getValue();
        String title = newTitleField.getText().trim();
        String authorsRaw = newAuthorsField.getText().trim();
        LocalDate pubDate = newPubDatePicker.getValue();
        Genre genre = newGenreCombo.getValue();
        String language = newLanguageField.getText().trim();
        String url = newUrlField.getText().trim();
        FileFormat format = newFormatCombo.getValue();

        if (title.isEmpty() || authorsRaw.isEmpty() || pubDate == null || genre == null
                || language.isEmpty() || url.isEmpty() || format == null) {
            statusLabel.setText("Please fill in all general item fields.");
            return;
        }

        double fileSize;
        int licenses;
        try {
            fileSize = Double.parseDouble(newSizeField.getText().trim());
            licenses = Integer.parseInt(newLicensesField.getText().trim());
            if (fileSize <= 0 || licenses < 0) {
                statusLabel.setText("File size must be positive and licenses must be 0 or greater.");
                return;
            }
        } catch (NumberFormatException e) {
            statusLabel.setText("File size and licenses must be valid numbers.");
            return;
        }

        String[] authors = splitCsv(authorsRaw);
        Database db = Database.getInstance();
        Item newItem;

        try {
            if ("Book".equals(type)) {
                int isbn = Integer.parseInt(bookIsbnField.getText().trim());
                int pages = Integer.parseInt(bookPagesField.getText().trim());
                String edition = bookEditionField.getText().trim();
                String[] chapters = splitCsv(bookChaptersField.getText().trim());
                if (edition.isEmpty()) {
                    statusLabel.setText("Please enter the book edition.");
                    return;
                }
                newItem = new Book(db.getNextItemId(), title, authors, currentPublisher, pubDate,
                        genre, language, url, format, fileSize, licenses, isbn, pages, edition, chapters);
            } else if ("Journal".equals(type)) {
                int issn = Integer.parseInt(journalIssnField.getText().trim());
                int volume = Integer.parseInt(journalVolumeField.getText().trim());
                int issue = Integer.parseInt(journalIssueField.getText().trim());
                String editor = journalEditorField.getText().trim();
                String frequency = journalFrequencyField.getText().trim();
                if (editor.isEmpty() || frequency.isEmpty()) {
                    statusLabel.setText("Please enter journal editor and frequency.");
                    return;
                }
                newItem = new Journal(db.getNextItemId(), title, authors, currentPublisher, pubDate,
                        genre, language, url, format, fileSize, licenses, issn, volume, issue, editor, frequency);
            } else {
                int doi = Integer.parseInt(paperDoiField.getText().trim());
                String institution = paperInstitutionField.getText().trim();
                String[] keywords = splitCsv(paperKeywordsField.getText().trim());
                String paperAbstract = paperAbstractArea.getText().trim();
                if (institution.isEmpty() || paperAbstract.isEmpty()) {
                    statusLabel.setText("Please enter paper institution and abstract.");
                    return;
                }
                newItem = new Paper(db.getNextItemId(), title, authors, currentPublisher, pubDate,
                        genre, language, url, format, fileSize, licenses, doi, paperAbstract, keywords, institution);
            }
        } catch (NumberFormatException e) {
            statusLabel.setText("Check numeric fields (ISBN/Pages, ISSN/Volume/Issue, or DOI).");
            return;
        }

        if (currentPublisher.publishItem(newItem, db)) {
            clearPublishForm();
            refreshPublishedList();
            refreshRoyaltiesView();
            statusLabel.setText("Published " + type + ": " + newItem.getTitle() + " (ID " + newItem.getItemID() + ")");
        } else {
            statusLabel.setText("Could not publish item (account inactive or duplicate ID).");
        }
    }

    private void clearPublishForm() {
        newTitleField.clear();
        newAuthorsField.clear();
        newUrlField.clear();
        newSizeField.clear();
        newLicensesField.clear();
        bookIsbnField.clear();
        bookPagesField.clear();
        bookEditionField.clear();
        bookChaptersField.clear();
        journalIssnField.clear();
        journalVolumeField.clear();
        journalIssueField.clear();
        journalEditorField.clear();
        journalFrequencyField.clear();
        paperDoiField.clear();
        paperInstitutionField.clear();
        paperKeywordsField.clear();
        paperAbstractArea.clear();
    }

    private String[] splitCsv(String raw) {
        if (raw == null || raw.isBlank()) {
            return new String[0];
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
    }

    // --- Royalties Handler ---

    @FXML
    private void handleRecalculateRoyalties() {
        refreshRoyaltiesView();
        statusLabel.setText("Royalties recalculated.");
    }

    // --- Logout ---

    @FXML
    private void handleLogout(ActionEvent event) throws IOException {
        if (currentPublisher != null) {
            currentPublisher.logout();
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
