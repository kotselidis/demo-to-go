package demo.brain;

import java.util.function.LongConsumer;
import togo.web.Resources;

/** The two files with the brain. They are beside the page, packed, and the browser keeps them for the next time if it has room. */
enum Data {

    WIRING("wiring.bin", 49_226_783),
    SHAPES("shapes.bin", 117_421_825);

    final String file;
    final long packed; // bytes to download

    Data(String file, long packed) {
        this.file = file;
        this.packed = packed;
    }

    /** @param progress hears how many bytes have come */
    byte[] fetch(LongConsumer progress) {
        return Resources.fetch("data/" + file + ".gz", progress);
    }
}
