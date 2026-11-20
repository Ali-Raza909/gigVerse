package gigverse.ui.screens;

import gigverse.bl.dto.RegistrationData;
import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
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
        TextField codeField = new TextField();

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
            message.setText("Verification code sent. Enter the code to complete registration.");
        }));

        Button verifyButton = new Button("Verify and register");
        verifyButton.setOnAction(e -> run(() -> {
            config.auth().enterVerificationCode(codeField.getText());
            nav.go(new LoginScreen(nav, config));
        }));

        Button backButton = new Button("Back to login");
        backButton.setOnAction(e -> nav.go(new LoginScreen(nav, config)));

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Name"), nameField);
        form.addRow(1, new Label("University email"), emailField);
        form.addRow(2, new Label("Roll number"), rollNoField);
        form.addRow(3, new Label("Program"), programField);
        form.addRow(4, new Label("Password"), passwordField);
        form.addRow(5, new Label("Verification code"), codeField);

        VBox actions = new VBox(8, sendCodeButton, verifyButton, backButton, message);
        VBox root = new VBox(12, new Label("Register"), form, actions);
        root.setPadding(new Insets(20));
        return root;
    }
}
