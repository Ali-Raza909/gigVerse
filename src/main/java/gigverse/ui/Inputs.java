package gigverse.ui;

import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

public final class Inputs {
    private Inputs() {}
    public static TextField decimal() { return matching("[0-9]*([.][0-9]*)?"); }
    public static TextField integer() { return matching("[0-9]*"); }
    public static TextField idList() { return matching("[0-9, ]*"); }
    private static TextField matching(String expression) {
        var pattern = java.util.regex.Pattern.compile(expression);
        var field = new TextField();
        field.setTextFormatter(new TextFormatter<>(change ->
                pattern.matcher(change.getControlNewText()).matches() ? change : null));
        return field;
    }
}
