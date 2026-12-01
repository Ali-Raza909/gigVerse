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
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;

public class MilestonesScreen extends Screen {

    private final AppConfig config;
    private final Label statusLabel = new Label();

    private final Long initialContract;
    private final Long initialMilestone;

    public MilestonesScreen(Navigator nav, AppConfig config) {
        this(nav, config, null, null);
    }

    MilestonesScreen(Navigator nav, AppConfig config, Long contract, Long milestone) {
        super(nav);
        this.config = config;
        initialContract = contract;
        initialMilestone = milestone;
    }

    @Override
    protected Parent buildContent() {
        ContractMilestones picker = new ContractMilestones(config.contracts(), nav);
        if (initialContract != null) picker.select(initialContract, initialMilestone);
        TextField titleField = new TextField();
        TextArea descriptionField = new TextArea();
        descriptionField.setPrefRowCount(3);
        var dueDateField = new javafx.scene.control.DatePicker();
        dueDateField.setEditable(true);
        dueDateField.setConverter(new javafx.util.converter.LocalDateStringConverter(
                java.time.format.DateTimeFormatter.ISO_LOCAL_DATE, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE));
        dueDateField.setPromptText("YYYY-MM-DD");
        TextField amountField = gigverse.ui.Inputs.decimal();

        Button addButton = new Button("Add milestone");
        addButton.setOnAction(e -> run(() -> {
            Long contractId = picker.contractId();
            MilestoneData data = new MilestoneData(
                    titleField.getText(),
                    descriptionField.getText(),
                    parseDate(dueDateField.getEditor().getText()),
                    parseDecimal(amountField.getText())
            );
            BigDecimal remaining = config.contracts().addMilestone(contractId, data);
            picker.refresh();
            nav.success("Milestone added. Remaining amount: " + remaining);
            titleField.clear();
            descriptionField.clear();
            dueDateField.setValue(null);
            dueDateField.getEditor().clear();
            amountField.clear();
        }));

        Button removeButton = new Button("Remove selected draft");
        removeButton.setOnAction(e -> run(() -> {
            config.contracts().removeDraft(picker.contractId(), picker.milestoneId());
            picker.refresh();
            nav.success("Draft removed.");
        }));

        Button proposeButton = new Button("Propose milestones");
        proposeButton.setOnAction(e -> run(() -> {
            config.contracts().proposeMilestones(picker.contractId());
            picker.refresh();
            nav.success("Milestones proposed.");
        }));

        Button reviewButton = new Button("Review proposed");
        reviewButton.setOnAction(e -> run(() -> {
            config.contracts().reviewProposedMilestones(picker.contractId());
            picker.refresh();
            statusLabel.setText("Proposed milestones ready for review.");
        }));

        Button agreeButton = new Button("Agree milestones");
        agreeButton.setOnAction(e -> run(() -> {
            config.contracts().agreeMilestones(picker.contractId());
            picker.refresh();
            nav.success("Milestones agreed.");
        }));


        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.getStyleClass().add("form-panel");
        form.add(picker, 0, 0, 2, 1);
        form.addRow(1, new Label("Title"), titleField);
        form.addRow(2, new Label("Description"), descriptionField);
        form.addRow(3, new Label("Due date"), dueDateField);
        form.addRow(4, new Label("Amount"), amountField);

        FlowPane actions = new FlowPane(8, 8, addButton, removeButton, proposeButton, reviewButton, agreeButton);

        VBox root = new VBox(10,
                gigverse.ui.Theme.pageHeading("Project plan", "Milestones", "Break the work into dates and amounts both sides can agree on."),
                form,
                actions,
                statusLabel
        );
        root.setPadding(new Insets(16));
        root.setSpacing(16);
        root.getStyleClass().add("workspace-sheet");
        return root;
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
