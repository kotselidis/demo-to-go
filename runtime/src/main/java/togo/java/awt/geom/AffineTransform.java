package togo.java.awt.geom;

public final class AffineTransform {

    private final double xx, yx, xy, yy, x, y;

    public AffineTransform() {
        this(1, 0, 0, 1, 0, 0);
    }

    public AffineTransform(double xx, double yx, double xy, double yy, double x, double y) {
        this.xx = xx;
        this.yx = yx;
        this.xy = xy;
        this.yy = yy;
        this.x = x;
        this.y = y;
    }

    public static AffineTransform getScaleInstance(double x, double y) {
        return new AffineTransform(x, 0, 0, y, 0, 0);
    }

    public static AffineTransform getTranslateInstance(double x, double y) {
        return new AffineTransform(1, 0, 0, 1, x, y);
    }

    public static AffineTransform getRotateInstance(double turn) {
        return new AffineTransform(Math.cos(turn), Math.sin(turn), -Math.sin(turn), Math.cos(turn), 0, 0);
    }

    public double getScaleX() {
        return xx;
    }

    public double getShearY() {
        return yx;
    }

    public double getShearX() {
        return xy;
    }

    public double getScaleY() {
        return yy;
    }

    public double getTranslateX() {
        return x;
    }

    public double getTranslateY() {
        return y;
    }
}
