package demo.parity;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.IntBinaryOperator;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Says what many parts of the JDK do, so that one can see whether they do the same in the browser. */
public class Main {

    sealed interface Shape permits Circle, Box {
    }

    record Circle(double radius) implements Shape {
    }

    record Box(int wide, int high) implements Shape {
    }

    enum Color {
        RED, GREEN, BLUE;

        Color next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private static int number;

    static void say(String what, Object value) {
        System.out.println("SAYS " + what + " = " + value);
    }

    interface Work {
        void run() throws Throwable;
    }

    static void part(String name, Work work) {
        try {
            work.run();
        } catch (Throwable e) {
            say(name, "FAILED " + e);
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        part("random", Main::random);
        part("text", Main::text);
        part("numbers", Main::numbers);
        part("order", Main::order);
        part("collections", Main::collections);
        part("streams", Main::streams);
        part("threads", Main::threads);
        part("bytes", Main::bytes);
        part("pictures", Main::pictures);
        part("language", Main::language);
        part("time", Main::time);
        System.out.println("SAYS done");
    }

    static void dice(String name, RandomGenerator r) {
        say(name + " ints", r.nextInt() + " " + r.nextInt(100) + " " + r.nextInt(64) + " " + r.nextInt(1_000_000) + " " + r.nextInt(-7, 9) + " " + r.nextInt(5, 105) + " " + r.nextInt((1 << 30) + 1));
        say(name + " longs", r.nextLong() + " " + r.nextLong(1000) + " " + r.nextLong(-5, 1L << 40) + " " + r.nextLong(1L << 33));
        say(name + " floats", r.nextFloat() + " " + r.nextFloat(3) + " " + r.nextFloat(-2, 2));
        say(name + " doubles", r.nextDouble() + " " + r.nextDouble(Math.PI) + " " + r.nextDouble(-1, 1));
        say(name + " others", r.nextBoolean() + " " + r.nextBoolean() + " " + (r instanceof Random old ? old.nextGaussian() + " " + old.nextGaussian() : "")); // the others draw other numbers in the browser
        var bytes = new byte[11];
        r.nextBytes(bytes);
        say(name + " bytes", Arrays.toString(bytes));
        say(name + " streams", r.ints(5, 0, 10).boxed().toList() + " " + r.doubles(2).boxed().toList() + " " + r.longs(2).boxed().toList());
        double sum = 0;
        for (int i = 0; i < 2000; i++) {
            sum += r.nextDouble() * r.nextInt(1000);
        }
        say(name + " many", sum + " " + r.nextInt());
    }

    static void random() {
        for (long seed : new long[] {0, 1, 42, -7, 1234567890123L}) {
            dice("Random " + seed, new Random(seed));
            dice("L64X128MixRandom " + seed, RandomGeneratorFactory.of("L64X128MixRandom").create(seed));
            dice("SplittableRandom " + seed, new SplittableRandom(seed));
        }
        var cards = new ArrayList<>(IntStream.range(0, 20).boxed().toList());
        Collections.shuffle(cards, new Random(5));
        say("shuffle", cards);
        say("hash", mix(12345) + " " + "Hello".hashCode() + " " + List.of(1, 2, 3).hashCode() + " " + Objects.hash(1, "a", 2.5) + " " + new Box(3, 4).equals(new Box(3, 4)) + " " + Double.hashCode(0.1) + " " + Arrays.hashCode(new float[] {1, 2}));
    }

    static int mix(int h) {
        h = (h ^ h >>> 16) * 0x7feb352d;
        h = (h ^ h >>> 15) * 0x846ca68b;
        return h ^ h >>> 16;
    }

    static void text() {
        say("format", String.format("%d %,d %05d %x %08X %.0f %.1f %.3f %,.2f %8.2f|%-8s|%8s|%c %b %% %s", 42, 1234567, 42, 255, 48879, 2.5, 0.25, Math.PI, 9876543.215, 1.005, "ab", "cd", 'x', true, List.of(1, 2)));
        say("format powers", String.format("%e %.2e %.0e %E %10.1e|%e %e", 12345.678, 0.00012345, 5.5, 1e100, -3.0, 0.0, 9.9999999));
        say("format halves", String.format("%.0f %.0f %.0f %.1f %.1f %.2f", 0.5, 1.5, 3.5, 0.05, 0.15, 1.255));
        say("format more", String.format("%+d|% d|%(d|%(,.2f|%-6d|%06.1f|%#x|%o|%x|%2$s|%<s|%6$08.3f|%g|%g|%.3g|%g|%S|%h|%.2s|%5c|%n|%b|%s", 5, 6, -7, -1234.5, 8, -2.25, 255, 8, -1L, 0.0001234, 123456.0, 1234567.0, 0.0, "up", "hash", "long", 'c', null, null).replace("\n", "/"));
        say("format big", String.format("%d %.3f %,d %f %.0f %.1f %.3f", new java.math.BigInteger("123456789012345678901"), new java.math.BigDecimal("1.0005"), -1234567, 1e15, 1e20, 0.04, 1e-10));
        var wrong = new ArrayList<String>();
        for (Work w : List.<Work>of(() -> String.format("%d", 1.5), () -> String.format("%d"), () -> String.format("%q", 1), () -> String.format("%.2f", 3))) {
            try {
                w.run();
                wrong.add("fine");
            } catch (java.util.IllegalFormatException e) {
                wrong.add("wrong");
            } catch (Throwable e) {
                wrong.add(e.toString());
            }
        }
        say("format wrong", wrong);
        say("format locale", String.format(Locale.ROOT, "%.2f", 1234.5) + " " + "%d of %d".formatted(3, 4));
        say("floats", 1.0f + " " + 0.1f + " " + 1e10f + " " + 1.17549435E-38f + " " + 3.4028235e38f + " " + (0.1f + 0.2f) + " " + 1e-3f + " " + 123456.789f);
        say("doubles", 1.0 + " " + 0.1 + " " + 1e21 + " " + 1e-7 + " " + (0.1 + 0.2) + " " + 123456789.125 + " " + 100.0 + " " + 1e7 + " " + Double.MIN_VALUE + " " + Double.MAX_VALUE + " " + 0.0 / 0 + " " + -1 / 0.0 + " " + -0.0);
        say("parts", Arrays.toString("a, b,, c,,".split(",")) + Arrays.toString("one  two".split(" +")) + Arrays.toString("a1b22c".split("(?<=\\d)(?=\\D)")) + " " + "  x ".strip() + "|" + "ab".repeat(3) + " " + String.join("-", "a", "b") + " " + "a\nb\n".lines().toList() + " " + " ".isBlank());
        say("case", "Straße ÄÖ".toUpperCase(Locale.ROOT) + " " + "ÀB".toLowerCase(Locale.ROOT) + " " + "abc".compareTo("abd") + " " + "Äb".codePointAt(0) + " " + "😀x".codePoints().boxed().toList() + " " + "😀".length());
        var m = Pattern.compile("(\\w+)@(\\w+)\\.com").matcher("ann@home.com, bob@work.com");
        say("regex", m.replaceAll("$2/$1") + " " + Pattern.compile("(?i)B+").splitAsStream("abBcbd").toList() + " " + Pattern.compile("\\d+").matcher("a12b345").results().map(r -> r.group() + r.start()).toList() + " " + "x1y2".replaceAll("[0-9]", "#"));
        say("regex names", Pattern.compile("[\\p{L}]+(?:'\\p{L}+)*'?|[.,!?;:—…]|\\S").matcher("Don't stop—now, größer!").results().map(r -> r.group()).toList());
        say("builder", new StringBuilder("hello").insert(0, 1.5).reverse().append('c').append(true).deleteCharAt(0).replace(0, 2, "__"));
        say("numbers", Integer.parseInt("-12") + " " + Integer.toHexString(-1) + " " + Integer.toBinaryString(10) + " " + Integer.toString(255, 36) + " " + Long.parseLong("123456789012") + " " + Double.parseDouble(" 1.5e3 ") + " " + Float.parseFloat("0.1") + " " + Integer.toUnsignedString(-1) + " " + Long.toHexString(-255L));
        try {
            Integer.parseInt("x");
        } catch (NumberFormatException e) {
            say("no number", e.getClass().getSimpleName());
        }
    }

    static int[] few(int n) {
        return new int[n];
    }

    static void numbers() {
        double x = 0.7;
        say("round", Math.round(2.5) + " " + Math.round(-2.5) + " " + Math.round(0.49999999999999994) + " " + Math.round(1e18) + " " + Math.round(2.5f) + " " + Math.rint(2.5) + " " + Math.floorMod(-7, 3) + " " + Math.floorDiv(-7, 3) + " " + Math.ceilDiv(7, 2));
        say("cast", (int) 3e9 + " " + (int) Double.NaN + " " + (long) 1e30 + " " + (byte) 200 + " " + (short) 40000 + " " + (char) 65 + " " + (int) -1.9f + " " + (float) 0.1 + " " + (float) 16777217 + " " + 7 / 2 + " " + -7 / 2 + " " + -7 % 3 + " " + 5.5 % 2);
        say("overflow", Integer.MAX_VALUE + 1 + " " + 123456789 * 987654321 + " " + 123456789012L * 987654321098L + " " + (1 << 33) + " " + (1L << 33) + " " + (-8 >>> 1) + " " + (-8L >>> 1) + " " + Math.multiplyHigh(1L << 62, 12));
        say("bits", Float.floatToRawIntBits(1.1f) + " " + Double.doubleToLongBits(1.1) + " " + Float.intBitsToFloat(1066192077) + " " + Integer.bitCount(12345) + " " + Integer.numberOfLeadingZeros(77) + " " + Long.numberOfTrailingZeros(1L << 40) + " " + Integer.reverse(5) + " " + Integer.rotateLeft(-5, 7) + " " + Long.rotateRight(99L, 13) + " " + Integer.highestOneBit(100) + " " + Integer.reverseBytes(0x01020304) + " " + Float.floatToFloat16(1.5f) + " " + Float.float16ToFloat((short) 15872));
        say("math", rough(Math.sin(x), Math.cos(x), Math.tan(x), Math.asin(x), Math.acos(x), Math.atan(x), Math.atan2(x, -x), Math.exp(x), Math.log(x), Math.log10(x), Math.log1p(x), Math.expm1(x), Math.sinh(x), Math.cosh(x), Math.tanh(x), Math.pow(x, 2.2), Math.cbrt(x), Math.hypot(x, 3), Math.toRadians(90), Math.IEEEremainder(5.3, 2)));
        say("exact", Math.sqrt(2) + " " + Math.fma(1.5, 2.5, 3.5) + " " + Math.abs(-0.0) + " " + Math.max(-0.0, 0.0) + " " + Math.min(1, Double.NaN) + " " + Math.signum(-3.0) + " " + Math.clamp(7L, 1, 5) + " " + Math.clamp(-2.5, -1.0, 1.0) + " " + Math.ulp(1.0) + " " + Math.nextUp(1f) + " " + Math.scalb(1.5, 4) + " " + Math.getExponent(1000.0) + " " + Math.ceil(-0.5) + " " + Math.floor(-0.5));
        for (Work w : List.<Work>of(() -> Math.toIntExact(1L << 40), () -> Math.addExact(Integer.MAX_VALUE, 1), () -> say("never", 1 / (number - number)), () -> say("never", few(3)[number + 5]), () -> say("never", (String) (Object) 5), () -> Objects.requireNonNull(null, "gone"), () -> List.of(1).add(2), () -> new ArrayList<>(List.of(1)).get(3))) {
            try {
                w.run();
                say("exception", "none");
            } catch (Throwable e) {
                say("exception", e.getClass().getSimpleName());
            }
        }
    }

    /** Every pair of operators, once with the first two in parentheses and once with the last two. */
    static void order() {
        double a = 7.25 + number, b = 2.5 + number, c = 1.75 + number;
        say("doubles 1", ((a + b) + c) + " " + ((a - b) + c) + " " + ((a * b) + c) + " " + ((a / b) + c) + " " + ((a % b) + c) + " " + ((a + b) - c) + " " + ((a - b) - c) + " " + ((a * b) - c) + " " + ((a / b) - c) + " " + ((a % b) - c));
        say("doubles 2", ((a + b) * c) + " " + ((a - b) * c) + " " + ((a * b) * c) + " " + ((a / b) * c) + " " + ((a % b) * c) + " " + ((a + b) / c) + " " + ((a - b) / c) + " " + ((a * b) / c) + " " + ((a / b) / c) + " " + ((a % b) / c));
        say("doubles 3", ((a + b) % c) + " " + ((a - b) % c) + " " + ((a * b) % c) + " " + ((a / b) % c) + " " + ((a % b) % c));
        say("doubles 4", (a + (b + c)) + " " + (a + (b - c)) + " " + (a + (b * c)) + " " + (a + (b / c)) + " " + (a + (b % c)) + " " + (a - (b + c)) + " " + (a - (b - c)) + " " + (a - (b * c)) + " " + (a - (b / c)) + " " + (a - (b % c)));
        say("doubles 5", (a * (b + c)) + " " + (a * (b - c)) + " " + (a * (b * c)) + " " + (a * (b / c)) + " " + (a * (b % c)) + " " + (a / (b + c)) + " " + (a / (b - c)) + " " + (a / (b * c)) + " " + (a / (b / c)) + " " + (a / (b % c)));
        say("doubles 6", (a % (b + c)) + " " + (a % (b - c)) + " " + (a % (b * c)) + " " + (a % (b / c)) + " " + (a % (b % c)) + " " + -(a + b) + " " + -(a % b) + " " + -(-a) + " " + (a - -b) + " " + (-a % b) + " " + (a % -b));
        float f = 7.25f + number, g = 2.3f + number, h = 1.7f + number;
        float walk = 0;
        for (int step = 1; step < 3000; step++) {
            walk = walk + (float) Math.sqrt(step) * 0.02f - walk / 7.3f * g;
        }
        say("floats 1", walk + " " + (f / (g / h)) + " " + (f * g % h) + " " + (f * (g + h)) + " " + (f % (g * h)) + " " + (f / (g * h)) + " " + (f - (g - h)) + " " + (f * g * h) + " " + (f + g + h) + " " + (f / g));
        int i = 1234567 + number, j = 789 + number, k = 37 + number;
        say("ints 1", (i % (j * k)) + " " + (i / (j * k)) + " " + (i % (j / k)) + " " + (i / (j / k)) + " " + (i - (j - k)) + " " + (i * (j % k)) + " " + (i % (j % k)) + " " + (i / (j % k)) + " " + (i * j * k) + " " + (i / j * k) + " " + -(i - j));
        say("ints 2", (i & (j | k)) + " " + (i | j & k) + " " + (i ^ (j + k)) + " " + (i + (j ^ k)) + " " + (i - (j & k)) + " " + (i << (j & 3)) + " " + (i >> (k - 35)) + " " + ((i - j) >>> k) + " " + (i * (j << 2)) + " " + (~i + ~(j ^ k)) + " " + ((i & j) == (j & i)) + " " + (-i >>> 28) + " " + ((i ^ j) % k));
        long l = 123456789012L + number, m = 98765 + number, n = 41 + number;
        say("longs 1", (l % (m * n)) + " " + (l / (m * n)) + " " + (l % (m / n)) + " " + (l / (m / n)) + " " + (l - (m - n)) + " " + (l * (m % n)) + " " + (l % (m % n)) + " " + (l * l * m) + " " + -(l - m) + " " + (l & (m | n)) + " " + (l ^ m + n) + " " + (l << (m & 63)) + " " + (l >> (n - 20)) + " " + (-l >>> 60) + " " + ((l - m) >>> n) + " " + (int) (l * m) + " " + (l + i * j));
        boolean p = i > j, q = j < k;
        say("truth", (p && (q || !p)) + " " + (p != q) + " " + (p ^ q & p) + " " + (!(p && q)) + " " + ((p ? i : j) + (q ? 1 : 2)) + " " + (a > b == b > c) + " " + (int) (a * (b - c)) + " " + (long) (a / (b * c)) + " " + (int) (a % (b * c)));
    }

    /** The last digits may be different, as on different computers. */
    static List<String> rough(double... all) {
        return DoubleStream.of(all).mapToObj(d -> String.format("%.12f", d)).toList();
    }

    static void collections() {
        var words = new TreeMap<String, Integer>(Comparator.reverseOrder());
        for (String w : "the cat and the dog and the bird".split(" ")) {
            words.merge(w, 1, Integer::sum);
        }
        say("tree", words + " " + words.firstKey() + " " + words.headMap("cat") + " " + words.ceilingEntry("c") + " " + words.descendingMap());
        var recent = new LinkedHashMap<Integer, String>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, String> eldest) {
                return size() > 3;
            }
        };
        for (int i = 0; i < 5; i++) {
            recent.put(i, "v" + i);
            recent.get(2);
        }
        say("recent", recent + " " + recent.computeIfAbsent(9, k -> "nine") + " " + recent.getOrDefault(77, "?"));
        var colors = new EnumMap<Color, Integer>(Color.class);
        colors.put(Color.BLUE, 1);
        colors.put(Color.RED, 2);
        say("enums", colors + " " + Color.valueOf("GREEN").next() + " " + Color.BLUE.next() + " " + (Color.RED.compareTo(Color.BLUE) < 0));
        var queue = new PriorityQueue<int[]>(Comparator.comparingInt(a -> a[1]));
        for (int i = 0; i < 10; i++) {
            queue.add(new int[] {i, i * 7 % 10});
        }
        say("queue", IntStream.range(0, 10).mapToObj(i -> queue.poll()[0]).toList());
        var deque = new ArrayDeque<>(List.of(1, 2, 3));
        deque.addFirst(0);
        deque.removeLast();
        var bits = new BitSet();
        bits.set(3, 7);
        bits.clear(5);
        say("others", deque + " " + bits + " " + bits.cardinality() + " " + bits.nextClearBit(3) + " " + Collections.max(List.of(3, 9, 2)) + " " + Collections.nCopies(2, "x") + " " + List.of(1, 2, 3).reversed() + " " + new ArrayList<>(List.of(1, 2)).getLast());
        int[] some = {5, 3, 9, 1};
        Arrays.sort(some);
        var boxed = new Integer[] {5, 3, 9, 1};
        Arrays.sort(boxed, Comparator.comparing((Integer i) -> i % 3).thenComparing(Comparator.reverseOrder()));
        say("arrays", Arrays.toString(some) + " " + Arrays.binarySearch(some, 5) + " " + Arrays.toString(boxed) + " " + Arrays.deepToString(new int[][] {{1}, {2, 3}}) + " " + Arrays.equals(new int[] {1}, new int[] {1}) + " " + Arrays.toString(Arrays.copyOfRange(some, 1, 6)));
        var shared = new ConcurrentHashMap<String, Integer>();
        shared.merge("a", 1, Integer::sum);
        shared.merge("a", 1, Integer::sum);
        say("shared", shared + " " + shared.putIfAbsent("b", 3) + " " + shared.compute("a", (k, v) -> v + 5));
    }

