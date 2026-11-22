package gigverse.ui.screens;

import gigverse.bl.dto.PaymentSummary;
import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

public class PaymentScreen extends Screen {

    private final AppConfig config;
    private final TextArea detailsArea = new TextArea();
    private final Label statusLabel = new Label();

    public PaymentScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected Parent buildContent() {
        ContractMilestones picker = new ContractMilestones(config.contracts());
        picker.onMilestoneChange(() -> {
            detailsArea.clear();
            statusLabel.setText("");
        });
        Button loadButton = new Button("Review submitted work");
        loadButton.setOnAction(e -> run(() -> {
            PaymentSummary summary = config.payments().openSubmittedMilestone(picker.milestoneId());
            detailsArea.setText(formatSummary(summary));
            statusLabel.setText("");
        }));
        Button revise = new Button("Request changes");
        revise.setOnAction(e -> run(() -> {
            config.payments().requestRevision(picker.milestoneId());
            picker.refresh();
            detailsArea.clear();
            nav.success("Changes requested.");
        }));
        Button checkout = new Button("Start / reopen checkout");
        checkout.setOnAction(e -> run(() ->
                detailsArea.setText(config.payments().startCheckout(picker.milestoneId()))));
        var card = new javafx.scene.control.ComboBox<String>();
        card.getItems().addAll("Approved demo card", "Declined demo card (0000)");
        card.getSelectionModel().selectFirst();
        Button approveButton = new Button("Confirm payment / retry payout");
        approveButton.setOnAction(e -> run(() -> {
            config.payments().approveAndPay(picker.milestoneId(), card.getSelectionModel().getSelectedIndex() == 1);
            picker.refresh();
            detailsArea.clear();
            nav.success("Payment recorded and sandbox payout processed.");
        }));

        Button backButton = new Button("Back");
        backButton.getStyleClass().add("secondary");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        detailsArea.setPrefRowCount(6);
        detailsArea.setEditable(false);
        detailsArea.setWrapText(true);

        VBox root = new VBox(10,
                new Label("Approve and Pay"),
                picker, loadButton, revise, checkout,
                approveButton,
                statusLabel,
                new Label("Details"),
                detailsArea,
                backButton
        );
        if (config.payments().isMock()) root.getChildren().add(root.getChildren().indexOf(approveButton), card);
        root.setPadding(new Insets(16));
        return root;
    }

    private String formatSummary(PaymentSummary summary) {
        return "Milestone #" + summary.milestoneId()
                + "\nTitle: " + summary.milestoneTitle()
                + "\nAmount: " + summary.amount()
                + "\nDeliverable: " + summary.deliverable() + "\nNotes: " + (summary.notes() == null ? "" : summary.notes())
                + "\nStatus: " + summary.status();
    }
}
