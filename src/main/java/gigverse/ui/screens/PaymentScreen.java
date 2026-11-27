package gigverse.ui.screens;

import gigverse.bl.dto.PaymentSummary;
import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;

public class PaymentScreen extends Screen {

    private final AppConfig config;
    private final TextArea detailsArea = new TextArea();
    private final Label statusLabel = new Label();
    private final Hyperlink checkoutLink = new Hyperlink();

    public PaymentScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected Parent buildContent() {
        ContractMilestones picker = new ContractMilestones(config.contracts(), nav);
        picker.onMilestoneChange(() -> {
            detailsArea.clear();
            checkoutLink.setVisible(false);
            checkoutLink.setManaged(false);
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
        checkout.setOnAction(e -> run(() -> {
            detailsArea.clear();
            checkoutLink.setVisible(false);
            checkoutLink.setManaged(false);
            showCheckoutInfo(config.payments().startCheckout(picker.milestoneId()));
        }));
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
        checkoutLink.setWrapText(true);
        checkoutLink.setMaxWidth(Double.MAX_VALUE);
        checkoutLink.setVisible(false);
        checkoutLink.setManaged(false);

        VBox root = new VBox(10,
                new Label("Approve and Pay"),
                picker, loadButton, revise, checkout,
                approveButton,
                statusLabel,
                new Label("Details"),
                checkoutLink,
                detailsArea,
                backButton
        );
        if (config.payments().isMock()) root.getChildren().add(root.getChildren().indexOf(approveButton), card);
        root.setPadding(new Insets(16));
        return root;
    }

    private void showCheckoutInfo(String checkoutInfo) {
        String marker = "Checkout URL: ";
        int markerIndex = checkoutInfo.indexOf(marker);
        if (markerIndex < 0) {
            detailsArea.setText(checkoutInfo);
            checkoutLink.setVisible(false);
            checkoutLink.setManaged(false);
            return;
        }

        int urlStart = markerIndex + marker.length();
        int urlEnd = checkoutInfo.indexOf('\n', urlStart);
        if (urlEnd < 0) urlEnd = checkoutInfo.length();
        String paymentUrl = checkoutInfo.substring(urlStart, urlEnd).trim();
        if (paymentUrl.isEmpty()) {
            throw new IllegalStateException("Safepay did not provide a checkout URL.");
        }

        detailsArea.setText((checkoutInfo.substring(0, markerIndex)
                + checkoutInfo.substring(urlEnd)).trim());
        checkoutLink.setText(paymentUrl);
        checkoutLink.setOnAction(e -> run(() -> openPaymentPage(paymentUrl)));
        checkoutLink.setManaged(true);
        checkoutLink.setVisible(true);
        nav.showCheckoutLink(paymentUrl, () -> run(() -> openPaymentPage(paymentUrl)));
    }

    private void openPaymentPage(String paymentUrl) {
        if (!Desktop.isDesktopSupported()
                || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            throw new IllegalStateException("This device cannot open a browser automatically. Copy the checkout URL into your browser.");
        }
        try {
            Desktop.getDesktop().browse(URI.create(paymentUrl));
        } catch (IOException e) {
            throw new IllegalStateException("Unable to open the Safepay payment page: " + e.getMessage(), e);
        }
    }

    private String formatSummary(PaymentSummary summary) {
        return "Milestone #" + summary.milestoneId()
                + "\nTitle: " + summary.milestoneTitle()
                + "\nAmount: " + summary.amount()
                + "\nDeliverable: " + summary.deliverable() + "\nNotes: " + (summary.notes() == null ? "" : summary.notes())
                + "\nStatus: " + summary.status();
    }
}
