package togo.patch.java.lang;

public final class Float {

    public static float float16ToFloat(short half) {
        int sign = half >> 15 & 1, power = half >> 10 & 31, rest = half & 1023;
        float size = power == 31 ? rest == 0 ? java.lang.Float.POSITIVE_INFINITY : java.lang.Float.NaN : power == 0 ? rest * 0x1p-24f : java.lang.Float.intBitsToFloat(power + 112 << 23 | rest << 13);
        return sign == 0 ? size : -size;
    }

    public static short floatToFloat16(float value) {
        int bits = java.lang.Float.floatToRawIntBits(value), sign = bits >>> 16 & 0x8000;
        float size = java.lang.Math.abs(value);
        if (size != size) {
            return (short) (sign | 0x7c00 | (bits & 0x7fffff) >> 13 | 0x200);
        }
        if (size >= 65520) {
            return (short) (sign | 0x7c00);
        }
        if (size < 0x1p-14f) { // in steps of 2^-24, to the nearest, and halves to even
            return (short) (sign | (int) java.lang.Math.rint(size * 0x1p24));
        }
        int all = (bits & 0x7fffffff) - (112 << 23), half = all >> 13, rest = all & 8191;
        return (short) (sign | half + (rest > 4096 || rest == 4096 && (half & 1) == 1 ? 1 : 0));
    }
}
