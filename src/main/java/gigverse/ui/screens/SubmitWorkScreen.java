package gigverse.ui.screens;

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

public class SubmitWorkScreen extends Screen {

    private final AppConfig config;
    private final Label statusLabel = new Label();

    public SubmitWorkScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected Parent buildContent() {
        TextField contractIdField = new TextField();
        contractIdField.setPromptText("Contract ID");
        TextField milestoneIdField = new TextField();
        milestoneIdField.setPromptText("Milestone ID");
        TextField deliverableField = new TextField();
        TextArea notesField = new TextArea();
        notesField.setPrefRowCount(4);

        Button openContractButton = new Button("Open contract");
        openContractButton.setOnAction(e -> run(() -> {
            config.contracts().openContract(parseLong(contractIdField.getText()));
            statusLabel.setText("Contract opened.");
        }));

        Button startSubmissionButton = new Button("Start submission");
        startSubmissionButton.setOnAction(e -> run(() -> {
            config.contracts().startSubmission(parseLong(milestoneIdField.getText()));
            statusLabel.setText("Submission started for milestone.");
        }));

        Button submitWorkButton = new Button("Submit work");
        submitWorkButton.setOnAction(e -> run(() -> {
            config.contracts().submitWork(
                    parseLong(milestoneIdField.getText()),
                    deliverableField.getText(),
                    notesField.getText()
            );
            statusLabel.setText("Work submitted.");
            deliverableField.clear();
            notesField.clear();
        }));

        Button backButton = new Button("Back");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Contract ID"), contractIdField, openContractButton);
        form.addRow(1, new Label("Milestone ID"), milestoneIdField, startSubmissionButton);
        form.addRow(2, new Label("Deliverable"), deliverableField);
        form.addRow(3, new Label("Notes"), notesField);

        VBox root = new VBox(10,
                new Label("Submit Work"),
                form,
                submitWorkButton,
                statusLabel,
                backButton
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
}
