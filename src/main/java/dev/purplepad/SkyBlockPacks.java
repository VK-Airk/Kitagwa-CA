package dev.purplepad;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

public final class SkyBlockPacks {
    private SkyBlockPacks() {}

    // Minecraft supplies packs in ascending priority. The serial between server/ and the UUID changes.
    public static <T> List<T> reorder(List<T> packs, Function<T,String> id, Predicate<T> enabledServer) {
        int firstLocal = -1;
        for (int i = 0; i < packs.size(); i++) {
            T pack = packs.get(i);
            String name = id.apply(pack);
            if (firstLocal < 0 && name.startsWith("file/")) firstLocal = i;
            if (firstLocal >= 0 && name.startsWith("server/")
                    && name.endsWith("/242681e6-5e10-3cc8-8a64-451bdbf97e0b") && enabledServer.test(pack)) {
                var result = new ArrayList<>(packs);
                result.add(firstLocal, result.remove(i));
                return List.copyOf(result);
            }
        }
        return packs;
    }
}
