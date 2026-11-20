package gigverse.ui.screens;

import gigverse.bl.dto.MilestoneData;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;

public class MilestonesScreen extends Screen {

    private final AppConfig config;
    private final Label statusLabel = new Label();

    public MilestonesScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected Parent buildContent() {
        TextField contractIdField = new TextField();
        contractIdField.setPromptText("Contract ID");
        TextField titleField = new TextField();
        TextArea descriptionField = new TextArea();
        descriptionField.setPrefRowCount(3);
        TextField dueDateField = new TextField();
        dueDateField.setPromptText("YYYY-MM-DD");
        TextField amountField = new TextField();

        Button addButton = new Button("Add milestone");
        addButton.setOnAction(e -> run(() -> {
            Long contractId = parseLong(contractIdField.getText());
            MilestoneData data = new MilestoneData(
                    titleField.getText(),
                    descriptionField.getText(),
                    parseDate(dueDateField.getText()),
                    parseDecimal(amountField.getText())
            );
            BigDecimal remaining = config.contracts().addMilestone(contractId, data);
            statusLabel.setText("Milestone added. Remaining amount: " + remaining);
            titleField.clear();
            descriptionField.clear();
            dueDateField.clear();
            amountField.clear();
        }));

        Button proposeButton = new Button("Propose milestones");
        proposeButton.setOnAction(e -> run(() -> {
            config.contracts().proposeMilestones(parseLong(contractIdField.getText()));
            statusLabel.setText("Milestones proposed.");
        }));

        Button reviewButton = new Button("Review proposed");
        reviewButton.setOnAction(e -> run(() -> {
            config.contracts().reviewProposedMilestones(parseLong(contractIdField.getText()));
            statusLabel.setText("Proposed milestones ready for review.");
        }));

        Button agreeButton = new Button("Agree milestones");
        agreeButton.setOnAction(e -> run(() -> {
            config.contracts().agreeMilestones(parseLong(contractIdField.getText()));
            statusLabel.setText("Milestones agreed.");
        }));

        Button backButton = new Button("Back");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Contract ID"), contractIdField);
        form.addRow(1, new Label("Title"), titleField);
        form.addRow(2, new Label("Description"), descriptionField);
        form.addRow(3, new Label("Due date"), dueDateField);
        form.addRow(4, new Label("Amount"), amountField);

        HBox actions = new HBox(8, addButton, proposeButton, reviewButton, agreeButton, backButton);

        VBox root = new VBox(10,
                new Label("Milestones"),
                form,
                actions,
                statusLabel
        );
        root.setPadding(new Insets(16));
        return root;
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return LocalDate.parse(value.trim());
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return new BigDecimal(value.trim());
    }
}
