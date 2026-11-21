package gigverse.ui.screens;

import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import gigverse.ui.Theme;
import javafx.geometry.Insets;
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
        var dialog = new javafx.scene.control.Dialog<Void>();
        dialog.setTitle(title);
        var report = new javafx.scene.control.TextArea(text);
        report.setEditable(false);
        report.setPrefSize(640, 380);
        dialog.getDialogPane().setContent(report);
        dialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);
        dialog.showAndWait();
    }

    @Override
    protected Parent buildContent() {
        Label title = new Label("Your GigVerse workspace");
        Theme.styleTitle(title);
        Label hint = new Label("Post work, discover opportunities, and move accepted bids through payment.");
        Theme.styleSubtitle(hint);
        Label developmentWarning = new Label("DEVELOPMENT MODE: NUST/FAST enrollment was not verified.");
        Theme.styleWarning(developmentWarning);

        Button profileButton = new Button("Profile / Portfolio");
        profileButton.setOnAction(e -> nav.go(new ProfileScreen(nav, config)));

        Button postGigButton = new Button("Post Gig");
        postGigButton.setOnAction(e -> nav.go(new PostGigScreen(nav, config)));

        Button browseGigsButton = new Button("Browse / Search Gigs");
        browseGigsButton.setOnAction(e -> nav.go(new BrowseGigsScreen(nav, config)));

        Button myWork = new Button("My Gigs / My Bids");
        myWork.setOnAction(e -> run(() -> {
            var gigs = config.gigs().myGigs().stream()
                    .map(g -> "#" + g.gigId() + "  " + g.title() + " | " + g.status()).toList();
            showReport("My Gigs / My Bids", "My gigs\n" + String.join("\n", gigs)
                    + "\n\nMy bids\n" + String.join("\n", config.gigs().myBids()));
        }));
        var employees = new javafx.scene.control.MenuItem("University Employees (D4)");
        employees.setOnAction(e -> {
            var manager = new gigverse.employee.EmployeeManager();
            manager.loadSampleData();
            showReport("University employees", manager.report());
        });
        var help = new javafx.scene.control.MenuButton("Help", null, employees);

        Button reviewBidsButton = new Button("Review Bids");
        reviewBidsButton.setOnAction(e -> nav.go(new BidsReviewScreen(nav, config)));

        Button contractButton = new Button("Contract");
        contractButton.setOnAction(e -> nav.go(new ContractScreen(nav, config)));

        Button milestonesButton = new Button("Milestones");
        milestonesButton.setOnAction(e -> nav.go(new MilestonesScreen(nav, config)));

        Button submitWorkButton = new Button("Submit Work");
        submitWorkButton.setOnAction(e -> nav.go(new SubmitWorkScreen(nav, config)));

        Button paymentButton = new Button("Payments");
        paymentButton.setOnAction(e -> nav.go(new PaymentScreen(nav, config)));

        Button reviewButton = new Button("Submit Review");
        reviewButton.setOnAction(e -> nav.go(new ReviewScreen(nav, config)));

        Button logoutButton = new Button("Logout");
        logoutButton.setOnAction(e -> run(() -> {
            config.session().end();
            nav.go(new LoginScreen(nav, config));
        }));

        GridPane cards = new GridPane();
        cards.setHgap(14);
        cards.setVgap(14);
        Button[] buttons = {profileButton, postGigButton, browseGigsButton, reviewBidsButton,
                contractButton, milestonesButton, submitWorkButton, paymentButton, reviewButton, myWork};
        for (int i = 0; i < buttons.length; i++) {
            Button button = buttons[i];
            button.setMinHeight(76);
            button.setWrapText(true);
            button.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(button, javafx.scene.layout.Priority.ALWAYS);
            cards.add(button, i % 3, i / 3);
        }

        VBox heading = config.isDevelopmentEnrollment()
                ? new VBox(6, title, hint, developmentWarning)
                : new VBox(6, title, hint);
        VBox logoutBox = new VBox(logoutButton);
        logoutBox.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(24, heading, cards, help, logoutBox);
        root.setPadding(new Insets(28));
        return root;
    }
}
