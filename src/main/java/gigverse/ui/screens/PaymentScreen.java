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
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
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
        TextField milestoneIdField = new TextField();
        milestoneIdField.setPromptText("Milestone ID");
        TextField idempotencyKeyField = new TextField();
        idempotencyKeyField.setPromptText("Optional idempotency key");

        Button loadButton = new Button("Open submitted milestone");
        loadButton.setOnAction(e -> run(() -> {
            PaymentSummary summary = config.payments().openSubmittedMilestone(parseLong(milestoneIdField.getText()));
            detailsArea.setText(formatSummary(summary));
            statusLabel.setText("Payment summary loaded.");
        }));

        Button approveButton = new Button("Approve and pay");
        approveButton.setOnAction(e -> run(() -> {
            String key = idempotencyKeyField.getText();
            config.payments().approveAndPay(parseLong(milestoneIdField.getText()), key == null || key.isBlank() ? null : key.trim());
            statusLabel.setText("Milestone approved and payment processed.");
        }));

        Button backButton = new Button("Back");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Milestone ID"), milestoneIdField, loadButton);
        form.addRow(1, new Label("Idempotency key"), idempotencyKeyField);

        detailsArea.setPrefRowCount(6);
        detailsArea.setEditable(false);
        detailsArea.setWrapText(true);

        VBox root = new VBox(10,
                new Label("Approve and Pay"),
                form,
                approveButton,
                statusLabel,
                new Label("Details"),
                detailsArea,
                backButton
        );
        root.setPadding(new Insets(16));
        return root;
    }

    private String formatSummary(PaymentSummary summary) {
        return "Milestone #" + summary.milestoneId()
                + "\nTitle: " + summary.milestoneTitle()
                + "\nAmount: " + summary.amount()
                + "\nCheckout/Fee info: " + summary.feeAndCheckoutInfo();
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }
}
