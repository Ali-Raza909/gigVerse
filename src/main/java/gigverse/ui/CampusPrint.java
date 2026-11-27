package gigverse.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

/** A three-colour architectural print drawn at the size of its panel. */
public final class CampusPrint extends Region {
    private static final Color INK = Color.web("#142e52");
    private static final Color SKY = Color.web("#c0e0f1");
    private static final Color BLUE = Color.web("#6698bd");
    private static final Color PAPER = Color.web("#fff1d3");
    private static final Color SUN = Color.web("#ff7445");
    private final Canvas canvas = new Canvas();

    public CampusPrint() {
        getChildren().add(canvas);
        setMinSize(0, 0);
        setPrefSize(390, 290);
        setMouseTransparent(true);
    }

    @Override protected void layoutChildren() {
        double w = getWidth(), h = getHeight();
        canvas.setWidth(w);
        canvas.setHeight(h);
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.save();
        g.setFill(SKY);
        g.fillRect(0, 0, w, h);
        double scale = Math.min(w / 370, h / 262);
        g.translate((w - 370 * scale) / 2, h - 262 * scale);
        g.scale(scale, scale);
        g.setFill(SUN);
        g.fillOval(218, 14, 85, 85);
        g.setStroke(BLUE);
        g.setLineWidth(0.8);
        for (int y = 120; y < 223; y += 5) g.strokeLine(-400, y, 800, y);
        // An arcaded hall and its shaded return wing.
        g.setFill(PAPER);
        g.fillRect(42, 139, 204, 84);
        for (int x = 54; x < 236; x += 32) {
            g.setFill(INK);
            g.fillRoundRect(x, 157, 22, 62, 22, 24);
            g.fillRect(x, 172, 22, 50);
            g.setFill(BLUE);
            g.fillRect(x + 4, 179, 4, 41);
        }
        polygon(g, BLUE, 246,139, 319,114, 319,197, 246,223);
        for (int i = 0; i < 5; i++) {
            int x = 252 + i*13, y = 149-i*4;
            polygon(g, INK, x,y, x+7,y-2, x+7,y+33, x,y+35);
        }
        polygon(g, INK, 37,136, 242,136, 320,109, 320,117, 243,145, 37,145);
        polygon(g, PAPER, 37,136, 109,110, 320,109, 242,136);
        // Clock tower, inset clock face and pitched copper roof.
        polygon(g, BLUE, 145,63, 165,53, 165,127, 145,135);
        g.setFill(PAPER);
        g.fillRect(111, 63, 34, 72);
        polygon(g, INK, 105,65, 127,30, 151,65);
        polygon(g, BLUE, 127,30, 145,23, 171,54, 151,65);
        g.setFill(INK);
        g.fillOval(117, 73, 22, 22);
        g.setFill(PAPER);
        g.fillOval(119, 75, 18, 18);
        g.setStroke(INK);
        g.setLineWidth(2);
        g.strokeLine(128,84,128,77);
        g.strokeLine(128,84,133,87);
        g.setFill(INK);
        for (int x = 117; x <= 134; x += 8) g.fillRoundRect(x,107,4,17,4,4);
        g.setFill(INK);
        g.fillRect(125, 14, 2, 22);
        polygon(g, SUN, 127,14, 145,18, 127,23);
        polygon(g, BLUE, -400,225, 243,225, 319,198, 800,198, 800,340, -400,340);
        for (int i = 0; i < 4; i++) {
            int x = 22-i*10, y = 222+i*7;
            polygon(g, PAPER, x,y, 244+i*6,y, 327+i*6,y-29, 318+i*6,y-29, 240+i*6,y-3, x+7,y-3);
            polygon(g, INK, x,y, 244+i*6,y, 244+i*6,y+3, x,y+3);
        }
        tree(g, 20, 223, 61);
        tree(g, 332, 203, 75);
        tree(g, 350, 201, 49);
        g.restore();
    }

    private static void tree(GraphicsContext g, double x, double bottom, double height) {
        g.setFill(INK);
        g.fillRect(x-1.5, bottom-height, 3, height);
        g.fillOval(x-height*.15, bottom-height, height*.30, height*.72);
        g.setStroke(BLUE);
        g.setLineWidth(1);
        g.strokeLine(x,bottom-height*.82,x,bottom-height*.18);
        g.strokeLine(x,bottom-height*.46,x+height*.09,bottom-height*.60);
    }

    private static void polygon(GraphicsContext g, Color color, double... points) {
        g.setFill(color);
        g.beginPath();
        g.moveTo(points[0], points[1]);
        for (int i=2; i<points.length; i+=2) g.lineTo(points[i], points[i+1]);
        g.closePath();
        g.fill();
    }
}
