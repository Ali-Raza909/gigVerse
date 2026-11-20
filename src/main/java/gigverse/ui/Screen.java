package gigverse.ui;

import gigverse.bl.exception.GigVerseException;
import javafx.scene.Parent;

public abstract class Screen {

    protected final Navigator nav;

    protected Screen(Navigator nav) {
        this.nav = nav;
    }

    public final Parent show() {
        Parent root = buildContent();
        onShow();
        return root;
    }

    protected abstract Parent buildContent();

    protected void onShow() {
    }

    protected void run(Runnable action) {
        try {
            action.run();
        } catch (GigVerseException e) {
            ErrorHandler.show(e);
        }
    }
}
