package gigverse.ui.screens;

import gigverse.bl.domain.ContractStatus;
import gigverse.bl.domain.GigStatus;
import gigverse.bl.dto.GigDetails;
import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.math.BigDecimal;

public class DashboardScreen extends Screen {
    private final AppConfig config;

    public DashboardScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override protected Parent buildContent() {
        nav.openWorkspace(config);
        int hour = java.time.LocalTime.now().getHour();
        String greeting = hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
        var title = DeskLayout.text(greeting + ", " + nav.accountName().split(" ", 2)[0], "page-title");
        var stats = new GridPane();
        stats.setHgap(12);
        stats.setVgap(12);
        stats.widthProperty().addListener((obs, old, width) -> arrangeStats(stats, width.doubleValue()));
        var tasks = DeskLayout.panel("Needs your attention");
        var active = DeskLayout.panel("Active contracts");
        run(() -> {
            var user = config.session().currentUserId();
            var contracts = config.contracts().myContracts();
            var gigs = config.gigs().myGigs();
            var profile = config.profile().getPortfolio();
            long count = contracts.stream().filter(c -> c.status() == ContractStatus.ACTIVE).count();
            var earned = contracts.stream().filter(c -> user.equals(c.freelancerId()))
                    .map(c -> c.paidTotal()).reduce(BigDecimal.ZERO, BigDecimal::add);
            var offers = config.gigs().myBids();
            long pending = offers.stream().filter(b -> b.endsWith(" | PENDING")).count();
            stats.getChildren().addAll(stat("Active contracts", Long.toString(count), "Across both roles"),
                    stat("Bids awaiting reply", Long.toString(pending), "Your proposals"),
                    stat("Approved earnings", DeskLayout.money(earned), "Across all contracts"),
                    stat("Freelancer rating", profile == null || profile.getRatingCount() == 0 ? "—" :
                            String.format(java.util.Locale.ENGLISH, "%.1f", profile.getAverageRating()),
                            profile == null ? "No reviews yet" : profile.getRatingCount() + " reviews"));
            arrangeStats(stats, 1000);
            for (var c : contracts) {
                Runnable open = () -> nav.go(new ContractScreen(nav, config, c.contractId()));
                if (c.status() == ContractStatus.ACTIVE) active.getChildren().add(row(c.title(), DeskLayout.money(c.agreedAmount())
                        + "   /   Due " + c.deadline(), "Open", open));
                if (c.status() == ContractStatus.PENDING_AGREEMENT && user.equals(c.freelancerId())) {
                    tasks.getChildren().add(row(c.title(), "Contract awaiting your confirmation", "Review", open));
                }
                if (c.status() == ContractStatus.ACTIVE && !user.equals(c.freelancerId())) {
                    for (var m : config.contracts().milestones(c.contractId())) {
                        if (m.status() == gigverse.bl.domain.MilestoneStatus.SUBMITTED)
                            tasks.getChildren().add(row(m.title(), c.title() + "   /   Submitted", "Review",
                                    () -> nav.go(new PaymentScreen(nav, config, c.contractId(), m.id()))));
                    }
                }
            }
            for (var gig : gigs) if (gig.status() == GigStatus.OPEN && gig.pendingBids() > 0)
                tasks.getChildren().add(row(gig.title(), gig.pendingBids() + " bids awaiting review", "View bids",
                        () -> nav.go(new BidsReviewScreen(nav, config, gig.gigId()))));
            if (tasks.getChildren().size() == 1) tasks.getChildren().add(DeskLayout.text("You’re caught up. New bids, agreements and submissions will appear here.", "muted"));
            if (active.getChildren().size() == 1) active.getChildren().add(DeskLayout.text("Confirmed contracts appear here with their budget and deadline.", "muted"));
        });
        var post = new Button("Post a gig");
        post.setOnAction(e -> nav.go(new PostGigScreen(nav, config)));
        var head = new BorderPane();
        head.setLeft(title);
        head.setRight(post);
        var root = new VBox(18, head, stats, DeskLayout.columns(tasks, active, 57, 660));
        if (config.isDevelopmentEnrollment()) root.getChildren().add(DeskLayout.text("Demo mode · Enrollment checks are disabled.", "warning"));
        return root;
    }

    private void arrangeStats(GridPane grid, double width) {
        int columns = width < 710 ? 2 : 4;
        grid.getColumnConstraints().clear();
        for (int i = 0; i < columns; i++) {
            var col = new ColumnConstraints();
            col.setPercentWidth(100.0 / columns);
            grid.getColumnConstraints().add(col);
        }
        for (int i = 0; i < grid.getChildren().size(); i++) {
            GridPane.setConstraints(grid.getChildren().get(i), i % columns, i / columns);
        }
    }

    private VBox stat(String name, String value, String note) {
        var box = new VBox(6, DeskLayout.text(name, "field-caption"), DeskLayout.text(value, "metric"), DeskLayout.text(note, "muted"));
        box.getStyleClass().add("panel");
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private static HBox row(String title, String description, String action, Runnable handler) {
        var copy = new VBox(4, DeskLayout.text(title, "field-caption"), DeskLayout.text(description, "muted"));
        copy.setMinWidth(0);
        copy.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(copy, Priority.ALWAYS);
        var button = new Button(action);
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.getStyleClass().add("secondary");
        button.setOnAction(e -> handler.run());
        var row = new HBox(12, copy, button);
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        row.getStyleClass().add("ledger-row");
        return row;
    }

    public static final class MyGigs extends Screen {
        private final AppConfig config;
        public MyGigs(Navigator nav, AppConfig config) { super(nav); this.config = config; }

        @Override protected Parent buildContent() {
            var current = DeskLayout.panel("Current projects");
            var past = DeskLayout.panel("Past projects");
            var post = new Button("Post a gig");
            post.setOnAction(e -> nav.go(new PostGigScreen(nav, config)));
            run(() -> {
                for (GigDetails gig : config.gigs().myGigs()) {
                    var panel = gig.status() == GigStatus.OPEN || gig.status() == GigStatus.IN_PROGRESS ? current : past;
                    panel.getChildren().add(row(gig.title(), gig.category() + "   /   Due " + gig.deadline(), "View bids",
                            () -> nav.go(new BidsReviewScreen(nav, config, gig.gigId()))));
                }
                if (current.getChildren().size() == 1) current.getChildren().add(DeskLayout.text("Your open gigs appear here.", "muted"));
                if (past.getChildren().size() == 1) past.getChildren().add(DeskLayout.text("Completed, expired and cancelled gigs appear here.", "placeholder-note"));
            });
            return new VBox(16, DeskLayout.text("My gigs", "page-title"), post, current, past);
        }
    }

    public static final class MyBids extends Screen {
        private final AppConfig config;
        public MyBids(Navigator nav, AppConfig config) { super(nav); this.config = config; }

        @Override protected Parent buildContent() {
            var proposals = DeskLayout.panel("Your proposals");
            run(() -> {
                var bids = config.gigs().myBids();
                bids.forEach(b -> proposals.getChildren().add(DeskLayout.text(b, "ledger-row")));
                if (bids.isEmpty()) proposals.getChildren().add(DeskLayout.text("Your bids appear here after you send a proposal.", "muted"));
            });
            var browse = new Button("Browse gigs");
            browse.setOnAction(e -> nav.go(new BrowseGigsScreen(nav, config)));
            return new VBox(16, DeskLayout.text("My bids", "page-title"), proposals, browse);
        }
    }
}
