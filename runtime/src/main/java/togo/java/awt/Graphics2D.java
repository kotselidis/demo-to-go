package togo.java.awt;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import togo.java.awt.geom.AffineTransform;
import togo.java.awt.image.BufferedImage;

/** Draws with the browser's canvas. Letters look a little different on each computer, as they do with Java. */
public final class Graphics2D {

    private final JSObject pen;
    private Font font = new Font(Font.DIALOG, Font.PLAIN, 12);
    private Color color = Color.WHITE;

    /** Only for BufferedImage. */
    public Graphics2D(JSObject pen) {
        this.pen = pen;
        look(pen, color.css());
    }

    @JSBody(params = {"pen", "css"}, script = "pen.fillStyle = pen.strokeStyle = css;")
    private static native void look(JSObject pen, String css);

    @JSBody(params = {"pen", "x", "y", "w", "h"}, script = "pen.fillRect(x, y, w, h);")
    private static native void rect(JSObject pen, double x, double y, double w, double h);

    @JSBody(params = {"pen", "x", "y", "w", "h"}, script = "pen.beginPath(); pen.ellipse(x + w / 2, y + h / 2, w / 2, h / 2, 0, 0, 7); pen.fill();")
    private static native void oval(JSObject pen, double x, double y, double w, double h);

    @JSBody(params = {"pen", "a", "b", "c", "d"}, script = "pen.beginPath(); pen.moveTo(a + .5, b + .5); pen.lineTo(c + .5, d + .5); pen.stroke();")
    private static native void line(JSObject pen, double a, double b, double c, double d);

    @JSBody(params = {"pen", "text", "font", "x", "y", "a", "b", "c", "d", "e", "f"}, script = "pen.save(); pen.font = font; pen.translate(x, y); pen.transform(a, b, c, d, e, f); pen.fillText(text, 0, 0); pen.restore();")
    private static native void write(JSObject pen, String text, String font, double x, double y, double a, double b, double c, double d, double e, double f);

    @JSBody(params = {"pen", "text", "font", "what"}, script = "pen.save(); pen.font = font; var size_ = pen.measureText(text)[what]; pen.restore(); return size_;")
    private static native double measure(JSObject pen, String text, String font, String what);

    @JSBody(params = {"pen", "image", "x", "y", "w", "h"}, script = "pen.imageSmoothingQuality = 'high'; pen.drawImage(image, x, y, w, h);")
    private static native void image(JSObject pen, JSObject image, double x, double y, double w, double h);

    double measure(String text, String what) {
        return measure(pen, text, font.css(), what) * (what.equals("width") ? font.transform.getScaleX() : font.transform.getScaleY());
    }

    public void setRenderingHint(RenderingHints.Key key, Object value) {
    }

    public void setColor(Color color) {
        this.color = color;
        look(pen, color.css());
    }

    public Color getColor() {
        return color;
    }

    public void setFont(Font font) {
        this.font = font;
    }

    public Font getFont() {
        return font;
    }

    public FontMetrics getFontMetrics() {
        return new FontMetrics(this);
    }

    public void fillRect(int x, int y, int w, int h) {
        rect(pen, x, y, w, h);
    }

    public void fillOval(int x, int y, int w, int h) {
        oval(pen, x, y, w, h);
    }

    public void drawLine(int a, int b, int c, int d) {
        line(pen, a, b, c, d);
    }

    public void drawString(String text, int x, int y) {
        drawString(text, (float) x, (float) y);
    }

    public void drawString(String text, float x, float y) {
        AffineTransform t = font.transform;
        write(pen, text, font.css(), x, y, t.getScaleX(), t.getShearY(), t.getShearX(), t.getScaleY(), t.getTranslateX(), t.getTranslateY());
    }

    public boolean drawImage(BufferedImage image, int x, int y, Object nobody) {
        return drawImage(image, x, y, image.getWidth(), image.getHeight(), nobody);
    }

    public boolean drawImage(BufferedImage image, int x, int y, int w, int h, Object nobody) {
        image(pen, image.canvas(), x, y, w, h);
        return true;
    }

    public void dispose() {
    }
}
