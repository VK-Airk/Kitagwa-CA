package com.nucleus.client;

import com.google.gson.Gson;
import com.nucleus.LobbyRecords;
import com.nucleus.NucleusMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Snapshot on departure, before the old level's clock or map gets reset. */
public final class NucleusLobbyWatcher {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("nucleus/waypoints.json");
    private static final Gson JSON = new Gson();
    private static final Map<String,Visit> saved = new LinkedHashMap<>();
    private static ClientLevel lastLevel;
    private static String active;
    private static boolean loaded;

    private record Point(String label,int x,int y,int z,int index) {
        Point(NucleusWaypoints.Waypoint w) {
            this(w.label(),w.pos().getX(),w.pos().getY(),w.pos().getZ(),w.index());
        }
        NucleusWaypoints.Waypoint waypoint() {
            return new NucleusWaypoints.Waypoint(label,new BlockPos(x,y,z),index);
        }
    }
    private record Box(double x,double y,double z,double x2,double y2,double z2) {
        Box(AABB b) { this(b.minX,b.minY,b.minZ,b.maxX,b.maxY,b.maxZ); }
    }
    private record Visit(String id,long ticks,long time,List<Point> points,List<HollowsMap.Pin> pins,
                         Set<HollowsMap.Place> manual,Map<String,Box> markers) {}

    private static void load() {
        loaded = true;
        if (!Files.isRegularFile(PATH)) return;
        try (var reader = Files.newBufferedReader(PATH)) {
            for (Visit v : JSON.fromJson(reader,Visit[].class)) {
                if (v != null && v.id != null && v.points != null && v.pins != null && v.manual != null && v.markers != null)
                    saved.put(v.id,v);
            }
        } catch (Exception e) {
            NucleusMod.LOGGER.warn("Cannot read saved Hollows coordinates",e);
        }
    }

    static void identify(String id,long ticks,long now) {
        if (ticks < 0 || id.equals(active)) return;
        if (active != null) {
            NucleusWaypoints.clear();
            MobMarkers.clear();
            HollowsMap.reset();
        }
        if (!loaded) load();
        active = id;
        Visit v = saved.get(id);
        if (v == null || !LobbyRecords.matches(v.ticks,v.time,ticks,now)) return;
        NucleusWaypoints.restore(v.points.stream().map(Point::waypoint).toList());
        HollowsMap.restore(v.pins,v.manual);
        v.markers.forEach((key,b) -> MobMarkers.all().putIfAbsent(key,new AABB(b.x,b.y,b.z,b.x2,b.y2,b.z2)));
    }

    private static void save(long ticks,long now) {
        if (active == null || ticks < 0) return;
        var points = NucleusWaypoints.renderSnapshot().all().stream().map(Point::new).toList();
        var pins = HollowsMap.savedPins();
        var markers = new HashMap<String,Box>();
        MobMarkers.all().forEach((id,b) -> markers.put(id,new Box(b)));
        Visit old = saved.remove(active);
        if (!points.isEmpty() || !pins.isEmpty() || !markers.isEmpty())
            saved.put(active,new Visit(active,ticks,now,points,pins,HollowsMap.overrides(),markers));
        else if (old == null) return;
        saved.values().removeIf(v -> now-v.time > 86400000L);
        while (saved.size() > 32) saved.remove(saved.keySet().iterator().next());
        try {
            Files.createDirectories(PATH.getParent());
            Path tmp = PATH.resolveSibling("waypoints.json.tmp");
            Files.writeString(tmp,JSON.toJson(saved.values()));
            Files.move(tmp,PATH,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException e) {
            NucleusMod.LOGGER.warn("Cannot save Hollows coordinates",e);
        }
    }

    static void exitHollows() {
        save(LobbyDay.worldTicks(),System.currentTimeMillis());
        active = null;
        NucleusWaypoints.clear();
        MobMarkers.clear();
        HollowsMap.reset();
        HollowsNotices.reset();
        BadLobbyAlert.worldChanged();
    }

    public static void onCapture() { lastLevel = Minecraft.getInstance().level; }

    public static void onLeave() {
        exitHollows();
        lastLevel = null;
    }

    public static void tick(Minecraft client) {
        if (client.level != lastLevel) {
            if (lastLevel != null) {
                exitHollows();
                HollowsDetector.reset();
            }
            lastLevel = client.level;
        }
    }
}