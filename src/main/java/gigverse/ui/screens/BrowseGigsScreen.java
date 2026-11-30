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
import javafx.scene.control.ListCell;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public class BrowseGigsScreen extends Screen {

    private final AppConfig config;
    private final FlowPane cards = new FlowPane(12, 12);
    private final Label resultCount = new Label();
    private boolean ready;
    private final String initialQuery;
    private final TextField keywordField = new TextField();
    private final TextField categoryField = new TextField();
    private final TextField budgetMinField = gigverse.ui.Inputs.decimal();
    private final TextField budgetMaxField = gigverse.ui.Inputs.decimal();
    private final ComboBox<GigSortOrder> sortBox = new ComboBox<>();

    public BrowseGigsScreen(Navigator nav, AppConfig config) {
        this(nav, config, "");
    }

    public BrowseGigsScreen(Navigator nav, AppConfig config, String query) {
        super(nav);
        initialQuery = query == null ? "" : query.trim();
        this.config = config;
    }

    @Override
    protected void onShow() {
        sortBox.getItems().setAll(GigSortOrder.values());
        if (sortBox.getValue() == null) {
            sortBox.setValue(GigSortOrder.NEWEST);
        }
        run(() -> {
            var portfolio = config.profile().getPortfolio();
            if (portfolio == null || portfolio.getSkills().isEmpty()) {
                resultCount.setText("Add a skill to your portfolio to find matching gigs.");
            } else if (!initialQuery.isEmpty()) {
                ready = true;
                keywordField.setText(initialQuery);
                loadSearch();
            } else {
                ready = true;
                loadBrowse();
            }
        });
    }

    @Override
    protected Parent buildContent() {
        keywordField.setPromptText("Search by project title or description");
        keywordField.setAccessibleText("Search projects");
        categoryField.setPromptText("e.g. Design");
        budgetMinField.setPromptText("Any minimum");
        budgetMaxField.setPromptText("Any maximum");
        sortBox.setConverter(new javafx.util.StringConverter<>() {
            public String toString(GigSortOrder order) {
                if (order == null) return "";
                return switch (order) {
                    case NEWEST -> "Newest first";
                    case BUDGET -> "Highest budget";
                    case DEADLINE -> "Deadline soonest";
                    case MATCH_COUNT -> "Closest skill match";
                };
            }
            public GigSortOrder fromString(String value) { throw new UnsupportedOperationException(); }
        });
        sortBox.setAccessibleText("Sort projects");
        sortBox.setOnAction(e -> { if (ready) run(this::loadSearch); });

        var search = new Button("Search");
        search.setOnAction(e -> run(this::loadSearch));
        keywordField.setOnAction(e -> search.fire());
        HBox.setHgrow(keywordField, Priority.ALWAYS);
        var searchRow = new HBox(8, keywordField, search);
        var title = new Label("Browse gigs");
        var kicker = new Label("STUDENT OPPORTUNITIES");
        kicker.getStyleClass().add("page-kicker");
        title.getStyleClass().add("market-title");
        var intro = new Label("Discover projects that match your portfolio skills.");
        intro.getStyleClass().add("market-intro");
        intro.setWrapText(true);
        var mast = new VBox(9, kicker, title, intro, searchRow);
        mast.getStyleClass().add("market-mast");
        VBox.setMargin(searchRow, new Insets(6,0,0,0));

        var filters = new javafx.scene.control.ToggleButton("Filters");
        filters.getStyleClass().add("filter-toggle");
        var apply = new Button("Apply filters");
        apply.setOnAction(e -> search.fire());
        var clear = new Button("Clear filters");
        clear.getStyleClass().add("secondary");
        clear.setOnAction(e -> {
            keywordField.clear(); categoryField.clear(); budgetMinField.clear(); budgetMaxField.clear();
            search.fire();
        });
        var options = new FlowPane(10, 8, field("Category", categoryField), field("Minimum budget", budgetMinField),
                field("Maximum budget", budgetMaxField), apply, clear);
        options.getStyleClass().add("panel");
        options.setAlignment(javafx.geometry.Pos.BOTTOM_LEFT);
        options.visibleProperty().bind(filters.selectedProperty());
        options.managedProperty().bind(options.visibleProperty());
        var portfolio = new Button("Edit portfolio");
        portfolio.getStyleClass().add("secondary");
        portfolio.setOnAction(e -> nav.go(new ProfileScreen(nav, config)));
        var tools = new FlowPane(8, 8, filters, sortBox, portfolio);
        resultCount.getStyleClass().add("market-count");
        return new VBox(14, mast, tools, options, resultCount, cards);
    }

    private Label heading(String text) {
        var label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    private VBox field(String text, javafx.scene.control.Control control) {
        var label = new Label(text);
        label.setLabelFor(control);
        return new VBox(3, label, control);
    }

    private void loadBrowse() {
        render(config.gigs().browseGigs());
    }

    private void loadSearch() {
        render(config.gigs().searchGigs(emptyToNull(keywordField.getText()), emptyToNull(categoryField.getText()),
                parseDecimal(budgetMinField.getText()), parseDecimal(budgetMaxField.getText()), sortBox.getValue()));
    }

    private void render(List<GigDetails> gigs) {
        cards.getChildren().clear();
        resultCount.setText(gigs.isEmpty() ? "No matching gigs. Try changing your filters."
                : gigs.size() + (gigs.size() == 1 ? " project found" : " projects found"));
        for (var gig : gigs) {
            var art = new gigverse.ui.ProjectArt(gigverse.ui.ProjectArt.forCategory(gig.category()), 168);
            var category = new Label(gig.category());
            category.getStyleClass().add("market-category");
            var cover = new javafx.scene.layout.StackPane(art, category);
            javafx.scene.layout.StackPane.setAlignment(category, javafx.geometry.Pos.BOTTOM_LEFT);
            javafx.scene.layout.StackPane.setMargin(category, new Insets(10));
            var clip = new javafx.scene.shape.Rectangle();
            clip.widthProperty().bind(cover.widthProperty());
            clip.heightProperty().bind(cover.heightProperty());
            clip.setArcWidth(16); clip.setArcHeight(16);
            cover.setClip(clip);
            var title = heading(gig.title());
            title.setWrapText(true);
            title.setMinHeight(48);
            var client = new Label("Posted by " + gig.clientName());
            client.getStyleClass().add("muted");
            var due = new Label("Due " + gig.deadline().format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH)));
            due.getStyleClass().add("muted");
            var number = java.text.NumberFormat.getNumberInstance(java.util.Locale.UK);
            var budget = heading(number.format(gig.budgetMin()) + " – " + number.format(gig.budgetMax()));
            var open = new Button("View brief");
            open.getStyleClass().add("secondary");
            open.setOnAction(e -> run(() -> showProject(config.gigs().selectGig(gig.gigId()))));
            var footer = new FlowPane(12, 6, new VBox(2, new Label("Project budget"), budget), open);
            footer.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            var info = new VBox(7, client, title, due, new javafx.scene.control.Separator(), footer);
            info.getStyleClass().add("card-copy");
            var card = new VBox(cover, info);
            card.prefWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(() -> {
                double width = cards.getWidth();
                int columns = Math.max(1, (int)((width + 12) / 268));
                return Math.max(200, Math.min(430, Math.floor((width - 12 * (columns - 1)) / columns)));
            }, cards.widthProperty()));
            card.getStyleClass().add("project-card");
            cards.getChildren().add(card);
        }
    }

    private void showProject(GigDetails gig) {
        var art = new gigverse.ui.ProjectArt(gigverse.ui.ProjectArt.forCategory(gig.category()), 150);
        var description = new TextArea(gig.description());
        description.setEditable(false);
        description.setWrapText(true);
        description.setPrefRowCount(4);
        String skills = String.join(", ", gig.requiredSkills() == null ? java.util.Set.of() : gig.requiredSkills());
        var meta = new Label("Project #" + gig.gigId() + "   ·   " + gig.category() + "   ·   " + gig.status());
        var client = new Label("Client   " + gig.clientName() + "   ·   Rating " + gig.clientAverageRating()
                + "   ·   Cancellations " + gig.clientCancellationCount());
        client.setWrapText(true);
        var terms = heading("Budget  " + gig.budgetMin() + " – " + gig.budgetMax());
        var skillLabel = new Label("Skills   " + (skills.isEmpty() ? "None specified" : skills));
        skillLabel.setWrapText(true);
        var bid = new Button("Place bid");
        bid.setOnAction(e -> {
            ((javafx.stage.Stage)bid.getScene().getWindow()).close();
            nav.go(new BidScreen(nav, config, gig.gigId()));
        });
        var content = new VBox(8, art, meta, terms, new Label("Due   " + gig.deadline()), client,
                skillLabel, heading("Project brief"), description, bid);
        content.setPrefWidth(480);
        var scroll = new javafx.scene.control.ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(Math.min(495, javafx.stage.Screen.getPrimary().getVisualBounds().getHeight() - 150));
        nav.showReport(gig.title(), scroll);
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
