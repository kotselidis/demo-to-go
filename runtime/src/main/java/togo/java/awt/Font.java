package togo.java.awt;

import togo.java.awt.geom.AffineTransform;

public final class Font {

    public static final int PLAIN = 0, BOLD = 1, ITALIC = 2;
    public static final String SANS_SERIF = "SansSerif", SERIF = "Serif", MONOSPACED = "Monospaced", DIALOG = "Dialog";

    private final String name;
    private final int style;
    private final float size;
    final AffineTransform transform;

    public Font(String name, int style, int size) {
        this(name, style, size, new AffineTransform());
    }

    private Font(String name, int style, float size, AffineTransform transform) {
        this.name = name;
        this.style = style;
        this.size = size;
        this.transform = transform;
    }

    public Font deriveFont(AffineTransform transform) {
        return new Font(name, style, size, transform);
    }

    public Font deriveFont(float size) {
        return new Font(name, style, size, transform);
    }

    public Font deriveFont(int style) {
        return new Font(name, style, size, transform);
    }

    public int getSize() {
        return Math.round(size);
    }

    String css() {
        String family = switch (name) {
            case SANS_SERIF, DIALOG -> "Helvetica, Arial, sans-serif";
            case SERIF -> "Times, 'Times New Roman', serif";
            case MONOSPACED -> "Menlo, 'Courier New', monospace";
            default -> "'" + name + "', sans-serif";
        };
        return ((style & ITALIC) != 0 ? "italic " : "") + ((style & BOLD) != 0 ? "bold " : "") + size + "px " + family;
    }
}
