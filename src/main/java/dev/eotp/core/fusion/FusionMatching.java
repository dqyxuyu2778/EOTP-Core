package dev.eotp.core.fusion;

import java.util.Arrays;
import java.util.function.BiPredicate;

/** Injectors have no positional order. A narrow ingredient may overlap a tag in the same type. */
public final class FusionMatching {
    private FusionMatching() {}

    public static int[] assignment(int required, int present, BiPredicate<Integer, Integer> accepts) {
        if (required != present || required < 1 || required > FusionLayout.MATERIAL_LIMIT) return null;
        int[] owners = new int[present];
        Arrays.fill(owners, -1);
        for (int i = 0; i < required; ++i)
            if (!claim(i, owners, accepts, new boolean[present])) return null;
        int[] ordered = new int[required];
        for (int i = 0; i < present; ++i) ordered[owners[i]] = i;
        return ordered;
    }

    private static boolean claim(int need, int[] owners, BiPredicate<Integer, Integer> accepts, boolean[] used) {
        for (int i = 0; i < owners.length; ++i) {
            if (used[i] || !accepts.test(need, i)) continue;
            used[i] = true;
            if (owners[i] < 0 || claim(owners[i], owners, accepts, used)) {
                owners[i] = need;
                return true;
            }
        }
        return false;
    }
}
