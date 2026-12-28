package uk.ac.manchester.tornado.api.math;

/** What kernels calculate with, for Java that calculates the same. */
public class TornadoMath {

    public static float exp(float a) {
        return (float) Math.exp(a);
    }

    public static float sqrt(float a) {
        return (float) Math.sqrt(a);
    }

    public static float floor(float a) {
        return (float) Math.floor(a);
    }

    public static float sin(float a) {
        return (float) Math.sin(a);
    }

    public static float cos(float a) {
        return (float) Math.cos(a);
    }

    public static float tan(float a) {
        return (float) Math.tan(a);
    }

    public static float tanh(float a) {
        return (float) Math.tanh(a);
    }

    public static float log(float a) {
        return (float) Math.log(a);
    }

    public static float asin(float a) {
        return (float) Math.asin(a);
    }

    public static float acos(float a) {
        return (float) Math.acos(a);
    }

    public static float atan(float a) {
        return (float) Math.atan(a);
    }

    public static float ceil(float a) {
        return (float) Math.ceil(a);
    }

    public static float log10(float a) {
        return (float) Math.log10(a);
    }

    public static float cbrt(float a) {
        return (float) Math.cbrt(a);
    }

    public static float pow(float a, float b) {
        return (float) Math.pow(a, b);
    }

    public static float atan2(float a, float b) {
        return (float) Math.atan2(a, b);
    }

    public static float fract(float a) {
        return a - (float) Math.floor(a);
    }

    public static float toRadians(float a) {
        return (float) Math.toRadians(a);
    }

    public static float toDegrees(float a) {
        return (float) Math.toDegrees(a);
    }

    public static float signum(float a) {
        return Math.signum(a);
    }

    public static float clamp(float value, float least, float most) {
        return Math.max(least, Math.min(most, value));
    }

    public static float floatPI() {
        return (float) Math.PI;
    }

    public static double PI() {
        return Math.PI;
    }

    public static float log2(float a) {
        return log(a) / log(2f);
    }

    public static double exp(double a) {
        return Math.exp(a);
    }

    public static double sqrt(double a) {
        return Math.sqrt(a);
    }

    public static double floor(double a) {
        return Math.floor(a);
    }

    public static double sin(double a) {
        return Math.sin(a);
    }

    public static double cos(double a) {
        return Math.cos(a);
    }

    public static double tan(double a) {
        return Math.tan(a);
    }

    public static double tanh(double a) {
        return Math.tanh(a);
    }

    public static double log(double a) {
        return Math.log(a);
    }

    public static double asin(double a) {
        return Math.asin(a);
    }

    public static double acos(double a) {
        return Math.acos(a);
    }

    public static double atan(double a) {
        return Math.atan(a);
    }

    public static double ceil(double a) {
        return Math.ceil(a);
    }

    public static double log10(double a) {
        return Math.log10(a);
    }

    public static double cbrt(double a) {
        return Math.cbrt(a);
    }

    public static double pow(double a, double b) {
        return Math.pow(a, b);
    }

    public static double atan2(double a, double b) {
        return Math.atan2(a, b);
    }

    public static double fract(double a) {
        return a - Math.floor(a);
    }

    public static double toRadians(double a) {
        return Math.toRadians(a);
    }

    public static double toDegrees(double a) {
        return Math.toDegrees(a);
    }

    public static double signum(double a) {
        return Math.signum(a);
    }

    public static double clamp(double value, double least, double most) {
        return Math.max(least, Math.min(most, value));
    }

    public static float min(float a, float b) {
        return Math.min(a, b);
    }

    public static float max(float a, float b) {
        return Math.max(a, b);
    }

    public static float abs(float a) {
        return Math.abs(a);
    }

    public static double min(double a, double b) {
        return Math.min(a, b);
    }

    public static double max(double a, double b) {
        return Math.max(a, b);
    }

    public static double abs(double a) {
        return Math.abs(a);
    }

    public static long min(long a, long b) {
        return Math.min(a, b);
    }

    public static long max(long a, long b) {
        return Math.max(a, b);
    }

    public static long abs(long a) {
        return Math.abs(a);
    }

    public static int min(int a, int b) {
        return Math.min(a, b);
    }

    public static int max(int a, int b) {
        return Math.max(a, b);
    }

    public static int abs(int a) {
        return Math.abs(a);
    }

    public static long clamp(long value, long least, long most) {
        return Math.max(least, Math.min(most, value));
    }

    public static int clamp(int value, int least, int most) {
        return Math.max(least, Math.min(most, value));
    }
}
