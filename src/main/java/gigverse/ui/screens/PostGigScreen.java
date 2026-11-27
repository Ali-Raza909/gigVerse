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
        Button submitButton = new Button("Post project");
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

        var budget = new GridPane();
        budget.setHgap(10);
        for (int i = 0; i < 2; i++) {
            var column = new javafx.scene.layout.ColumnConstraints();
            column.setPercentWidth(50);
            budget.getColumnConstraints().add(column);
        }
        budget.addRow(0, field("Minimum budget", budgetMinField), field("Maximum budget", budgetMaxField));
        var editor = new VBox(10, field("Project title", titleField), field("Project description", descriptionField),
                count, field("Category", categoryField), new Label("Required skills"), skills, budget,
                field("Deadline", deadline), new javafx.scene.layout.HBox(10, submitButton, backButton));
        editor.setMinWidth(0);
        editor.getStyleClass().add("panel");
        javafx.scene.layout.HBox.setHgrow(editor, javafx.scene.layout.Priority.ALWAYS);
        var summaryTitle = new Label("Project summary");
        summaryTitle.getStyleClass().add("section-title");
        var summary = new Label();
        summary.setWrapText(true);
        summary.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(() ->
                "Category   " + display(categoryField.getText()) + System.lineSeparator() + System.lineSeparator()
                + "Budget   " + display(budgetMinField.getText()) + " – " + display(budgetMaxField.getText())
                + System.lineSeparator() + System.lineSeparator() + "Deadline   "
                + (deadline.getValue() == null ? "Undecided" : deadline.getValue()),
                categoryField.textProperty(), budgetMinField.textProperty(), budgetMaxField.textProperty(), deadline.valueProperty()));
        var sidebar = new VBox(12, summaryTitle, summary);
        sidebar.getStyleClass().add("panel");
        sidebar.setPrefWidth(190);
        sidebar.setMinWidth(190);
        sidebar.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        var split = new javafx.scene.layout.HBox(12, editor, sidebar);
        sidebar.visibleProperty().bind(split.widthProperty().greaterThan(700));
        sidebar.managedProperty().bind(sidebar.visibleProperty());
        var title = new Label("Post a project");
        gigverse.ui.Theme.styleTitle(title);
        var root = new VBox(12, title, new Label("Describe the work and the skills you need from a freelancer."), split);
        return root;
    }

    private VBox field(String name, javafx.scene.control.Control input) {
        var label = new Label(name);
        label.setLabelFor(input);
        return new VBox(4, label, input);
    }

    private String display(String value) { return value.isBlank() ? "—" : value; }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return new BigDecimal(value.trim());
    }

}
