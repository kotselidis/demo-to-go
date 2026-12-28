package togo.patch.java.util;

import java.util.List;
import togo.java.util.Random;
import togo.java.util.random.RandomGenerator;

public final class Collections {

    public static void shuffle(List<?> list) {
        shuffle(list, new Random());
    }

    public static void shuffle(List<?> list, Random dice) {
        shuffle(list, (RandomGenerator) dice);
    }

    public static void shuffle(List<?> list, RandomGenerator dice) {
        for (int i = list.size(); i > 1; i--) {
            java.util.Collections.swap(list, i - 1, dice.nextInt(i));
        }
    }
}
