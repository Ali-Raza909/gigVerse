package gigverse.ui.screens;

import gigverse.bl.controller.AuthController;
import gigverse.bl.security.SessionContext;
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

public class LoginScreen extends Screen {

    private final AuthController auth;
    private final SessionContext session;

    public LoginScreen(Navigator nav, AuthController auth, SessionContext session) {
        super(nav);
        this.auth = auth;
        this.session = session;
    }

    @Override
    protected Parent buildContent() {
        TextField emailOrIdField = new TextField();
        PasswordField passwordField = new PasswordField();

        Button loginButton = new Button("Login");
        loginButton.setOnAction(e -> run(() -> {
            auth.login(emailOrIdField.getText(), passwordField.getText());
            nav.go(new DashboardScreen(nav, session, auth));
        }));

        Button registerButton = new Button("Register");
        registerButton.setOnAction(e -> nav.go(new RegisterScreen(nav, auth, session)));

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Email or ID"), emailOrIdField);
        form.addRow(1, new Label("Password"), passwordField);

        VBox root = new VBox(12, new Label("GigVerse Login"), form, loginButton, registerButton);
        root.setPadding(new Insets(20));
        return root;
    }
}
