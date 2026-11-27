import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ImageUtil {
    public static final String DIR = "images";
    private static final Map<String, ImageIcon> CACHE = new HashMap<>();

    public static String save(File src) throws IOException {
        Files.createDirectories(Paths.get(DIR));
        String name = src.getName();
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot).toLowerCase() : ".png";
        String fileName = UUID.randomUUID() + ext;
        Files.copy(src.toPath(), Paths.get(DIR, fileName), StandardCopyOption.REPLACE_EXISTING);
        return DIR + "/" + fileName;
    }

    public static void delete(String path) {
        if (path == null || path.isEmpty()) return;
        try { Files.deleteIfExists(Paths.get(path)); } catch (IOException ignored) { }
        CACHE.keySet().removeIf(k -> k.startsWith(path + "|"));
    }

    public static ImageIcon icon(String path, int w, int h) {
        String key = path + "|" + w + "x" + h;
        ImageIcon ic = CACHE.get(key);
        if (ic == null) {
            ic = iconFresh(path, w, h);
            CACHE.put(key, ic);
        }
        return ic;
    }

    public static ImageIcon iconFresh(String path, int w, int h) {
        BufferedImage src = null;
        if (path != null && !path.isEmpty()) {
            try { src = ImageIO.read(new File(path)); } catch (IOException ignored) { }
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (src == null) {
            g.setColor(new Color(235, 235, 235));
            g.fillRect(0, 0, w, h);
            g.setColor(Color.GRAY);
            String t = "Không ảnh";
            FontMetrics fm = g.getFontMetrics();
            g.drawString(t, (w - fm.stringWidth(t)) / 2, (h + fm.getAscent()) / 2 - fm.getDescent());
        } else {
            double s = Math.min((double) w / src.getWidth(), (double) h / src.getHeight());
            int nw = Math.max(1, (int) (src.getWidth() * s));
            int nh = Math.max(1, (int) (src.getHeight() * s));
            g.drawImage(src, (w - nw) / 2, (h - nh) / 2, nw, nh, null);
        }
        g.dispose();
        return new ImageIcon(out);
    }
}
