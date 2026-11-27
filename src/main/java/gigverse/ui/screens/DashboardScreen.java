package gigverse.ui.screens;

import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import gigverse.ui.Theme;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class DashboardScreen extends Screen {

    private final AppConfig config;

    public DashboardScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    private void showReport(String title, String text) {
        var report = new javafx.scene.control.TextArea(text);
        report.setEditable(false);
        report.setPrefSize(560, 300);
        nav.showReport(title, report);
    }

    @Override
    protected Parent buildContent() {
        nav.openWorkspace(config);
        var title = new Label("Welcome back, " + nav.accountName().split(" ", 2)[0]);
        Theme.styleTitle(title);
        var lead = new Label("Manage your projects, review bids, and track work through delivery.");
        Theme.styleSubtitle(lead);
        var post = new Button("+  Post a project");
        post.setOnAction(e -> nav.go(new PostGigScreen(nav, config)));
        var head = new javafx.scene.layout.BorderPane(new VBox(4, title, lead));
        head.setRight(post);
        javafx.scene.layout.BorderPane.setAlignment(post, Pos.CENTER_RIGHT);

        var stats = new javafx.scene.layout.HBox(10);
        var tabs = new javafx.scene.control.TabPane();
        tabs.setTabClosingPolicy(javafx.scene.control.TabPane.TabClosingPolicy.UNAVAILABLE);
        var projects = new VBox(8);
        var completed = new VBox(8);
        var bids = new VBox(8);
        tabs.getTabs().addAll(new javafx.scene.control.Tab("Active projects", projects),
                new javafx.scene.control.Tab("Past projects", completed), new javafx.scene.control.Tab("My bids", bids));
        run(() -> {
            var gigs = config.gigs().myGigs();
            var offers = config.gigs().myBids();
            for (var gig : gigs) {
                boolean active = gig.status() == gigverse.bl.domain.GigStatus.OPEN
                        || gig.status() == gigverse.bl.domain.GigStatus.IN_PROGRESS;
                (active ? projects : completed).getChildren().add(projectRow(gig));
            }
            stats.getChildren().addAll(stat("Active projects", projects.getChildren().size()),
                    stat("Past projects", completed.getChildren().size()), stat("Bids placed", offers.size()));
            if (projects.getChildren().isEmpty()) projects.getChildren().add(empty(
                    "Post your first project", "Describe the work and invite bids from students with matching skills.",
                    "Create project", () -> nav.go(new PostGigScreen(nav, config)), "campaign"));
            if (completed.getChildren().isEmpty()) completed.getChildren().add(new Label("Completed, expired and cancelled projects appear here."));
            offers.forEach(bid -> bids.getChildren().add(new Label(bid)));
            if (offers.isEmpty()) bids.getChildren().add(empty("Find a project to bid on",
                    "Browse work that matches your portfolio skills.", "Browse gigs",
                    () -> nav.go(new BrowseGigsScreen(nav, config)), "identity"));
        });
        var employees = new javafx.scene.control.Hyperlink("University employee directory");
        employees.setOnAction(e -> {
            var manager = new gigverse.employee.EmployeeManager();
            manager.loadSampleData();
            showReport("University employees", manager.report());
        });
        var root = new VBox(17, head, stats, tabs, employees);
        if (config.isDevelopmentEnrollment()) {
            var warning = new Label("Development mode · University enrollment checks are disabled.");
            Theme.styleWarning(warning);
            root.getChildren().add(warning);
        }
        return root;
    }

    private VBox stat(String text, int value) {
        var number = new Label(Integer.toString(value));
        number.getStyleClass().add("metric");
        var box = new VBox(4, new Label(text), number);
        box.setPrefWidth(150);
        box.setMaxWidth(Double.MAX_VALUE);
        javafx.scene.layout.HBox.setHgrow(box, javafx.scene.layout.Priority.ALWAYS);
        box.getStyleClass().add("panel");
        return box;
    }

    private Parent projectRow(gigverse.bl.dto.GigDetails gig) {
        var thumb = new gigverse.ui.ProjectArt(gigverse.ui.ProjectArt.forCategory(gig.category()), 82);
        thumb.setPrefWidth(116);
        var name = new Label(gig.title());
        name.getStyleClass().add("section-title");
        name.setWrapText(true);
        var meta = new Label(gig.category() + "   ·   Due " + gig.deadline());
        var id = new Label(gig.status().name().replace('_',' ').toLowerCase(java.util.Locale.ROOT));
        id.getStyleClass().add("status-pill");
        var copy = new VBox(4, name, meta, id);
        copy.setMinWidth(0);
        javafx.scene.layout.HBox.setHgrow(copy, javafx.scene.layout.Priority.ALWAYS);
        var review = new Button("View bids");
        review.setOnAction(e -> nav.go(new BidsReviewScreen(nav, config, gig.gigId())));
        var budget = new Label(gig.budgetMin() + " – " + gig.budgetMax());
        budget.getStyleClass().add("account-name");
        var row = new javafx.scene.layout.HBox(16, thumb, copy, new VBox(8, budget, review));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("panel");
        return row;
    }

    private Parent empty(String heading, String description, String action, Runnable open, String art) {
        var image = new gigverse.ui.ProjectArt(art, 128);
        image.setPrefWidth(190);
        var title = new Label(heading);
        title.getStyleClass().add("section-title");
        var note = new Label(description);
        note.setWrapText(true);
        var button = new Button(action);
        button.setOnAction(e -> open.run());
        var copy = new VBox(9, title, note, button);
        copy.setAlignment(Pos.CENTER_LEFT);
        var row = new javafx.scene.layout.HBox(18, image, copy);
        row.getStyleClass().add("panel");
        return row;
    }
}
