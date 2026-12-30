package togo.java.awt.image;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Uint8ClampedArray;
import togo.java.awt.Graphics2D;

/** A picture in the memory of the browser. */
public final class BufferedImage {

    public static final int TYPE_INT_RGB = 1, TYPE_INT_ARGB = 2, TYPE_INT_BGR = 4, TYPE_3BYTE_BGR = 5, TYPE_4BYTE_ABGR = 6, TYPE_BYTE_GRAY = 10, TYPE_USHORT_GRAY = 11, TYPE_BYTE_BINARY = 12, TYPE_BYTE_INDEXED = 13, TYPE_CUSTOM = 0;

    private final int width, height, type;
    private JSObject canvas; // or null, as long as nobody needs it
    private JSObject exact; // what png.js has read, until somebody draws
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

    /** From a file whose numbers are known exactly. */
    public BufferedImage(JSObject exact, boolean isExact) {
        this.exact = exact;
        width = (int) togo.web.Js.number(exact, "width");
        height = (int) togo.web.Js.number(exact, "height");
        int bands = (int) togo.web.Js.number(exact, "bands"), bits = (int) togo.web.Js.number(exact, "bits");
        type = togo.web.Js.get(exact, "palette") != null ? togo.web.Js.number(exact, "deep") < 8 ? TYPE_BYTE_BINARY : TYPE_BYTE_INDEXED : bands == 1 ? bits == 16 ? TYPE_USHORT_GRAY : TYPE_BYTE_GRAY : bits == 16 || bands == 2 ? TYPE_CUSTOM : bands == 4 ? TYPE_4BYTE_ABGR : TYPE_3BYTE_BGR;
    }

    /** Before somebody draws. */
    private void loosen() {
        if (exact != null) {
            if (togo.web.Js.number(exact, "bits") == 16) {
                throw new UnsupportedOperationException("The browser cannot draw into a picture with 16 bits");
            }
            pixels();
            exact = null;
        }
    }

    /** Numbers of one band, as they are in the file. */
    void samples(int x, int y, int w, int h, int band, int[] to) {
        if (x < 0 || y < 0 || w < 0 || h < 0 || x > width - w || y > height - h || band < 0 || band >= bands() || to.length < w * h) {
            throw new ArrayIndexOutOfBoundsException("Coordinate out of bounds!");
        }
        var from = exact == null ? pixels() : togo.web.Js.get(exact, "samples");
        take(from, exact == null ? 4 : bands(), width, x, y, w, h, band, togo.web.Js.memory(to));
    }

    @JSBody(params = {"from", "step", "line", "x", "y", "w", "h", "band", "to"}, script = "for (var v_ = 0, n_ = 0; v_ < h; v_++) for (var u_ = 0, at_ = ((y + v_) * line + x) * step + band; u_ < w; u_++, at_ += step) to[n_++] = from[at_];")
    private static native void take(JSObject from, int step, int line, int x, int y, int w, int h, int band, JSObject to);

    @JSBody(params = "exact", script = "return togo.colors(exact);")
    private static native Uint8ClampedArray colors(JSObject exact);

    private boolean clear() {
        return type == TYPE_INT_ARGB || type == TYPE_4BYTE_ABGR;
    }

    int bands() {
        if (exact != null) {
            return (int) togo.web.Js.number(exact, "bands");
        }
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
        if (canvas == null) {
            pixels();
            canvas = canvas(width, height, true);
            changed = true;
        }
        if (changed) {
            show(canvas, seen, width, height);
            changed = false;
        }
        return canvas;
    }

    public Graphics2D createGraphics() {
        loosen();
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
            seen = exact != null ? colors(exact) : look(canvas, width, height);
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
        loosen();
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
