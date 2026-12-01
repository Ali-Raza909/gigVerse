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

    private final Long initialContract;
    private final Long initialMilestone;

    public SubmitWorkScreen(Navigator nav, AppConfig config) {
        this(nav, config, null, null);
    }

    SubmitWorkScreen(Navigator nav, AppConfig config, Long contract, Long milestone) {
        super(nav);
        this.config = config;
        initialContract = contract;
        initialMilestone = milestone;
    }

    @Override
    protected Parent buildContent() {
        ContractMilestones picker = new ContractMilestones(config.contracts(), nav);
        if (initialContract != null) picker.select(initialContract, initialMilestone);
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


        deliverableField.setPromptText("Link to the finished work");
        notesField.setPromptText("Tell the client what changed and what to review.");
        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.getStyleClass().add("form-panel");
        form.add(picker, 0, 0, 2, 1);
        form.addRow(1, new Label("Deliverable"), deliverableField);
        form.addRow(2, new Label("Notes"), notesField);

        VBox root = new VBox(10,
                gigverse.ui.Theme.pageHeading("Delivery", "Submit work", "Share a final link or file path with a note for the client."),
                form,
                submitWorkButton,
                statusLabel
        );
        root.setPadding(new Insets(16));
        root.setSpacing(16);
        root.getStyleClass().add("workspace-sheet");
        return root;
    }

}