    static void streams() {
        say("collect", Stream.of("pear", "fig", "apple", "date").collect(Collectors.groupingBy(String::length, TreeMap::new, Collectors.joining("+"))) + " " + Stream.of(1, 2, 3, 4).collect(Collectors.partitioningBy(i -> i > 2, Collectors.counting())));
        say("ints", IntStream.rangeClosed(1, 10).parallel().filter(i -> i % 3 == 0).map(i -> i * i).sum() + " " + IntStream.of(3, 1, 2).sorted().boxed().toList() + " " + IntStream.range(0, 5).mapToObj(i -> "n" + i).collect(Collectors.toList()) + " " + IntStream.range(0, 5).summaryStatistics().getAverage() + " " + IntStream.iterate(1, i -> i < 100, i -> i * 3).boxed().toList());
        say("doubles", DoubleStream.of(1, 2, 4).average().orElse(0) + " " + DoubleStream.of(0.5, 0.25, 0.125).sum() + " " + DoubleStream.of(1, 5).max().getAsDouble() + " " + Arrays.toString(DoubleStream.iterate(1, d -> d / 2).limit(4).toArray()));
        say("more", Stream.of(List.of(1, 2), List.of(3)).flatMap(List::stream).map(i -> i * 2).reduce(0, Integer::sum) + " " + Stream.of(5, 3, 8).sorted(Comparator.reverseOrder()).skip(1).findFirst().get() + " " + Stream.of("a", "b", "a").distinct().count() + " " + Stream.of(1, 2, 3, 4).takeWhile(i -> i < 3).toList() + " " + Stream.of(1, 2, 3).anyMatch(i -> i == 2) + " " + Stream.of("x", "yy").collect(Collectors.toMap(s -> s, String::length)) + " " + Stream.iterate(1, i -> i + 1).mapMulti((Integer i, java.util.function.Consumer<Object> c) -> { c.accept(i); c.accept(-i); }).limit(4).toList());
    }

