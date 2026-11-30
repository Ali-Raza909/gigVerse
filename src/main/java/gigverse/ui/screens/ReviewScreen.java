package gigverse.ui.screens;

import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class ReviewScreen extends Screen {

    private final AppConfig config;
    private final Label statusLabel = new Label();

    public ReviewScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected Parent buildContent() {
        TextField contractIdField = gigverse.ui.Inputs.integer();
        contractIdField.setPromptText("Contract ID");

        var rating = new javafx.beans.property.SimpleIntegerProperty(5);
        var stars = new javafx.scene.layout.HBox(3);
        for (int i = 1; i <= 5; i++) {
            int value = i;
            var star = new Button();
            star.textProperty().bind(javafx.beans.binding.Bindings.when(rating.greaterThanOrEqualTo(i)).then("★").otherwise("☆"));
            star.setAccessibleText("Rate " + i + " out of 5");
            star.getStyleClass().add("star");
            star.setOnAction(e -> rating.set(value));
            stars.getChildren().add(star);
        }
        var score = new Label();
        score.textProperty().bind(rating.asString("%d / 5"));
        stars.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        stars.getChildren().add(score);
        TextArea commentField = new TextArea();
        commentField.setPrefRowCount(4);
        commentField.setPromptText("Optional comment (max 500 chars)");

        Button submitButton = new Button("Submit review");
        submitButton.setOnAction(e -> run(() -> {
            Long contractId = parseLong(contractIdField.getText());
            config.reviews().submitReview(contractId, rating.get(), commentField.getText());
            nav.success("Review submitted.");
            commentField.clear();
        }));


        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.getStyleClass().add("form-panel");
        form.addRow(0, new Label("Contract ID"), contractIdField);
        form.addRow(1, new Label("Rating"), stars);
        form.addRow(2, new Label("Comment"), commentField);

        VBox root = new VBox(10,
                gigverse.ui.Theme.pageHeading("Close the loop", "Leave a review", "A specific, thoughtful rating helps the next collaborator decide."),
                form,
                submitButton,
                statusLabel
        );
        root.setPadding(new Insets(16));
        root.setSpacing(16);
        root.getStyleClass().add("workspace-sheet");
        return root;
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Long.parseLong(value.trim());
    }
}
