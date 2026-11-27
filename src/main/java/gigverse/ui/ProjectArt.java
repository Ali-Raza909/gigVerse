package gigverse.ui;

import javafx.scene.image.Image;
import javafx.scene.layout.*;
import java.util.Locale;

public final class ProjectArt extends Region {
    public ProjectArt(String name, double height) {
        Image image = new Image(ProjectArt.class.getResource("/brand/" + name + ".jpg").toExternalForm());
        setBackground(new Background(new BackgroundImage(image, BackgroundRepeat.NO_REPEAT,
                BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER,
                new BackgroundSize(100, 100, true, true, false, true))));
        setPrefHeight(height);
        setMinHeight(height);
        setMinWidth(0);
    }

    public static String forCategory(String category) {
        String value = category == null ? "" : category.toLowerCase(Locale.ROOT);
        if (value.contains("mobile") || value.contains("app")) return "mobile";
        if (value.contains("web") || value.contains("code") || value.contains("develop")) return "web";
        if (value.contains("market") || value.contains("social")) return "campaign";
        if (value.contains("writ") || value.contains("print")) return "stationery";
        return "identity";
    }
}
