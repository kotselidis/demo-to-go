package togo.java.awt;

public final class Color {

    public static final Color WHITE = new Color(0xffffff), BLACK = new Color(0), RED = new Color(0xff0000), GREEN = new Color(0x00ff00), BLUE = new Color(0x0000ff), GRAY = new Color(0x808080), YELLOW = new Color(0xffff00);

    private final int argb;

    public Color(int rgb) {
        argb = 0xff000000 | rgb;
    }

    public Color(int argb, boolean clear) {
        this.argb = clear ? argb : 0xff000000 | argb;
    }

    public Color(int r, int g, int b) {
        this(r, g, b, 255);
    }

    public Color(int r, int g, int b, int a) {
        argb = a << 24 | r << 16 | g << 8 | b;
    }

    public Color(float r, float g, float b) {
        this((int) (r * 255 + 0.5), (int) (g * 255 + 0.5), (int) (b * 255 + 0.5));
    }

    public int getRGB() {
        return argb;
    }

    public int getRed() {
        return argb >> 16 & 255;
    }

    public int getGreen() {
        return argb >> 8 & 255;
    }

    public int getBlue() {
        return argb & 255;
    }

    public int getAlpha() {
        return argb >>> 24;
    }

    String css() {
        return "rgba(" + getRed() + "," + getGreen() + "," + getBlue() + "," + getAlpha() / 255.0 + ")";
    }
}
