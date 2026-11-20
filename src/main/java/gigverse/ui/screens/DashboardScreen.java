package gigverse.ui.screens;

import gigverse.bl.controller.AuthController;
import gigverse.bl.security.SessionContext;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class DashboardScreen extends Screen {

    private final SessionContext session;
    private final AuthController auth;

    public DashboardScreen(Navigator nav, SessionContext session, AuthController auth) {
        super(nav);
        this.session = session;
        this.auth = auth;
    }

    @Override
    protected Parent buildContent() {
        Button logoutButton = new Button("Logout");
        logoutButton.setOnAction(e -> run(() -> {
            session.end();
            nav.go(new LoginScreen(nav, auth, session));
        }));

        VBox root = new VBox(12, new Label("GigVerse Dashboard"), logoutButton);
        root.setPadding(new Insets(20));
        return root;
    }
}
