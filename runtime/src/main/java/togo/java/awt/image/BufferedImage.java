package togo.java.awt.image;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Uint8ClampedArray;
import togo.java.awt.Graphics2D;

/** A picture in the memory of the browser. */
public final class BufferedImage {

    public static final int TYPE_INT_RGB = 1, TYPE_INT_ARGB = 2, TYPE_INT_BGR = 4, TYPE_3BYTE_BGR = 5, TYPE_4BYTE_ABGR = 6, TYPE_BYTE_GRAY = 10;

    private final int width, height, type;
    private final JSObject canvas;
    private Uint8ClampedArray seen; // the pixels, until somebody draws again
    private boolean changed;

    public BufferedImage(int width, int height, int type) {
        if (type != TYPE_INT_RGB && type != TYPE_INT_ARGB && type != TYPE_INT_BGR && type != TYPE_3BYTE_BGR && type != TYPE_4BYTE_ABGR && type != TYPE_BYTE_GRAY) {
            throw new IllegalArgumentException("The browser does not know pictures of type " + type);
        }
        this.width = width;
        this.height = height;
        this.type = type;
        canvas = canvas(width, height, clear());
    }

    /** From a picture that the browser has read. */
    public BufferedImage(JSObject read) {
        width = (int) togo.web.Js.number(read, "width");
        height = (int) togo.web.Js.number(read, "height");
        type = TYPE_INT_ARGB;
        canvas = read;
    }

    private boolean clear() {
        return type == TYPE_INT_ARGB || type == TYPE_4BYTE_ABGR;
    }

    int bands() {
        return type == TYPE_BYTE_GRAY ? 1 : clear() ? 4 : 3;
    }

    @JSBody(params = {"w", "h", "clear"}, script = "var canvas_ = new OffscreenCanvas(w, h), pen_ = canvas_.getContext('2d', { willReadFrequently: true }); if (!clear) { pen_.fillStyle = '#000'; pen_.fillRect(0, 0, w, h); } return canvas_;")
    private static native JSObject canvas(int w, int h, boolean clear);

    @JSBody(params = "canvas", script = "return canvas.getContext('2d', { willReadFrequently: true });")
    private static native JSObject pen(JSObject canvas);

    @JSBody(params = {"canvas", "w", "h"}, script = "return canvas.getContext('2d', { willReadFrequently: true }).getImageData(0, 0, w, h).data;")
    private static native Uint8ClampedArray look(JSObject canvas, int w, int h);

    @JSBody(params = {"canvas", "pixels", "w", "h"}, script = "canvas.getContext('2d', { willReadFrequently: true }).putImageData(new ImageData(pixels, w, h), 0, 0);")
    private static native void show(JSObject canvas, Uint8ClampedArray pixels, int w, int h);

    /** For Graphics2D. */
    public JSObject canvas() {
        if (changed) {
            show(canvas, seen, width, height);
            changed = false;
        }
        return canvas;
    }

    public Graphics2D createGraphics() {
        canvas();
        seen = null;
        return new Graphics2D(pen(canvas));
    }

    public Graphics2D getGraphics() {
        return createGraphics();
    }

    private int place(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            throw new ArrayIndexOutOfBoundsException("Coordinate out of bounds!");
        }
        return 4 * (y * width + x);
    }

    private Uint8ClampedArray pixels() {
        if (seen == null) {
            seen = look(canvas, width, height);
        }
        return seen;
    }

    public int getRGB(int x, int y) {
        int at = place(x, y);
        var p = pixels();
        return p.get(at + 3) << 24 | p.get(at) << 16 | p.get(at + 1) << 8 | p.get(at + 2);
    }

    public int[] getRGB(int x, int y, int w, int h, int[] to, int offset, int line) {
        var all = to == null ? new int[offset + h * line] : to;
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                all[offset + j * line + i] = getRGB(x + i, y + j);
            }
        }
        return all;
    }

    public void setRGB(int x, int y, int argb) {
        int at = place(x, y);
        var p = pixels();
        p.set(at, argb >> 16 & 255);
        p.set(at + 1, argb >> 8 & 255);
        p.set(at + 2, argb & 255);
        p.set(at + 3, clear() ? argb >>> 24 : 255);
        changed = true;
    }

    public WritableRaster getRaster() {
        return new WritableRaster(this);
    }

    public Raster getData() {
        return getRaster();
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getType() {
        return type;
    }

    public void flush() {
    }
}
