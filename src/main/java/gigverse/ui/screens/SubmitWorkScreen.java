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
        ContractMilestones picker = new ContractMilestones(config.contracts(), nav);
        TextField deliverableField = new TextField();
        TextArea notesField = new TextArea();
        notesField.setPrefRowCount(4);

        Button submitWorkButton = new Button("Submit work");
        submitWorkButton.disableProperty().bind(picker.noMilestone());
        submitWorkButton.setOnAction(e -> run(() -> {
            config.contracts().submitWork(
                    picker.milestoneId(),
                    deliverableField.getText(),
                    notesField.getText()
            );
            picker.refresh();
            nav.success("Work submitted.");
            deliverableField.clear();
            notesField.clear();
        }));

        Button backButton = new Button("Back");
        backButton.getStyleClass().add("secondary");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        deliverableField.setPromptText("Link to the finished work");
        notesField.setPromptText("Tell the client what changed and what to review.");
        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.add(picker, 0, 0, 2, 1);
        form.addRow(1, new Label("Deliverable"), deliverableField);
        form.addRow(2, new Label("Notes"), notesField);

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

}