    static void threads() throws Exception {
        var pool = Executors.newFixedThreadPool(3);
        var sum = new AtomicInteger();
        var latch = new CountDownLatch(10);
        for (int i = 0; i < 10; i++) {
            int n = i;
            pool.submit(() -> {
                sum.addAndGet(n);
                latch.countDown();
            });
        }
        latch.await();
        say("pool", sum + " " + pool.submit(() -> "called").get() + " " + pool.invokeAll(List.<Callable<Integer>>of(() -> 1, () -> 2)).stream().map(f -> {
            try {
                return f.get();
            } catch (Exception e) {
                return -1;
            }
        }).toList());
        try {
            pool.submit(() -> {
                throw new IllegalStateException("inside");
            }).get();
        } catch (ExecutionException e) {
            say("failed", e.getCause());
        }
        pool.shutdown();
        say("ended", pool.awaitTermination(1, TimeUnit.SECONDS) + " " + pool.isTerminated());
        var queue = new LinkedBlockingQueue<Integer>(2);
        var writer = Thread.ofVirtual().name("writer").start(() -> {
            try {
                for (int i = 0; i < 5; i++) {
                    queue.put(i);
                }
                queue.put(-1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        var got = new ArrayList<Integer>();
        for (int v; (v = queue.take()) >= 0;) {
            got.add(v);
        }
        writer.join();
        say("queue", got + " " + queue.poll(5, TimeUnit.MILLISECONDS) + " " + writer.isAlive() + " " + new LinkedBlockingDeque<>(List.of(1, 2)).pollLast());
        say("future", CompletableFuture.supplyAsync(() -> 20).thenApply(i -> i + 1).thenCombine(CompletableFuture.completedFuture(2), (a, b) -> a * b).get() + " " + CompletableFuture.supplyAsync(() -> {
            throw new IllegalStateException("no");
        }).exceptionally(e -> e.getClass().getSimpleName()).join());
        var lock = new ReentrantLock();
        var full = lock.newCondition();
        var turn = new int[1];
        var other = new Thread(() -> {
            lock.lock();
            try {
                turn[0] = 1;
                full.signalAll();
            } finally {
                lock.unlock();
            }
        }, "other");
        lock.lock();
        try {
            other.start();
            while (turn[0] == 0) {
                full.await();
            }
        } finally {
            lock.unlock();
        }
        var doors = new Semaphore(1);
        doors.acquire();
        var adder = new LongAdder();
        adder.add(5);
        adder.increment();
        say("locks", turn[0] + " " + other.getName() + " " + doors.tryAcquire() + " " + doors.tryAcquire(3, TimeUnit.MILLISECONDS) + " " + adder.sum() + " " + lock.isLocked());
        var sleeper = Thread.ofPlatform().daemon().start(() -> {
            try {
                Thread.sleep(60_000);
            } catch (InterruptedException e) {
                turn[0] = 7;
            }
        });
        Thread.sleep(2);
        sleeper.interrupt();
        sleeper.join();
        say("interrupted", turn[0]);
        var local = ThreadLocal.withInitial(() -> 3);
        local.set(4);
        var seen = new int[1];
        var asks = new Thread(() -> seen[0] = local.get());
        asks.start();
        asks.join();
        say("local", local.get() + " " + seen[0]);
        var plan = Executors.newSingleThreadScheduledExecutor();
        var ticks = new CountDownLatch(3);
        plan.scheduleAtFixedRate(ticks::countDown, 1, 2, TimeUnit.MILLISECONDS);
        say("ticks", ticks.await(2, TimeUnit.SECONDS));
        plan.shutdownNow();
    }

    static void bytes() throws Exception {
        for (int length : new int[] {0, 3, 55, 56, 64, 1000}) {
            var data = new byte[length];
            for (int i = 0; i < length; i++) {
                data[i] = (byte) (i * 31);
            }
            say("digest " + length, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)) + " " + HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(data)));
        }
        say("uuid", UUID.nameUUIDFromBytes("abc".getBytes(StandardCharsets.UTF_8)));
        say("base64", Base64.getEncoder().encodeToString("grüße!".getBytes(StandardCharsets.UTF_8)) + " " + new String(Base64.getDecoder().decode("Z3LDvMOfZSE="), StandardCharsets.UTF_8));
        var b = ByteBuffer.allocate(40).order(ByteOrder.LITTLE_ENDIAN).putInt(0x01020304).putFloat(1.5f).putLong(-3).putDouble(0.1).putShort((short) -2);
        b.flip();
        say("buffer", b.remaining() + " " + b.get(0) + " " + b.order(ByteOrder.BIG_ENDIAN).getInt() + " " + b.order(ByteOrder.LITTLE_ENDIAN).getFloat() + " " + b.getLong() + " " + b.getDouble() + " " + b.getShort() + " " + b.hasRemaining());
        var shorts = ByteBuffer.wrap(new byte[] {1, 0, 2, 0}).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        say("shorts", shorts.get(1) + " " + shorts.remaining());
        var out = new java.io.ByteArrayOutputStream();
        try (var zip = new java.util.zip.GZIPOutputStream(out)) {
            zip.write("again and again and again".getBytes(StandardCharsets.UTF_8));
        }
        say("gzip", new String(new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(out.toByteArray())).readAllBytes(), StandardCharsets.UTF_8));
        try (var in = new java.io.BufferedReader(new java.io.InputStreamReader(Main.class.getResourceAsStream("/data/words.txt"), StandardCharsets.UTF_8))) {
            say("resource", in.lines().map(String::toUpperCase).toList());
        }
        say("missing", Main.class.getResourceAsStream("/data/none.txt"));
        java.io.InputStream parts = new java.io.ByteArrayInputStream("one two three four".getBytes(StandardCharsets.UTF_8));
        say("parts", new String(parts.readNBytes(4)) + "|" + (char) parts.read() + "|" + new String(parts.readNBytes(3)) + "|" + parts.skip(2) + "|" + parts.available() + "|" + new String(parts.readAllBytes()) + "|" + parts.readAllBytes().length + "|" + parts.read());
        var data = new java.io.DataInputStream(new java.io.ByteArrayInputStream(new byte[] {0, 0, 1, 2, 63, -128, 0, 0}));
        say("data", data.readInt() + " " + data.readFloat());
    }

