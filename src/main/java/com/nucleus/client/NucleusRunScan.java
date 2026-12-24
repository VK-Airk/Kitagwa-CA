package com.nucleus.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.nucleus.NucleusMod;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;

final class NucleusRunScan {
    private static boolean pending;
    private static final List<String> CRYSTALS = List.of("amber", "amethyst", "jade", "sapphire", "topaz");
    record Result(String profile, long runs, boolean fromCrystals) {}

    record Profile(String name, JsonObject member) {}

    static int scan(FabricClientCommandSource source) {
        var store = NucleusMod.SPEEDRUN;
        long completed = store.completedRuns, manual = store.manualRunTotal;
        Function<Result,String> apply = result -> {
            if (store.completedRuns != completed || store.manualRunTotal != manual)
                return "Your run count changed during the scan. Scan again to apply the profile total.";
            if (result.runs() < completed)
                return "Cached total is below your saved count. " + Achievements.SYNC_RUNS_HINT;
            store.completedRuns = result.runs();
            store.manualRunTotal = -1;
            store.save();
            Achievements.recheck(false);
            return result.profile() + " (cached)" + " — " + SpeedrunManager.counter()
                + (result.fromCrystals() ? " (from crystal placements)" : "") + (manual >= 0 ? ". Manual total replaced." : ".");
        };
        if (Achievements.syncRunsFromOpenMenu()) return 1;
        return lookup(source::sendFeedback, NucleusRunScan::runTotal, apply, Achievements.SYNC_RUNS_HINT);
    }

    // Only inspect the current player's already-cached profile. Never call a provider's loader.
    static Profile cachedProfile(Minecraft client) {
        if (client.player == null || !FabricLoader.getInstance().isModLoaded("skyblocker")) return null;
        try {
            var field = Class.forName("de.hysky.skyblocker.utils.ProfileUtils")
                .getDeclaredField("UUID_TO_PROFILES_CACHE");
            if (!field.trySetAccessible() || !(field.get(null) instanceof com.google.common.cache.Cache<?,?> cache))
                return null;
            String uuid = client.player.getUUID().toString();
            return fromCache(cache, uuid);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            return null;
        }
    }

    static Profile fromCache(com.google.common.cache.Cache<?,?> cache, String uuid) {
        String compact = uuid.replace("-", "");
        Object value = cache.getIfPresent(compact);
        if (value == null && !uuid.equals(compact)) value = cache.getIfPresent(uuid);
        return value instanceof JsonObject json ? selectedProfile(json, compact) : null;
    }

    static <T> int lookup(Consumer<Component> output, Function<Profile,T> read, Function<T,String> apply, String hint) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player == null) return feedback(output,"Join a world before scanning your SkyBlock profile.");
        if (pending) return feedback(output, "A profile scan is already in progress.");
        var profile = cachedProfile(client);
        if (profile == null) return feedback(output,"No cached profile. " + hint);
        var level = client.level;
        pending = true;
        CompletableFuture.supplyAsync(() -> read.apply(profile))
            .orTimeout(10, TimeUnit.SECONDS).whenCompleteAsync((result,error) -> {
                pending = false;
                if (client.level != level || client.player != player) return;
                if (error == null) feedback(output,apply.apply(result));
                else feedback(output,detail(error) + " Your saved count was kept.");
            },client);
        return 1;
    }

    private static String detail(Throwable error) {
        while (error.getCause()!=null) error=error.getCause();
        return error instanceof ScanError ? error.getMessage() : "Profile lookup failed or timed out. Try again later.";
    }

    private static int feedback(java.util.function.Consumer<Component> output, String text) {
        output.accept(Component.literal(text));
        return 1;
    }

    static Profile selectedProfile(JsonObject response, String uuid) {
        if (response == null || !response.has("profiles") || !response.get("profiles").isJsonArray())
            throw new ScanError("The cached profile returned no SkyBlock profiles.");
        for (var entry : response.getAsJsonArray("profiles")) {
            var profile = entry.getAsJsonObject();
            if (!profile.has("selected") || !profile.get("selected").getAsBoolean()) continue;
            var member = object(object(profile, "members"), uuid);
            if (member == null) throw new ScanError("Your member data is unavailable.");
            return new Profile(profile.has("cute_name") ? profile.get("cute_name").getAsString() : "Active profile", member);
        }
        throw new ScanError("The cached data did not identify an active profile for you.");
    }

    private static Result runTotal(Profile profile) {
        String name = profile.name();
        var core = object(profile.member(), "mining_core");
        var nucleus = object(core, "crystal_nucleus");
        if (nucleus != null && nucleus.has("times_completed"))
            return new Result(name, count(nucleus.get("times_completed")), false);
        var crystals = object(core, "crystals");
        if (crystals == null) throw new ScanError("Your profile did not return Nucleus mining data.");
        long minimum = Long.MAX_VALUE;
        for (var crystal : CRYSTALS) {
            var stats = object(crystals, crystal + "_crystal");
            if (stats == null || !stats.has("total_placed"))
                throw new ScanError("Your profile did not return all five crystal placement counts.");
            minimum = Math.min(minimum, count(stats.get("total_placed")));
        }
        return new Result(name, minimum, true);
    }

    private static JsonObject object(JsonObject parent, String key) {
        return parent != null && parent.has(key) && parent.get(key).isJsonObject() ? parent.getAsJsonObject(key) : null;
    }

    private static long count(JsonElement value) {
        if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            long result = value.getAsBigDecimal().longValueExact();
            if (result >= 0 && result < Long.MAX_VALUE) return result;
        }
        throw new ScanError("The cached profile returned an invalid run count.");
    }

    static final class ScanError extends RuntimeException {
        ScanError(String message) { super(message); }
    }
}
