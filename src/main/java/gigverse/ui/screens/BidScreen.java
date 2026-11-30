package gigverse.ui.screens;

import gigverse.bl.dto.BidData;
import gigverse.bl.dto.GigDetails;
import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;

public class BidScreen extends Screen {

    private final AppConfig config;
    private final Long gigId;
    private final Label gigInfo = new Label();
    private final Label message = new Label();

    public BidScreen(Navigator nav, AppConfig config, Long gigId) {
        super(nav);
        this.config = config;
        this.gigId = gigId;
    }

    @Override
    protected void onShow() {
        run(() -> {
            config.bids().startBid(gigId);
            GigDetails gig = config.gigs().selectGig(gigId);
            gigInfo.setText("Gig #" + gig.gigId() + " - " + gig.title()
                    + " | Budget: " + gig.budgetMin() + " - " + gig.budgetMax()
                    + " | Deadline: " + gig.deadline());
        });
    }

    @Override
    protected Parent buildContent() {
        TextField amountField = gigverse.ui.Inputs.decimal();
        TextField deliveryDaysField = gigverse.ui.Inputs.integer();
        TextArea proposalField = new TextArea();
        proposalField.setPrefRowCount(5);
        CheckBox confirmAboveBudget = new CheckBox("I confirm bidding above the gig budget (if applicable)");

        Button submitButton = new Button("Submit bid");
        submitButton.setOnAction(e -> run(() -> {
            BidData data = new BidData(
                    parseDecimal(amountField.getText()),
                    parseInt(deliveryDaysField.getText()),
                    proposalField.getText(),
                    confirmAboveBudget.isSelected()
            );
            config.bids().submitBid(data);
            nav.success("Bid submitted successfully.");
            amountField.clear();
            deliveryDaysField.clear();
            proposalField.clear();
            confirmAboveBudget.setSelected(false);
        }));

        Button backButton = new Button("Back");
        backButton.getStyleClass().add("secondary");
        backButton.setOnAction(e -> nav.go(new BrowseGigsScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Amount"), amountField);
        form.addRow(1, new Label("Delivery days"), deliveryDaysField);
        form.addRow(2, new Label("Proposal"), proposalField);
        form.addRow(3, new Label(""), confirmAboveBudget);
        form.getStyleClass().add("panel");

        VBox root = new VBox(10,
                gigverse.ui.Theme.pageHeading("Freelancer workspace", "Place a bid", "Make a clear offer with a realistic delivery date."),
                gigInfo,
                form,
                submitButton,
                message,
                backButton
        );
        root.setPadding(new Insets(16));
        root.setSpacing(16);
        root.getStyleClass().add("workspace-sheet");
        return root;
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return new BigDecimal(value.trim());
    }

    private int parseInt(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        return Integer.parseInt(value.trim());
    }
}
