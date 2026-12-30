package togo.java.awt.image;

public class Raster {

    private final BufferedImage of;

    Raster(BufferedImage of) {
        this.of = of;
    }

    /** @param band 0 for red or gray, 1 for green, 2 for blue, 3 for how solid it is */
    public int getSample(int x, int y, int band) {
        var one = new int[1];
        of.samples(x, y, 1, 1, band, one);
        return one[0];
    }

    /** @param to where the numbers go, or null for a new array */
    public int[] getSamples(int x, int y, int w, int h, int band, int[] to) {
        var all = to == null ? new int[w * h] : to;
        of.samples(x, y, w, h, band, all);
        return all;
    }

    public int getNumBands() {
        return of.bands();
    }

    public int getWidth() {
        return of.getWidth();
    }

    public int getHeight() {
        return of.getHeight();
    }
}
