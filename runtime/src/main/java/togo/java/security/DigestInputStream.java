package togo.java.security;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class DigestInputStream extends FilterInputStream {

    protected MessageDigest digest;

    public DigestInputStream(InputStream in, MessageDigest digest) {
        super(in);
        this.digest = digest;
    }

    public MessageDigest getMessageDigest() {
        return digest;
    }

    @Override
    public int read() throws IOException {
        int one = in.read();
        if (one >= 0) {
            digest.update((byte) one);
        }
        return one;
    }

    @Override
    public int read(byte[] to, int at, int size) throws IOException {
        int n = in.read(to, at, size);
        if (n > 0) {
            digest.update(to, at, n);
        }
        return n;
    }
}