    /** PNG files of all kinds, with all filters. */
    static void pictures() throws Exception {
        for (String name : List.of("gray16", "gray8", "gray2", "rgb8", "rgba8", "rgb16", "graya8", "palette4", "palette8")) {
            java.awt.image.BufferedImage image;
            try (var in = Main.class.getResourceAsStream("/data/" + name + ".png")) {
                image = javax.imageio.ImageIO.read(in);
            }
            var raster = image.getRaster();
            say(name, image.getWidth() + " x " + image.getHeight() + ", type " + image.getType() + ", " + raster.getNumBands());
            for (int band = 0; band < raster.getNumBands(); band++) {
                say(name + " " + band, Arrays.toString(raster.getSamples(0, 0, 13, 11, band, (int[]) null)) + " " + raster.getSample(5, 7, band) + " " + Arrays.toString(raster.getSamples(3, 4, 2, 3, band, new int[8])));
            }
            if (!name.startsWith("gray") && !name.equals("rgb16")) { // Java makes gray lighter on its way to red, green and blue
                say(name + " colors", Arrays.toString(image.getRGB(0, 0, 13, 11, null, 0, 13)));
            }
        }
        say("place", (Main.class.getResource("/data/words.txt") != null) + " " + Main.class.getResource("/data/none.txt"));
    }

