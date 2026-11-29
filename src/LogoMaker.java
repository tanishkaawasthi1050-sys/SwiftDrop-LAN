import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;

// A small tool (not part of the app) that draws the SwiftDrop logo
// and saves it as logo.png and SwiftDrop.ico. Run it once.
public class LogoMaker {

    // ===== CHANGE THESE COLOURS to make the logo your own (Red, Green, Blue) =====
    static final Color TOP_COLOR = new Color(33, 150, 243);
    static final Color BOTTOM_COLOR = new Color(21, 67, 140);

    public static void main(String[] args) throws IOException {
        ImageIO.write(drawLogo(256), "png", new File("src/logo.png"));
        writeIco(new int[]{16, 32, 48, 256}, new File("SwiftDrop.ico"));
        System.out.println("Done! Created src/logo.png and SwiftDrop.ico");
    }

    // Draws the logo at any size (designed on a 256 x 256 grid)
    static BufferedImage drawLogo(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(size / 256.0, size / 256.0);

        // Background: rounded square with a colour gradient
        g.setPaint(new GradientPaint(0, 0, TOP_COLOR, 0, 256, BOTTOM_COLOR));
        g.fill(new RoundRectangle2D.Double(8, 8, 240, 240, 60, 60));

        g.setColor(Color.WHITE);

        // Arrow pointing down (the "drop")
        g.fill(new Rectangle2D.Double(113, 45, 30, 75));
        Path2D head = new Path2D.Double();
        head.moveTo(78, 115);
        head.lineTo(178, 115);
        head.lineTo(128, 168);
        head.closePath();
        g.fill(head);

        // Tray under the arrow
        g.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D tray = new Path2D.Double();
        tray.moveTo(62, 152);
        tray.lineTo(62, 200);
        tray.lineTo(194, 200);
        tray.lineTo(194, 152);
        g.draw(tray);

        g.dispose();
        return img;
    }

    // Saves several sizes of the logo inside one Windows .ico file
    static void writeIco(int[] sizes, File file) throws IOException {
        byte[][] pngs = new byte[sizes.length][];
        for (int i = 0; i < sizes.length; i++) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(drawLogo(sizes[i]), "png", bytes);
            pngs[i] = bytes.toByteArray();
        }
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
            writeShort(out, 0);              // reserved
            writeShort(out, 1);              // type 1 = icon
            writeShort(out, sizes.length);   // number of images
            int offset = 6 + 16 * sizes.length;
            for (int i = 0; i < sizes.length; i++) {
                int s = sizes[i];
                out.writeByte(s >= 256 ? 0 : s);  // width (0 means 256)
                out.writeByte(s >= 256 ? 0 : s);  // height
                out.writeByte(0);                 // colour count
                out.writeByte(0);                 // reserved
                writeShort(out, 1);               // planes
                writeShort(out, 32);              // bits per pixel
                writeInt(out, pngs[i].length);    // image size in bytes
                writeInt(out, offset);            // where the image starts
                offset += pngs[i].length;
            }
            for (byte[] png : pngs) {
                out.write(png);
            }
        }
    }

    // .ico files store numbers "little-endian" (smallest byte first)
    static void writeShort(DataOutputStream out, int v) throws IOException {
        out.writeByte(v & 0xFF);
        out.writeByte((v >> 8) & 0xFF);
    }

    static void writeInt(DataOutputStream out, int v) throws IOException {
        writeShort(out, v & 0xFFFF);
        writeShort(out, (v >>> 16) & 0xFFFF);
    }
}