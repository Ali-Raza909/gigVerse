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
        Label availableSkillsLabel = new Label();
        run(() -> {
            String skills = config.profile().availableSkills().stream()
                    .map(s -> s.getSkillId() + "=" + s.getName())
                    .collect(Collectors.joining(", "));
            availableSkillsLabel.setText("Available skills: " + (skills.isBlank() ? "(none)" : skills));
        });

        TextField titleField = new TextField();
        TextArea descriptionField = new TextArea();
        descriptionField.setPrefRowCount(4);
        TextField categoryField = new TextField();
        TextField budgetMinField = new TextField();
        TextField budgetMaxField = new TextField();
        TextField deadlineField = new TextField();
        deadlineField.setPromptText("YYYY-MM-DD");
        TextField skillIdsField = new TextField();
        skillIdsField.setPromptText("e.g. 1,2");

        Button submitButton = new Button("Post gig");
        submitButton.setOnAction(e -> run(() -> {
            GigData data = new GigData(
                    titleField.getText(),
                    descriptionField.getText(),
                    categoryField.getText(),
                    parseDecimal(budgetMinField.getText()),
                    parseDecimal(budgetMaxField.getText()),
                    parseDate(deadlineField.getText()),
                    parseSkillIds(skillIdsField.getText())
            );
            config.gigs().submitGig(data);
            message.setText("Gig posted successfully.");
            titleField.clear();
            descriptionField.clear();
            categoryField.clear();
            budgetMinField.clear();
            budgetMaxField.clear();
            deadlineField.clear();
            skillIdsField.clear();
        }));

        Button backButton = new Button("Back");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Title"), titleField);
        form.addRow(1, new Label("Description"), descriptionField);
        form.addRow(2, new Label("Category"), categoryField);
        form.addRow(3, new Label("Budget min"), budgetMinField);
        form.addRow(4, new Label("Budget max"), budgetMaxField);
        form.addRow(5, new Label("Deadline"), deadlineField);
        form.addRow(6, new Label("Required skill IDs"), skillIdsField);

        VBox root = new VBox(10,
                new Label("Post a Gig"),
                availableSkillsLabel,
                form,
                submitButton,
                message,
                backButton
        );
        root.setPadding(new Insets(16));
        return root;
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return new BigDecimal(value.trim());
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return LocalDate.parse(value.trim());
    }

    private Set<Long> parseSkillIds(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                ids.add(Long.parseLong(trimmed));
            }
        }
        return ids;
    }
}
