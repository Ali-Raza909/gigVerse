package gigverse.ui.screens;

import gigverse.bl.dto.BidView;
import gigverse.bl.dto.ContractSummary;
import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BidsReviewScreen extends Screen {

    private final AppConfig config;
    private final ListView<String> bidsList = new ListView<>();
    private final TextArea detailsArea = new TextArea();
    private final Label statusLabel = new Label();
    private final List<BidView> currentBids = new ArrayList<>();

    private final Long initialGig;
    public BidsReviewScreen(Navigator nav, AppConfig config) {
        this(nav, config, null);
    }

    public BidsReviewScreen(Navigator nav, AppConfig config, Long initialGig) {
        super(nav);
        this.config = config;
        this.initialGig = initialGig;
    }

    @Override
    protected Parent buildContent() {
        TextField gigIdField = gigverse.ui.Inputs.integer();
        gigIdField.setPromptText("Gig ID");

        Button loadButton = new Button("Load bids");
        loadButton.setOnAction(e -> run(() -> {
            Long gigId = parseLong(gigIdField.getText());
            if (gigId == null) {
                statusLabel.setText("Enter a gig ID.");
                return;
            }
            currentBids.clear();
            currentBids.addAll(config.bids().openMyGig(gigId));
            renderList();
            detailsArea.clear();
            statusLabel.setText("Loaded " + currentBids.size() + " bid(s).");
        }));

        Button viewButton = new Button("View selected bid");
        viewButton.setOnAction(e -> run(() -> {
            BidView selected = getSelectedBid();
            if (selected == null) {
                statusLabel.setText("Select a bid from the list.");
                return;
            }
            BidView bid = config.bids().viewBid(selected.bidId());
            detailsArea.setText(formatBid(bid));
            statusLabel.setText("Showing bid #" + bid.bidId() + ".");
        }));

        Button acceptButton = new Button("Accept selected bid");
        acceptButton.setOnAction(e -> run(() -> {
            BidView selected = getSelectedBid();
            if (selected == null) {
                statusLabel.setText("Select a bid from the list.");
                return;
            }
            ContractSummary contract = config.bids().acceptBid(selected.bidId());
            detailsArea.setText(formatContract(contract));
            nav.success("Bid accepted. Contract #" + contract.contractId() + " created.");
            Long gigId = parseLong(gigIdField.getText());
            if (gigId != null) {
                currentBids.clear();
                currentBids.addAll(config.bids().openMyGig(gigId));
                renderList();
            }
        }));


        GridPane top = new GridPane();
        top.setHgap(8);
        top.setVgap(8);
        top.getStyleClass().add("form-panel");
        top.addRow(0, new Label("My Gig ID"), gigIdField, loadButton);

        bidsList.setPrefHeight(160);
        detailsArea.setPrefRowCount(8);
        detailsArea.setEditable(false);
        detailsArea.setWrapText(true);

        HBox actions = new HBox(8, viewButton, acceptButton);

        VBox root = new VBox(10,
                gigverse.ui.Theme.pageHeading("Client workspace", "Review bids", "Compare offers and select the collaborator who fits the work."),
                top,
                new Label("Bids"),
                bidsList,
                actions,
                statusLabel,
                new Label("Details"),
                detailsArea
        );
        root.setPadding(new Insets(16));
        root.setSpacing(16);
        root.getStyleClass().add("workspace-sheet");
        if (initialGig != null) {
            gigIdField.setText(initialGig.toString());
            loadButton.fire();
        }
        return root;
    }

    private void renderList() {
        List<String> items = currentBids.stream()
                .map(b -> "#" + b.bidId() + " | " + b.freelancerName()
                        + " | rating " + b.freelancerRating()
                        + " | amount " + b.amount()
                        + " | " + b.deliveryDays() + " days"
                        + " | " + b.status())
                .collect(Collectors.toList());
        bidsList.getItems().setAll(items);
        if (items.isEmpty()) {
            detailsArea.setText("No bids found for this gig.");
        }
    }

    private BidView getSelectedBid() {
        int index = bidsList.getSelectionModel().getSelectedIndex();
        if (index < 0 || index >= currentBids.size()) {
            return null;
        }
        return currentBids.get(index);
    }

    private String formatBid(BidView bid) {
        return "Bid #" + bid.bidId()
                + "\nFreelancer: " + bid.freelancerName()
                + "\nRating: " + bid.freelancerRating()
                + "\nAmount: " + bid.amount()
                + "\nDelivery days: " + bid.deliveryDays()
                + "\nStatus: " + bid.status();
    }

    private String formatContract(ContractSummary contract) {
        return "Contract #" + contract.contractId()
                + "\nBid ID: " + contract.bidId()
                + "\nGig ID: " + contract.gigId()
                + "\nStatus: " + contract.status()
                + "\nAgreed amount: " + contract.agreedAmount()
                + "\nDeadline: " + contract.deadline();
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }
}