    static String describe(Object o) {
        return switch (o) {
            case null -> "nothing";
            case Circle(double r) when r > 10 -> "a big circle";
            case Circle c -> "a circle of " + c.radius();
            case Box(int w, int h) -> "a box of " + w * h;
            case Color c when c == Color.RED -> "red";
            case String s -> "text of " + s.length();
            case int[] a -> "ints " + a.length;
            default -> o.getClass().getSimpleName();
        };
    }

    static void language() {
        say("switch", Stream.of(new Circle(1), new Circle(11), new Box(2, 3), Color.RED, "four", new int[2], 5).map(Main::describe).toList() + describe(null));
        say("records", new Box(1, 2) + " " + new Box(1, 2).equals(new Box(1, 2)));
        IntBinaryOperator add = Integer::sum;
        var text = """
                Hello "you",
                  \tthere\
                """;
        say("lambda", add.applyAsInt(3, 4) + " " + text);
        String day = "TUE";
        say("yield", switch (day) {
            case "MON", "TUE" -> {
                int n = day.length();
                yield n * 2;
            }
            default -> 0;
        });
        try (var a = new Closes("a"); var b = new Closes("b")) {
            throw new IllegalStateException("body " + a.name + b.name);
        } catch (IllegalStateException e) {
            say("closes", e.getMessage() + " " + Arrays.toString(e.getSuppressed()));
        }
        say("class", Box.class.getName() + " " + Box.class.getSimpleName() + " " + new int[0].getClass().getName() + " " + Color.RED.getDeclaringClass().getSimpleName() + " " + Color.class.getEnumConstants().length);
        int i = 5;
        i += 3.7;
        char c = 'a';
        c += 1;
        say("compound", i + " " + c + " " + (char) (c + 1) + (5 & 3 | 8 ^ 2) + " " + (byte) (127 + 1) + " " + 'a' + 1);
    }

    record Closes(String name) implements AutoCloseable {
        @Override
        public void close() {
            throw new IllegalArgumentException("close " + name);
        }
    }

    static void time() {
        say("time", Duration.ofMillis(3_723_004) + " " + Duration.ofSeconds(90).toMinutes() + " " + Duration.ofMillis(1500).toNanos() + " " + LocalDate.of(2024, 2, 28).plusDays(2) + " " + LocalDate.parse("2025-03-01").getDayOfWeek() + " " + java.time.Instant.ofEpochSecond(1_700_000_000) + " " + TimeUnit.HOURS.toSeconds(2));
    }
}
