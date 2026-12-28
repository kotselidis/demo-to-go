package togo.java.awt;

/** The browser always draws smoothly. */
public final class RenderingHints {

    public static final class Key {
    }

    public static final Key KEY_ANTIALIASING = new Key(), KEY_TEXT_ANTIALIASING = new Key(), KEY_RENDERING = new Key(), KEY_INTERPOLATION = new Key(), KEY_FRACTIONALMETRICS = new Key(), KEY_STROKE_CONTROL = new Key();
    public static final Object VALUE_ANTIALIAS_ON = "on", VALUE_ANTIALIAS_OFF = "off", VALUE_TEXT_ANTIALIAS_ON = "text on", VALUE_RENDER_QUALITY = "quality", VALUE_INTERPOLATION_BILINEAR = "bilinear", VALUE_INTERPOLATION_BICUBIC = "bicubic", VALUE_FRACTIONALMETRICS_ON = "fractions", VALUE_STROKE_PURE = "pure";
}
