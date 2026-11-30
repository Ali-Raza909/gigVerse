package gigverse.ui.screens;

import gigverse.bl.dto.RegistrationData;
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

public class RegisterScreen extends Screen {

    private final AppConfig config;

    public RegisterScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected void onShow() {
        config.auth().openRegistration();
    }

    @Override
    protected Parent buildContent() {
        TextField nameField = new TextField();
        TextField emailField = new TextField();
        TextField rollNoField = new TextField();
        TextField programField = new TextField();
        PasswordField passwordField = new PasswordField();
        TextField codeField = gigverse.ui.Inputs.integer();

        Label message = new Label();

        Button sendCodeButton = new Button("Send code");
        sendCodeButton.setOnAction(e -> run(() -> {
            RegistrationData data = new RegistrationData(
                    nameField.getText(),
                    emailField.getText(),
                    null,
                    rollNoField.getText(),
                    programField.getText(),
                    passwordField.getText()
            );
            config.auth().submitRegistration(data);
            String code = config.email() == null ? null : config.email().getLastCode(emailField.getText());
            codeField.requestFocus();
            message.setText(code == null
                    ? "Verification code sent. Check the configured inbox."
                    : "Verification code sent. Demo code: " + code);
        }));

        Button verifyButton = new Button("Verify and register");
        verifyButton.setOnAction(e -> run(() -> {
            config.auth().enterVerificationCode(codeField.getText());
            nav.go(new LoginScreen(nav, config));
            nav.success("Account created. Sign in with your university email or roll number.");
        }));

        Button backButton = new Button("Back to login");
        backButton.getStyleClass().add("secondary");
        backButton.setOnAction(e -> nav.go(new LoginScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.getStyleClass().add("form-panel");
        form.addRow(0, new Label("Name"), nameField);
        form.addRow(1, new Label("University email"), emailField);
        form.addRow(2, new Label("Roll number"), rollNoField);
        form.addRow(3, new Label("Program"), programField);
        form.addRow(4, new Label("Password"), passwordField);
        form.addRow(5, new Label("Verification code"), codeField);

        Label title = new Label("Create your account");
        Theme.styleTitle(title);
        Label subtitle = new Label(config.isDevelopmentEnrollment()
                ? "Development mode: NUST/FAST enrollment is bypassed. Do not use real accounts."
                : "Verify your university enrollment and start using GigVerse.");
        Theme.styleSubtitle(subtitle);
        if (config.isDevelopmentEnrollment()) {
            Theme.styleWarning(subtitle);
        }
        Theme.styleSubtitle(message);
        form.getStyleClass().add("panel");

        VBox actions = new VBox(10, sendCodeButton, verifyButton, backButton);
        actions.setAlignment(Pos.CENTER);
        sendCodeButton.setMaxWidth(Double.MAX_VALUE);
        verifyButton.setMaxWidth(Double.MAX_VALUE);
        backButton.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(16, title, subtitle, form, actions, message);
        card.getStyleClass().add("workspace-sheet");
        card.setMaxWidth(520);
        card.setPadding(new Insets(30));
        Theme.styleCard(card);

        VBox root = new VBox(card);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(24));

        return root;
    }
}
