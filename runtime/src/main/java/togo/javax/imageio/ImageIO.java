package togo.javax.imageio;

import java.io.IOException;
import java.io.InputStream;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import togo.java.awt.image.BufferedImage;
import togo.web.Js;

/** The browser reads PNG, JPEG and whatever else it knows. */
public final class ImageIO {

    private ImageIO() {
    }

    public static BufferedImage read(InputStream in) throws IOException {
        try {
            return new BufferedImage(Js.await(read(Js.memory(in.readAllBytes()))));
        } catch (Js.Broken e) {
            return null; // as Java does with a file that is no picture
        }
    }

    @JSBody(params = "bytes", script = "return createImageBitmap(new Blob([bytes]), { colorSpaceConversion: 'none', premultiplyAlpha: 'none' }).then(function(image_) { var canvas_ = new OffscreenCanvas(image_.width, image_.height); canvas_.getContext('2d', { willReadFrequently: true }).drawImage(image_, 0, 0); return canvas_; });")
    private static native JSObject read(JSObject bytes);

    public static void setUseCache(boolean on) {
    }
}
