package gigverse.ui.screens;

import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class DashboardScreen extends Screen {

    private final AppConfig config;

    public DashboardScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected Parent buildContent() {
        Label title = new Label("GigVerse Dashboard");
        Label hint = new Label("More use-case screens can be added from here.");

        Button profileButton = new Button("Profile / Portfolio");
        profileButton.setOnAction(e -> nav.go(new ProfileScreen(nav, config)));

        Button postGigButton = new Button("Post Gig");
        postGigButton.setOnAction(e -> nav.go(new PostGigScreen(nav, config)));

        Button browseGigsButton = new Button("Browse / Search Gigs");
        browseGigsButton.setOnAction(e -> nav.go(new BrowseGigsScreen(nav, config)));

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

        VBox root = new VBox(12, title, hint, profileButton, postGigButton, browseGigsButton, reviewBidsButton, contractButton, milestonesButton, submitWorkButton, paymentButton, reviewButton, logoutButton);
        root.setPadding(new Insets(20));
        return root;
    }
}
