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
    private final VBox cards = new VBox(10);
    private final VBox brief = DeskLayout.panel("Project brief");
    private final Label skillsLine = DeskLayout.text("", "page-copy");
    private java.util.Set<String> skills = java.util.Set.of();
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
            sortBox.setValue(GigSortOrder.DEADLINE);
        }
        run(() -> {
            var portfolio = config.profile().getPortfolio();
            if (portfolio != null) skills = portfolio.getSkills().stream().map(s -> s.getName()).collect(java.util.stream.Collectors.toSet());
            skillsLine.setText(skills.isEmpty() ? "Add portfolio skills to see matching work." : "Matched to your skills: " + String.join(", ", new java.util.TreeSet<>(skills)));
            if (portfolio == null || portfolio.getSkills().isEmpty()) {
                resultCount.setText("Add a skill to your portfolio to find matching gigs.");
            } else if (!initialQuery.isEmpty()) {
                ready = true;
                keywordField.setText(initialQuery);
                loadSearch();
            } else {
                ready = true;
                loadSearch();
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
        var mast = new VBox(9, DeskLayout.text("Browse gigs", "page-title"), skillsLine, searchRow);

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
        brief.getChildren().add(DeskLayout.text("Select a gig to read the brief.", "muted"));
        return new VBox(14, mast, tools, options, resultCount, DeskLayout.columns(cards, brief, 54, 660));
    }

    private Label heading(String text) {
        var label = DeskLayout.text(text, "section-title");
        return label;
    }

    private VBox field(String text, javafx.scene.control.Control control) {
        var label = new Label(text);
        label.setLabelFor(control);
        return new VBox(3, label, control);
    }

    private void loadSearch() {
        if (!ready) return;
        var minimum = parseDecimal(budgetMinField.getText());
        var maximum = parseDecimal(budgetMaxField.getText());
        if (minimum != null && maximum != null && minimum.compareTo(maximum) > 0) {
            nav.error("Minimum budget must be less than or equal to maximum budget.");
            return;
        }
        render(config.gigs().searchGigs(emptyToNull(keywordField.getText()), emptyToNull(categoryField.getText()),
                minimum, maximum, sortBox.getValue()));
    }

    private void render(List<GigDetails> gigs) {
        cards.getChildren().clear();
        resultCount.setText(gigs.isEmpty() ? "No matching gigs. Try changing your filters."
                : gigs.size() + (gigs.size() == 1 ? " project found" : " projects found"));
        brief.getChildren().setAll(heading("Project brief"));
        if (gigs.isEmpty()) {
            brief.getChildren().add(DeskLayout.text("Select a gig to read the brief.", "muted"));
            return;
        }
        var group = new javafx.scene.control.ToggleGroup();
        for (var gig : gigs) {
            var select = new javafx.scene.control.RadioButton();
            select.setToggleGroup(group);
            select.setAccessibleText(gig.title());
            var card = DeskLayout.choice(select, gig.title(), DeskLayout.text(gig.clientName() + "   ·   " + gig.category(), "muted"),
                    DeskLayout.text(gig.description(), "page-copy"),
                    DeskLayout.text(String.join("   ·   ", gig.requiredSkills()), "category-label"),
                    DeskLayout.text(DeskLayout.money(gig.budgetMin()) + " to " + DeskLayout.money(gig.budgetMax())
                            + "   /   Due " + gig.deadline(), "field-caption"));
            select.selectedProperty().addListener((obs, old, chosen) -> {
                if (chosen) showProject(gig);
            });
            cards.getChildren().add(card);
            if (group.getSelectedToggle() == null) select.setSelected(true);
        }
    }

    private void showProject(GigDetails gig) {
        long matches = gig.requiredSkills().stream().filter(skills::contains).count();
        var bid = new Button("Place a bid");
        bid.setMaxWidth(Double.MAX_VALUE);
        bid.setOnAction(e -> run(() -> {
            config.gigs().selectGig(gig.gigId());
            nav.go(new BidScreen(nav, config, gig.gigId()));
        }));
        brief.getChildren().setAll(heading(gig.title()), DeskLayout.text(gig.status().toString(), "status-pill"),
                DeskLayout.text(gig.clientName() + "   ·   " + gig.clientAverageRating() + " rating   /   "
                        + gig.clientCancellationCount() + " cancellations", "muted"), new javafx.scene.control.Separator(),
                heading("The brief"), DeskLayout.text(gig.description(), "page-copy"),
                DeskLayout.text("Budget", "field-caption"), heading(DeskLayout.money(gig.budgetMin()) + " to " + DeskLayout.money(gig.budgetMax())),
                DeskLayout.text("Bids so far   " + gig.bidCount(), "page-copy"),
                DeskLayout.text("Delivery deadline   " + gig.deadline(), "page-copy"),
                DeskLayout.text("Your skill match   " + matches + " of " + gig.requiredSkills().size(), "page-copy"),
                bid, DeskLayout.text("One bid per student on each gig.", "muted"));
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
