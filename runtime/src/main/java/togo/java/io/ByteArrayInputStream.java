package togo.java.io;

import java.io.InputStream;
import java.util.Arrays;
import java.util.Objects;

/** TeaVM's own does not go on after readNBytes and readAllBytes, so that the next call would get the same bytes again. */
public class ByteArrayInputStream extends InputStream {

    protected byte[] buf;
    protected int pos, mark, count;

    public ByteArrayInputStream(byte[] buf) {
        this(buf, 0, buf.length);
    }

    public ByteArrayInputStream(byte[] buf, int offset, int length) {
        this.buf = buf;
        pos = mark = offset;
        count = Math.min(offset + length, buf.length);
    }

    @Override
    public int read() {
        return pos < count ? buf[pos++] & 255 : -1;
    }

    @Override
    public int read(byte[] to, int offset, int length) {
        Objects.checkFromIndexSize(offset, length, to.length);
        if (pos >= count) {
            return -1;
        }
        int many = Math.min(length, count - pos);
        System.arraycopy(buf, pos, to, offset, many);
        pos += many;
        return many;
    }

    @Override
    public byte[] readAllBytes() {
        return readNBytes(Integer.MAX_VALUE);
    }

    @Override
    public byte[] readNBytes(int length) {
        if (length < 0) {
            throw new IllegalArgumentException("len < 0");
        }
        int from = Math.min(pos, count), many = Math.min(length, count - from);
        pos = from + many;
        return Arrays.copyOfRange(buf, from, from + many);
    }

    @Override
    public long skip(long many) {
        long step = Math.clamp(many, 0L, (long) Math.max(0, count - pos));
        pos += (int) step;
        return step;
    }

    @Override
    public int available() {
        return Math.max(0, count - pos);
    }

    @Override
    public boolean markSupported() {
        return true;
    }

    @Override
    public void mark(int limit) {
        mark = pos;
    }

    @Override
    public void reset() {
        pos = mark;
    }

    @Override
    public void close() {
    }
}
