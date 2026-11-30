package gigverse.ui;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public final class Theme {
    private Theme() {}

    public static void styleTitle(Label title) { title.getStyleClass().add("page-title"); }
    public static void styleSubtitle(Label label) { label.getStyleClass().add("subtitle"); label.setWrapText(true); }
    public static void styleWarning(Label label) { label.getStyleClass().add("warning"); label.setWrapText(true); }
    /** A compact, consistent editorial heading for workflow screens. */
    public static VBox pageHeading(String kicker, String titleText, String copyText) {
        Label kickerLabel = new Label(kicker == null ? "" : kicker.toUpperCase(java.util.Locale.ROOT));
        kickerLabel.getStyleClass().add("page-kicker");
        kickerLabel.setVisible(kicker != null && !kicker.isBlank());
        kickerLabel.setManaged(kickerLabel.isVisible());
        Label title = new Label(titleText);
        styleTitle(title);
        Label copy = new Label(copyText == null ? "" : copyText);
        copy.getStyleClass().add("page-copy");
        copy.setWrapText(true);
        VBox heading = new VBox(4, kickerLabel, title, copy);
        heading.getStyleClass().add("page-heading");
        return heading;
    }
    public static void styleCard(Region region) { region.getStyleClass().add("paper"); }

    public static void apply(Node node) {
        if (node instanceof TextInputControl input) {
            GridPane.setHgrow(input, Priority.ALWAYS);
            input.setMaxWidth(Double.MAX_VALUE);
            if (input instanceof TextArea area) {
                area.setWrapText(true);
                area.setPrefColumnCount(26);
                area.setMinHeight(Region.USE_PREF_SIZE);
            }
        }
        if (node instanceof GridPane grid) {
            for (Node child : grid.getChildren()) {
                if (!(child instanceof Label label)) continue;
                int row = index(GridPane.getRowIndex(label));
                int col = index(GridPane.getColumnIndex(label));
                grid.getChildren().stream().filter(n -> index(GridPane.getRowIndex(n)) == row
                        && index(GridPane.getColumnIndex(n)) == col + 1 && n instanceof Control)
                        .findFirst().ifPresent(label::setLabelFor);
            }
        }
        if (node instanceof Parent parent && !(node instanceof Control)) {
            parent.getChildrenUnmodifiable().forEach(Theme::apply);
        }
    }

    private static int index(Integer index) { return index == null ? 0 : index; }
}
