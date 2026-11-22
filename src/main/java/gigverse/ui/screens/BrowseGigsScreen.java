package gigverse.ui.screens;

import gigverse.bl.domain.GigSortOrder;
import gigverse.bl.dto.GigDetails;
import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BrowseGigsScreen extends Screen {

    private final AppConfig config;
    private final ListView<String> gigsList = new ListView<>();
    private final TextArea detailsArea = new TextArea();
    private final List<GigDetails> currentGigs = new ArrayList<>();

    private final TextField keywordField = new TextField();
    private final TextField categoryField = new TextField();
    private final TextField budgetMinField = new TextField();
    private final TextField budgetMaxField = new TextField();
    private final ComboBox<GigSortOrder> sortBox = new ComboBox<>();

    public BrowseGigsScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected void onShow() {
        sortBox.getItems().setAll(GigSortOrder.values());
        if (sortBox.getValue() == null) {
            sortBox.setValue(GigSortOrder.NEWEST);
        }
        run(this::loadBrowse);
    }

    @Override
    protected Parent buildContent() {
        keywordField.setPromptText("Keyword");
        categoryField.setPromptText("Category");
        budgetMinField.setPromptText("Min budget");
        budgetMaxField.setPromptText("Max budget");

        Button browseButton = new Button("Browse matching");
        browseButton.setOnAction(e -> run(this::loadBrowse));

        Button searchButton = new Button("Search");
        searchButton.setOnAction(e -> run(this::loadSearch));

        Button viewButton = new Button("View selected");
        viewButton.setOnAction(e -> run(this::showSelectedDetails));

        Button bidButton = new Button("Place bid");
        bidButton.setOnAction(e -> run(this::placeBidOnSelected));

        Button backButton = new Button("Back");
        backButton.getStyleClass().add("secondary");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        GridPane filters = new GridPane();
        filters.setHgap(8);
        filters.setVgap(8);
        filters.addRow(0, new Label("Keyword"), keywordField, new Label("Category"), categoryField);
        filters.addRow(1, new Label("Budget min"), budgetMinField, new Label("Budget max"), budgetMaxField);
        filters.addRow(2, new Label("Sort"), sortBox);

        gigsList.setPrefHeight(180);
        detailsArea.setPrefRowCount(10);
        detailsArea.setEditable(false);
        detailsArea.setWrapText(true);

        HBox actions = new HBox(8, browseButton, searchButton, viewButton, bidButton, backButton);

        VBox root = new VBox(10,
                new Label("Browse / Search Gigs"),
                filters,
                actions,
                new Label("Results"),
                gigsList,
                new Label("Gig details"),
                detailsArea
        );
        root.setPadding(new Insets(16));
        return root;
    }

    private void loadBrowse() {
        currentGigs.clear();
        currentGigs.addAll(config.gigs().browseGigs());
        renderList();
        detailsArea.clear();
    }

    private void loadSearch() {
        currentGigs.clear();
        currentGigs.addAll(config.gigs().searchGigs(
                emptyToNull(keywordField.getText()),
                emptyToNull(categoryField.getText()),
                parseDecimal(budgetMinField.getText()),
                parseDecimal(budgetMaxField.getText()),
                sortBox.getValue()
        ));
        renderList();
        detailsArea.clear();
    }

    private void showSelectedDetails() {
        int index = gigsList.getSelectionModel().getSelectedIndex();
        if (index < 0 || index >= currentGigs.size()) {
            detailsArea.setText("Select a gig from the list.");
            return;
        }
        GigDetails details = config.gigs().selectGig(currentGigs.get(index).gigId());
        detailsArea.setText(formatDetails(details));
    }

    private void placeBidOnSelected() {
        int index = gigsList.getSelectionModel().getSelectedIndex();
        if (index < 0 || index >= currentGigs.size()) {
            detailsArea.setText("Select a gig from the list.");
            return;
        }
        nav.go(new BidScreen(nav, config, currentGigs.get(index).gigId()));
    }

    private void renderList() {
        List<String> items = currentGigs.stream()
                .map(g -> "#" + g.gigId() + " | " + g.title() + " | " + g.category()
                        + " | " + g.budgetMin() + "-" + g.budgetMax()
                        + " | due " + g.deadline()
                        + " | " + g.status())
                .collect(Collectors.toList());
        gigsList.getItems().setAll(items);
        if (items.isEmpty()) {
            detailsArea.setText("No gigs found.");
        }
    }

    private String formatDetails(GigDetails g) {
        String skills = g.requiredSkills() == null || g.requiredSkills().isEmpty()
                ? "(none)"
                : String.join(", ", g.requiredSkills());
        return "Gig #" + g.gigId()
                + "\nTitle: " + g.title()
                + "\nCategory: " + g.category()
                + "\nStatus: " + g.status()
                + "\nBudget: " + g.budgetMin() + " - " + g.budgetMax()
                + "\nDeadline: " + g.deadline()
                + "\nClient: " + g.clientName()
                + "\nClient rating: " + g.clientAverageRating()
                + "\nClient cancellations: " + g.clientCancellationCount()
                + "\nRequired skills: " + skills
                + "\n\nDescription:\n" + g.description();
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return new BigDecimal(value.trim());
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
