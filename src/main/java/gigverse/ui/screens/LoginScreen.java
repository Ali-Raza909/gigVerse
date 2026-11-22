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

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(14);
        form.addRow(0, new Label("Email or ID"), emailOrIdField);
        form.addRow(1, new Label("Password"), passwordField);

        Label title = new Label("Welcome back");
        Theme.styleTitle(title);
        Label subtitle = new Label("Sign in to manage gigs, contracts and payments.");
        Theme.styleSubtitle(subtitle);

        VBox actions = new VBox(10, loginButton, registerButton);
        actions.setAlignment(Pos.CENTER);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(18, title, subtitle, form, actions);
        Theme.styleCard(card);
        card.setAlignment(Pos.CENTER);
        card.setMaxWidth(440);
        card.setPadding(new Insets(32));

        VBox root = new VBox(card);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(40));
        root.setFillWidth(true);

        return root;
    }
}
