package gigverse.ui;

import javafx.scene.Parent;
import javafx.scene.layout.BorderPane;

public final class Navigator {

    private final BorderPane root = new BorderPane();

    public void go(Screen screen) {
        root.setCenter(screen.show());
    }

    public Parent root() {
        return root;
    }
}
