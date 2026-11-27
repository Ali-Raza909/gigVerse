package gigverse.ui;

import gigverse.config.AppConfig;
import gigverse.ui.screens.*;
import javafx.scene.control.*;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.Window;

public final class Navigator {
    private final BorderPane root = new BorderPane();

    private final BorderPane workspace = new BorderPane();
    private final HBox publicHeader = new HBox();
    private final VBox rail = new VBox(5);
    private final java.util.Map<Class<?>, Button> destinations = new java.util.HashMap<>();
    private final TextField search = new TextField();
    private final javafx.beans.property.DoubleProperty railWidth = new javafx.beans.property.SimpleDoubleProperty(184);
    private final java.util.prefs.Preferences preferences = java.util.prefs.Preferences.userNodeForPackage(Navigator.class);
    private final javafx.beans.property.BooleanProperty dark = new javafx.beans.property.SimpleBooleanProperty();
    private AppConfig config;
    private final AccountPortrait portrait = new AccountPortrait();
    private final Label accountName = new Label();
    private java.util.UUID currentAccount;

    public javafx.scene.Node portrait(double size) { return portrait.view(size); }
    public String accountName() { return accountName.getText(); }
    public void choosePhoto() { portrait.choose(ownerWindow()); }

    public Navigator() {
        var headerSpace = new Region();
        HBox.setHgrow(headerSpace, Priority.ALWAYS);
        publicHeader.setAlignment(Pos.CENTER_LEFT);
        publicHeader.getChildren().addAll(brand(false), headerSpace, themeButton());
        publicHeader.getStyleClass().add("public-header");
        root.setTop(publicHeader);
        rail.getStyleClass().add("rail");
        search.managedProperty().bind(search.visibleProperty());
        search.setPromptText("Search gigs by keyword");
        search.setAccessibleText("Search gigs by keyword");
        search.setPrefColumnCount(24);
        search.setOnAction(e -> go(new BrowseGigsScreen(this, config, search.getText())));
        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var accountCaption = new Label("My profile");
        accountCaption.getStyleClass().add("muted");
        accountName.getStyleClass().add("account-name");
        var identity = new HBox(10, portrait(38), new VBox(0, accountName, accountCaption));
        identity.setAlignment(Pos.CENTER_LEFT);
        var profile = new Button("", identity);
        profile.setAccessibleText("My profile");
        profile.getStyleClass().add("account-button");
        profile.setOnAction(e -> go(new ProfileScreen(this, config)));
        var bar = new HBox(12, search, spacer, themeButton(), profile);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("utility-bar");
        workspace.setTop(bar);
        root.getStylesheets().add(getClass().getResource("/brand/theme.css").toExternalForm());
        String night = getClass().getResource("/brand/dark.css").toExternalForm();
        dark.addListener((obs, previous, enabled) -> {
            if (enabled) root.getStylesheets().add(night);
            else root.getStylesheets().remove(night);
            preferences.putBoolean("dark-theme", enabled);
        });
        dark.set(preferences.getBoolean("dark-theme", false));
    }

    private Button themeButton() {
        var toggle = new Button();
        toggle.textProperty().bind(javafx.beans.binding.Bindings.when(dark).then("Light theme").otherwise("Dark theme"));
        toggle.getStyleClass().add("secondary");
        var symbol = new Label();
        symbol.textProperty().bind(javafx.beans.binding.Bindings.when(dark).then("☀").otherwise("☾"));
        toggle.setGraphic(symbol);
        toggle.getStyleClass().add("appearance-button");
        toggle.setOnAction(e -> dark.set(!dark.get()));
        return toggle;
    }

    private Region brand(boolean onRail) {
        var light = new Image(getClass().getResource("/brand/wordmark-ink.png").toExternalForm());
        var blue = new Image(getClass().getResource("/brand/wordmark-blue.png").toExternalForm());
        var logo = new ImageView(blue);
        if (!onRail) logo.imageProperty().bind(javafx.beans.binding.Bindings.when(dark).then(blue).otherwise(light));
        logo.setFitWidth(125);
        logo.setPreserveRatio(true);
        logo.setAccessibleText("GigVerse");
        var plate = new StackPane(logo);
        plate.getStyleClass().add("logo-plate");
        return plate;
    }

