package gigverse.ui.screens;

import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import gigverse.ui.Theme;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class LoginScreen extends Screen {

    private final AppConfig config;

    public LoginScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected Parent buildContent() {
        TextField emailOrIdField = new TextField();
        PasswordField passwordField = new PasswordField();

        Button loginButton = new Button("Sign in");
        loginButton.setDefaultButton(true);
        loginButton.setOnAction(e -> run(() -> {
            config.auth().login(emailOrIdField.getText(), passwordField.getText());
            nav.go(new DashboardScreen(nav, config));
        }));

        Button registerButton = new Button("Register");
        registerButton.getStyleClass().add("secondary");
        registerButton.setOnAction(e -> nav.go(new RegisterScreen(nav, config)));

        Label emailLabel = new Label("University email or roll number");
        emailLabel.setLabelFor(emailOrIdField);
        Label passwordLabel = new Label("Password");
        passwordLabel.setLabelFor(passwordField);
        var fields = new VBox(7, emailLabel, emailOrIdField, passwordLabel, passwordField);
        VBox.setMargin(passwordLabel, new Insets(10, 0, 0, 0));
        Label title = new Label("Welcome back.");
        Theme.styleTitle(title);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setText("Create an account");
        registerButton.setMaxWidth(Double.MAX_VALUE);
        emailOrIdField.setPromptText("University email or roll number");
        var subtitle = new Label("Sign in to your student workspace.");
        Theme.styleSubtitle(subtitle);
        var form = new VBox(22, new VBox(3, title, subtitle), fields, new VBox(8, loginButton, registerButton));
        form.getStyleClass().add("sign-in-form");
        form.setAlignment(Pos.CENTER_LEFT);
        form.setMaxWidth(Double.MAX_VALUE);

        var illustration = new javafx.scene.image.ImageView(
                getClass().getResource("/brand/first-flight.png").toExternalForm());
        illustration.setPreserveRatio(true);
        illustration.setSmooth(true);
        illustration.setAccessibleText("First flight: a paper plane above rolling hills");
        var artwork = new javafx.scene.layout.StackPane(illustration);
        artwork.setMinWidth(0);
        illustration.fitWidthProperty().bind(artwork.widthProperty());
        var headline = new Label("The campus gig exchange");
        headline.getStyleClass().add("cover-title");
        headline.setWrapText(true);
        var poster = new VBox(artwork, headline, note);
        var note = new Label("A working desk for students who make things happen between lectures.");
        note.getStyleClass().add("cover-note");
        poster.getStyleClass().add("cover-panel");
        var spread = new GridPane();
        var left = new javafx.scene.layout.ColumnConstraints();
        left.setPercentWidth(48);
        var right = new javafx.scene.layout.ColumnConstraints();
        right.setPercentWidth(52);
        spread.getColumnConstraints().addAll(left, right);
        spread.addRow(0, poster, form);
        spread.getStyleClass().add("cover");
        return spread;
    }
}
