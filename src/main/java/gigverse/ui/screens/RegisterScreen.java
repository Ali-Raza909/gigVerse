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
        message.setWrapText(true);
        VBox details = new VBox(14);
        VBox verify = new VBox(14);
        Label step = DeskLayout.text("1  Your details     /     2  Email code     /     3  Enrollment check", "field-caption");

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
            details.setManaged(false);
            details.setVisible(false);
            verify.setManaged(true);
            verify.setVisible(true);
            step.setText("Your details  ✓     /     2  Email code     /     3  Enrollment check");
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

        sendCodeButton.setText("Send verification code");
        sendCodeButton.setMaxWidth(Double.MAX_VALUE);
        verifyButton.setMaxWidth(Double.MAX_VALUE);
        var names = DeskLayout.columns(DeskLayout.field("Full name", nameField),
                DeskLayout.field("Roll number", rollNoField), 55, 330);
        details.getChildren().addAll(names, DeskLayout.field("University email", emailField),
                DeskLayout.field("Program", programField), DeskLayout.field("Password", passwordField), sendCodeButton);
        var edit = new Button("Edit details");
        edit.getStyleClass().add("secondary");
        edit.setOnAction(e -> {
            config.auth().openRegistration();
            details.setManaged(true);
            details.setVisible(true);
            verify.setManaged(false);
            verify.setVisible(false);
            step.setText("1  Your details     /     2  Email code     /     3  Enrollment check");
            codeField.clear();
            emailField.requestFocus();
        });
        verify.getChildren().addAll(message, DeskLayout.field("Email verification code", codeField), verifyButton, edit);
        verify.setVisible(false);
        verify.setManaged(false);
        var form = new VBox(18, DeskLayout.text("Create your account", "page-title"), step, details, verify, backButton);
        if (config.isDevelopmentEnrollment()) form.getChildren().add(DeskLayout.text(
                "Demo mode · Enrollment checks are disabled. Use a test account.", "warning"));
        form.setMaxHeight(VBox.USE_PREF_SIZE);
        return DeskLayout.auth(nav, form);
    }
}
