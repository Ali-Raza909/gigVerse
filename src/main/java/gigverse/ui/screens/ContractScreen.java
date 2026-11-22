package gigverse.ui.screens;

import gigverse.bl.dto.ContractSummary;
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

public class ContractScreen extends Screen {

    private final AppConfig config;
    private final TextArea detailsArea = new TextArea();
    private final Label statusLabel = new Label();

    public ContractScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected Parent buildContent() {
        TextField bidIdField = new TextField();
        bidIdField.setPromptText("Accepted Bid ID");
        TextField contractIdField = new TextField();
        contractIdField.setPromptText("Contract ID");

        Button loadButton = new Button("Load by bid");
        loadButton.setOnAction(e -> run(() -> {
            Long bidId = parseLong(bidIdField.getText());
            ContractSummary summary = config.contracts().confirmBidAcceptance(bidId);
            if (summary.contractId() != null) {
                contractIdField.setText(summary.contractId().toString());
            }
            detailsArea.setText(formatSummary(summary));
            statusLabel.setText("Contract loaded.");
        }));

        Button confirmButton = new Button("Confirm contract");
        confirmButton.setOnAction(e -> run(() -> {
            Long contractId = parseLong(contractIdField.getText());
            config.contracts().confirmContract(contractId);
            nav.success("Contract confirmed.");
        }));

        Button backButton = new Button("Back");
        backButton.getStyleClass().add("secondary");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Bid ID"), bidIdField, loadButton);
        form.addRow(1, new Label("Contract ID"), contractIdField, confirmButton);

        detailsArea.setPrefRowCount(8);
        detailsArea.setEditable(false);
        detailsArea.setWrapText(true);

        VBox root = new VBox(10,
                new Label("Generate / Confirm Contract"),
                form,
                statusLabel,
                new Label("Details"),
                detailsArea,
                backButton
        );
        root.setPadding(new Insets(16));
        return root;
    }

    private String formatSummary(ContractSummary c) {
        return "Contract #" + c.contractId()
                + "\nBid ID: " + c.bidId()
                + "\nGig ID: " + c.gigId()
                + "\nStatus: " + c.status()
                + "\nAgreed amount: " + c.agreedAmount()
                + "\nDeadline: " + c.deadline();
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }
}
