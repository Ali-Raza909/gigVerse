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
        TextField contractIdField = new TextField();
        contractIdField.setPromptText("Contract ID");

        ComboBox<Integer> ratingBox = new ComboBox<>();
        ratingBox.getItems().addAll(1, 2, 3, 4, 5);
        ratingBox.setValue(5);

        TextArea commentField = new TextArea();
        commentField.setPrefRowCount(4);
        commentField.setPromptText("Optional comment (max 500 chars)");

        Button submitButton = new Button("Submit review");
        submitButton.setOnAction(e -> run(() -> {
            Long contractId = parseLong(contractIdField.getText());
            Integer rating = ratingBox.getValue();
            config.reviews().submitReview(contractId, rating == null ? 0 : rating, commentField.getText());
            nav.success("Review submitted.");
            commentField.clear();
        }));

        Button backButton = new Button("Back");
        backButton.getStyleClass().add("secondary");
        backButton.setOnAction(e -> nav.go(new DashboardScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Contract ID"), contractIdField);
        form.addRow(1, new Label("Rating"), ratingBox);
        form.addRow(2, new Label("Comment"), commentField);

        VBox root = new VBox(10,
                new Label("Submit Review"),
                form,
                submitButton,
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
