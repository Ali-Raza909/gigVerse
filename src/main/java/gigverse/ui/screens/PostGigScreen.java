package gigverse.ui.screens;

import gigverse.bl.dto.GigData;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public class PostGigScreen extends Screen {

    private final AppConfig config;
    private final Label message = new Label();

    public PostGigScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected void onShow() {
        run(() -> config.gigs().startPostGig());
    }

    @Override
    protected Parent buildContent() {
        TextField titleField = new TextField();
        TextArea descriptionField = new TextArea();
        descriptionField.setPromptText("Describe the work, the deliverable and any requirements.");
        descriptionField.setPrefRowCount(6);
        var count = new Label();
        count.textProperty().bind(javafx.beans.binding.Bindings.length(descriptionField.textProperty()).asString("%d / 2000"));
        var categoryField = new TextField();
        var budgetMinField = new TextField();
        var budgetMaxField = new TextField();
        var deadline = new javafx.scene.control.DatePicker();
        deadline.setEditable(false);
        var skills = new javafx.scene.layout.FlowPane(14, 8);
        var selected = new LinkedHashSet<Long>();
        run(() -> config.profile().availableSkills().forEach(skill -> {
            var choice = new javafx.scene.control.CheckBox(skill.getName());
            choice.setOnAction(e -> {
                if (choice.isSelected()) selected.add(skill.getSkillId());
                else selected.remove(skill.getSkillId());
            });
            skills.getChildren().add(choice);
        }));
        Button submitButton = new Button("Post gig");
        submitButton.setOnAction(e -> run(() -> {
            GigData data = new GigData(
                    titleField.getText(),
                    descriptionField.getText(),
                    categoryField.getText(),
                    parseDecimal(budgetMinField.getText()),
                    parseDecimal(budgetMaxField.getText()),
                    deadline.getValue(),
                    Set.copyOf(selected)
            );
            config.gigs().submitGig(data);
            nav.success("Gig posted successfully.");
            titleField.clear();
            descriptionField.clear();
            categoryField.clear();
            budgetMinField.clear();
            budgetMaxField.clear();
            deadline.setValue(null);
            selected.clear();
            skills.getChildren().forEach(n -> ((javafx.scene.control.CheckBox)n).setSelected(false));
        }));

        Button backButton = new Button("Back");
        backButton.getStyleClass().add("secondary");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Gig title"), titleField);
        form.addRow(1, new Label("Category"), categoryField);
        form.addRow(2, new Label("Minimum budget"), budgetMinField);
        form.addRow(3, new Label("Maximum budget"), budgetMaxField);
        form.addRow(4, new Label("Deadline"), deadline);

        var descriptionLabel = new Label("Description");
        descriptionLabel.setLabelFor(descriptionField);
        var root = new VBox(10, new Label("Post a gig"), form, descriptionLabel, descriptionField,
                count, new Label("Required skills"), skills, new javafx.scene.layout.HBox(10, submitButton, backButton));
        root.setPadding(new Insets(16));
        return root;
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return new BigDecimal(value.trim());
    }

}
