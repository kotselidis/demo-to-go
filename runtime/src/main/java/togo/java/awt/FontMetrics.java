package togo.java.awt;

public final class FontMetrics {

    private final Graphics2D pen;

    FontMetrics(Graphics2D pen) {
        this.pen = pen;
    }

    public int stringWidth(String text) {
        return (int) Math.round(pen.measure(text, "width"));
    }

    public int getAscent() {
        return (int) Math.ceil(pen.measure("x", "fontBoundingBoxAscent"));
    }

    public int getDescent() {
        return (int) Math.ceil(pen.measure("x", "fontBoundingBoxDescent"));
    }

    public int getHeight() {
        return getAscent() + getDescent();
    }
}
