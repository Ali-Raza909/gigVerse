package gigverse.ui.screens;

import gigverse.ui.Navigator;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

final class DeskLayout {
    private DeskLayout() {}

    static Label text(String value, String style) {
        Label label = new Label(value);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }

    static VBox field(String name, Control input) {
        Label label = text(name, "field-caption");
        label.setLabelFor(input);
        return new VBox(5, label, input);
    }

    static VBox panel(String title) {
        VBox box = new VBox(14, text(title, "section-title"));
        box.getStyleClass().add("panel");
        box.setMinWidth(0);
        return box;
    }

    static GridPane columns(Region first, Region second, int percent, int breakpoint) {
        GridPane grid = new GridPane();
        ColumnConstraints a = new ColumnConstraints();
        ColumnConstraints b = new ColumnConstraints();
        grid.getColumnConstraints().addAll(a, b);
        first.setMinWidth(0);
        second.setMinWidth(0);
        grid.addRow(0, first, second);
        a.setPercentWidth(percent);
        b.setPercentWidth(100 - percent);
        grid.setHgap(16);
        grid.setVgap(16);
        grid.widthProperty().addListener((obs, old, width) -> {
            boolean narrow = width.doubleValue() < breakpoint;
            a.setPercentWidth(narrow ? 100 : percent);
            b.setPercentWidth(narrow ? 0 : 100 - percent);
            grid.setHgap(narrow ? 0 : 16);
            GridPane.setColumnIndex(second, narrow ? 0 : 1);
            GridPane.setRowIndex(second, narrow ? 1 : 0);
        });
        return grid;
    }

    static VBox choice(RadioButton button, String title, Node... details) {
        button.setText(title);
        button.setWrapText(true);
        button.getStyleClass().add("choice-title");
        var card = new VBox(5, button);
        card.getChildren().addAll(details);
        card.getStyleClass().add("choice-card");
        card.setOnMouseClicked(e -> button.setSelected(true));
        var selected = javafx.css.PseudoClass.getPseudoClass("selected");
        button.selectedProperty().addListener((obs, old, value) -> card.pseudoClassStateChanged(selected, value));
        return card;
    }

    static Region auth(Navigator nav, VBox form) {
        var timeline = new VBox(0);
        String[][] steps = {{"Bid accepted", "Price and delivery agreed"}, {"Contract", "Both students confirm"},
                {"Milestone approved", "Payment released"}, {"Review", "Linked to the contract"}};
        for (var step : steps) {
            var dot = text("●", "timeline-dot");
            var row = new HBox(12, dot, new VBox(2, text(step[0], "timeline-title"), text(step[1], "timeline-note")));
            row.getStyleClass().add("timeline-row");
            timeline.getChildren().add(row);
        }
        var intro = new VBox(0, text("Work with people from", "auth-headline"), text("your own campus.", "auth-highlight"));
        intro.getChildren().add(text("Commission and deliver freelance work, with a record of every agreement behind it.", "auth-description"));
        Region gap = new Region();
        VBox.setVgrow(gap, Priority.ALWAYS);
        var left = new VBox(26, nav.workspaceLogo(), gap, intro, timeline, text("FAST NUCES  /  Software Design and Analysis", "timeline-note"));
        left.setAlignment(Pos.TOP_LEFT);
        left.getStyleClass().add("auth-story");
        form.setMaxWidth(530);
        var center = new StackPane(form);
        center.getStyleClass().add("auth-form");
        var theme = nav.appearanceControl();
        StackPane.setAlignment(theme, Pos.TOP_RIGHT);
        var right = new StackPane(center, theme);
        right.setPadding(new javafx.geometry.Insets(16));
        var spread = new GridPane();
        ColumnConstraints story = new ColumnConstraints();
        story.setPercentWidth(41);
        ColumnConstraints entry = new ColumnConstraints();
        entry.setPercentWidth(59);
        spread.getColumnConstraints().addAll(story, entry);
        spread.addRow(0, left, right);
        GridPane.setVgrow(right, Priority.ALWAYS);
        spread.getStyleClass().add("auth-spread");
        return spread;
    }

    static String money(Number amount) {
        return "Rs " + java.text.NumberFormat.getNumberInstance(java.util.Locale.ENGLISH).format(amount);
    }
}
