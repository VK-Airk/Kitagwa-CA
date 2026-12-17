import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Run java tools/PlayerMarkerAtlas.java to bake north-facing Hollows markers at 6x. */
class PlayerMarkerAtlas {
    public static void main(String[] args) throws Exception {
        var sheet = new BufferedImage(216, 72, BufferedImage.TYPE_INT_ARGB);
        var g = sheet.createGraphics();
        g.scale(3, 3);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // Match the PlayerMarker order after Cross, which remains a simple pair of lines.
        for (var shape : new Polygon[] {
            new Polygon(new int[]{12,20,15,15,9,9,4}, new int[]{2,12,12,21,21,12,12}, 7),
            new Polygon(new int[]{12,20,20,12,4,4}, new int[]{3,12,18,10,18,12}, 6),
            new Polygon(new int[]{12,20,4}, new int[]{2,18,18}, 3)
        }) {
            g.setColor(new Color(0x171421));
            g.drawPolygon(shape);
            g.setColor(Color.WHITE);
            g.fillPolygon(shape);
            g.translate(24, 0);
        }
        g.dispose();
        ImageIO.write(sheet,"png",Path.of("src/main/resources/assets/kca/textures/nav/player_markers.png").toFile());
    }
}
