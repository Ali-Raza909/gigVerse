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
    private final String initialQuery;
    private final TextField keywordField = new TextField();
    private final TextField categoryField = new TextField();
    private final TextField budgetMinField = new TextField();
    private final TextField budgetMaxField = new TextField();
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
                keywordField.setText(initialQuery);
                loadSearch();
            } else {
                loadBrowse();
            }
        });
    }

    @Override
    protected Parent buildContent() {
        keywordField.setPromptText("Keyword");
        categoryField.setPromptText("Category");
        budgetMinField.setPromptText("Min budget");
        budgetMaxField.setPromptText("Max budget");

        Button browseButton = new Button("Match my skills");
        browseButton.setOnAction(e -> run(this::loadBrowse));

        Button searchButton = new Button("Search");
        searchButton.setOnAction(e -> run(this::loadSearch));

        keywordField.setOnAction(e -> searchButton.fire());
        Button portfolio = new Button("Edit portfolio");
        portfolio.getStyleClass().add("secondary");
        portfolio.setOnAction(e -> nav.go(new ProfileScreen(nav, config)));
        var filters = new VBox(8, heading("Filters"), field("Keyword", keywordField), field("Category", categoryField),
                field("Minimum budget", budgetMinField), field("Maximum budget", budgetMaxField),
                field("Sort by", sortBox), searchButton, browseButton, portfolio);
        filters.getStyleClass().add("panel");
        filters.setMinWidth(152);
        filters.setPrefWidth(158);
        filters.setMaxWidth(158);
        filters.setMaxHeight(Region.USE_PREF_SIZE);
        browseButton.getStyleClass().add("secondary");
        var results = new VBox(12, resultCount, cards);
        results.setMinWidth(0);
        HBox.setHgrow(results, Priority.ALWAYS);
        var body = new HBox(16, filters, results);
        var title = new Label("Browse gigs");
        gigverse.ui.Theme.styleTitle(title);
        return new VBox(12, title, new Label("Find student projects that match your skills."), body);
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
            var art = new gigverse.ui.ProjectArt(gigverse.ui.ProjectArt.forCategory(gig.category()), 145);
            var title = heading(gig.title());
            title.setWrapText(true);
            title.setMinHeight(44);
            var open = new Button("View project");
            open.setOnAction(e -> run(() -> showProject(config.gigs().selectGig(gig.gigId()))));
            var category = new Label(gig.category());
            category.getStyleClass().add("category-label");
            var author = new Label(gig.clientName() + "   ·   Due " + gig.deadline());
            author.getStyleClass().add("muted");
            var budget = new Label("Budget  " + gig.budgetMin() + " – " + gig.budgetMax());
            budget.getStyleClass().add("account-name");
            var info = new VBox(8, category, title, author, new javafx.scene.control.Separator(), budget, open);
            info.getStyleClass().add("card-copy");
            var card = new VBox(art, info);
            card.prefWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(() -> {
                double width = cards.getWidth();
                int columns = Math.max(1, (int)((width + 12) / 230));
                return Math.max(190, Math.floor((width - 12 * (columns - 1)) / columns));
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
