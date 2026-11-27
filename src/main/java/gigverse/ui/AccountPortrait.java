package gigverse.ui;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Rectangle2D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import java.io.File;
import java.util.UUID;
import java.util.prefs.Preferences;

/** A local account photo, with an illustrated portrait until the user chooses one. */
final class AccountPortrait {
    private final ObjectProperty<Image> picture = new SimpleObjectProperty<>();
    private UUID account;

    void use(UUID id) {
        if (id.equals(account)) return;
        account = id;
        picture.set(null);
        String path = Preferences.userNodeForPackage(AccountPortrait.class).get(id.toString(), "");
        if (!path.isEmpty() && new File(path).isFile()) {
            Image saved = read(new File(path));
            if (!saved.isError()) picture.set(saved);
        }
    }

    void choose(Window owner) {
        var chooser = new FileChooser();
        chooser.setTitle("Choose a profile photo");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Profile photos", "*.jpg", "*.jpeg", "*.png"));
        File file = chooser.showOpenDialog(owner);
        if (file == null) return;
        Image image = read(file);
        if (image.isError()) throw new IllegalArgumentException("This photo could not be opened. Choose a PNG or JPEG.");
        Preferences.userNodeForPackage(AccountPortrait.class).put(account.toString(), file.getAbsolutePath());
        picture.set(image);
    }

    private Image read(File file) {
        return new Image(file.toURI().toString(), 256, 256, true, true);
    }

    Node view(double size) {
        var fallback = new Group(new Circle(32, 32, 32, Color.web("#f6c2a5")),
                path("#243451", "M5 65 Q8 46 26 44 L38 44 Q56 47 61 65 Z"),
                path("#b96645", "M26 37 L39 37 L39 47 Q33 56 26 46 Z"),
                path("#dd926c", "M18 25 Q18 13 32 13 Q47 13 46 28 L43 36 Q39 44 32 44 Q23 43 20 35 Z"),
                path("#373040", "M17 30 Q12 13 24 10 Q28 4 37 9 Q47 7 49 21 L45 31 L42 23 Q34 24 28 17 Q25 25 18 25 Z"),
                path("#373040", "M23 29 Q26 27 28 29 Q26 30 23 29 Z M35 29 Q38 27 41 29 Q38 30 35 29 Z"),
                path("#984e3d", "M29 37 Q33 39 37 36 Q34 42 29 37 Z"));
        fallback.setScaleX(size / 64);
        fallback.setScaleY(size / 64);
        var photo = new ImageView();
        photo.setFitWidth(size);
        photo.setFitHeight(size);
        photo.viewportProperty().bind(javafx.beans.binding.Bindings.createObjectBinding(() -> {
            Image image = picture.get();
            if (image == null) return null;
            double side = Math.min(image.getWidth(), image.getHeight());
            return new Rectangle2D((image.getWidth()-side)/2, (image.getHeight()-side)/2, side, side);
        }, picture));
        photo.imageProperty().bind(picture);
        var frame = new StackPane(fallback, photo);
        frame.setMinSize(size,size);
        frame.setPrefSize(size,size);
        frame.setMaxSize(size,size);
        frame.setClip(new Circle(size/2,size/2,size/2));
        return frame;
    }

    private SVGPath path(String fill, String data) {
        var shape = new SVGPath();
        shape.setContent(data);
        shape.setFill(Color.web(fill));
        return shape;
    }
}
