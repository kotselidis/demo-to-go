package togo.java.awt.image;

public class Raster {

    private final BufferedImage of;

    Raster(BufferedImage of) {
        this.of = of;
    }

    /** @param band 0 for red or gray, 1 for green, 2 for blue, 3 for how solid it is */
    public int getSample(int x, int y, int band) {
        int c = of.getRGB(x, y);
        return band == 3 ? c >>> 24 : c >> 16 - 8 * band & 255;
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