    public void openWorkspace(AppConfig current) {
        var id = current.session().currentUserId();
        if (!id.equals(currentAccount)) {
            accountName.setText(current.profile().displayName());
            portrait.use(id);
            currentAccount = id;
        }
        if (current == config) return;
        config = current;
        var mark = brand(true);
        rail.getChildren().add(mark);
        route("Dashboard", 0xe80f, DashboardScreen.class, DashboardScreen::new);
        route("Browse gigs", 0xe721, BrowseGigsScreen.class, BrowseGigsScreen::new);
        route("Post a project", 0xe710, PostGigScreen.class, PostGigScreen::new);
        rail.getChildren().add(new Separator());
        route("Review bids", 0xe8fd, BidsReviewScreen.class, BidsReviewScreen::new);
        route("Contracts", 0xe8b7, ContractScreen.class, ContractScreen::new);
        route("Milestones", 0xe823, MilestonesScreen.class, MilestonesScreen::new);
        route("Submit work", 0xe898, SubmitWorkScreen.class, SubmitWorkScreen::new);
        route("Payments", 0xe8c7, PaymentScreen.class, PaymentScreen::new);
        route("Reviews", 0xe734, ReviewScreen.class, ReviewScreen::new);
        var pushDown = new Region();
        VBox.setVgrow(pushDown, Priority.ALWAYS);
        rail.getChildren().addAll(pushDown, new Separator());
        route("Portfolio", 0xe77b, ProfileScreen.class, ProfileScreen::new);
        var logout = railButton("Sign out", 0xe8bb);
        logout.setOnAction(e -> {
            var confirm = new Alert(Alert.AlertType.CONFIRMATION, "Sign out of GigVerse?", ButtonType.CANCEL, ButtonType.OK);
            confirm.initOwner(ownerWindow());
            confirm.setHeaderText("Sign out");
            confirm.getDialogPane().getStylesheets().setAll(root.getStylesheets());
            ((Button)confirm.getDialogPane().lookupButton(ButtonType.OK)).setText("Sign out");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                config.session().end();
                go(new LoginScreen(this, config));
            }
        });
        rail.getChildren().add(logout);
    }

    private Button railButton(String title, int glyph) {
        var icon = new Label(Character.toString(glyph));
        icon.getStyleClass().add("nav-icon");
        var button = new Button(title, icon);
        button.setAccessibleText(title);
        button.setTooltip(new Tooltip(title));
        button.getStyleClass().add("nav-link");
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }

    private void route(String title, int glyph, Class<?> type,
            java.util.function.BiFunction<Navigator, AppConfig, Screen> factory) {
        var button = railButton(title, glyph);
        button.setOnAction(e -> go(factory.apply(this, config)));
        destinations.put(type, button);
        rail.getChildren().add(button);
    }

    public void success(String message) {
        PopupWindow.showMessage(ownerWindow(), "Success", message);
    }

    public void error(String message) {
        PopupWindow.showMessage(ownerWindow(), "Error", message);
    }

    public void showReport(String title, javafx.scene.Node content) {
        PopupWindow.showContent(ownerWindow(), title, content);
    }

    public void showCheckoutLink(String paymentUrl, Runnable openPaymentPage) {
        PopupWindow.showCheckoutLink(ownerWindow(), paymentUrl, openPaymentPage);
    }

    private Window ownerWindow() {
        Scene scene = root.getScene();
        return scene == null ? null : scene.getWindow();
    }

    public void go(Screen screen) {
        Parent content = screen.show();
        if (config == null || screen instanceof LoginScreen || screen instanceof RegisterScreen) {
            root.setLeft(null);
            root.setTop(publicHeader);
            root.setCenter(content);
            search.clear();
            return;
        }
        search.setVisible(!(screen instanceof BrowseGigsScreen));
        root.setTop(null);
        if (root.getLeft() == null) {
            var menu = new ScrollPane(rail);
            menu.setFitToWidth(true);
            menu.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            menu.setFitToHeight(true);
            menu.prefWidthProperty().bind(railWidth);
            menu.getStyleClass().add("rail-scroll");
            var grip = new Region();
            grip.getStyleClass().add("rail-grip");
            grip.setPrefWidth(7);
            grip.setCursor(javafx.scene.Cursor.H_RESIZE);
            grip.setOnMouseDragged(e -> railWidth.set(Math.max(150,
                    Math.min(Math.min(270, root.getWidth() * 0.34), root.sceneToLocal(e.getSceneX(), e.getSceneY()).getX()))));
            root.setLeft(new HBox(menu, grip));
        }
        destinations.forEach((type, button) -> button.pseudoClassStateChanged(
                javafx.css.PseudoClass.getPseudoClass("active"), type.isInstance(screen)));
        workspace.setCenter(content);
        root.setCenter(workspace);
    }

    public void showStartup(Parent content) { root.setCenter(content); }
    public Parent root() { return root; }
}
