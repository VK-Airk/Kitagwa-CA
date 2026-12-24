package dev.purplepad;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Client-side Vincent forecast. Order and JVM shuffle must match the supplied Kotlin predictor. */
final class Vincent {
    private static final List<String> DYES = List.of(
        "Celeste", "Periwinkle", "Holly", "Brick Red", "Secret", "Sangria",
        "Celadon", "Pearlescent", "Midnight", "Necron", "Matcha", "Archfiend",
        "Bone", "Pelt", "Nadeshiko", "Frostbitten", "Iceberg", "Copper",
        "Dark Purple", "Treasure", "Flame", "Fossil", "Nyanza", "Wild Strawberry",
        "Livid", "Emerald", "Mythological", "Mocha", "Byzantium", "Jade",
        "Aquamarine", "Tentacle", "Cyclamen", "Dung", "Mango", "Carmine");
    // Early Spring 1, Year 1. https://app.skytools.app/blog/skyblock-calendar
    private static final long EPOCH = 1_560_275_700_000L, YEAR = 446_400_000L;
    static int year(long now) { return (int)Math.max(1, 1 + Math.floorDiv(now - EPOCH, YEAR)); }
    record Forecast(String first, String second, String triple) {}
    static Forecast predict(int year) {
        if (year < 1) throw new IllegalArgumentException("SkyBlock years start at 1");
        int seed = year - 1;
        var pool = new ArrayList<String>(DYES.size()/2);
        for (int i = seed % 2; i < DYES.size(); i += 2) pool.add(DYES.get(i));
        Collections.shuffle(pool, new Random(seed));
        return new Forecast(pool.get(0), pool.get(2), pool.get(1));
    }
}
