package kca.sven;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AirksSvenSolver implements ClientModInitializer {
    private static final EntityTypeTest<Entity, Entity> ALL = EntityTypeTest.forClass(Entity.class);
    private static final Predicate<Entity> RELEVANT = e -> e instanceof Wolf || e instanceof ArmorStand
        || e instanceof Display || e instanceof ItemEntity;
    private final Cues cues = new Cues();
    private final Predicate<Entity> soulLabel = e -> RELEVANT.test(e) && cues.label(e) == Cues.Kind.SOUL;
    private final List<Entity> nearby = new ArrayList<>(128);
    private final Settings settings = new Settings();
    private ClientLevel world;
    private final Possession<Entity> fight = new Possession<>();
    private final SoulSearch search = new SoulSearch();
    private double markerStartX, markerStartZ;
    private int predictionTick;
    private Wolf lastBody;
    private Entity lastBodyCue;
    private int lastBodyTick;
    private int bodySearchTick;

    private static final EntityTypeTest<Entity,Wolf> WOLF = EntityTypeTest.forClass(Wolf.class);
    private final List<Wolf> bodies = new ArrayList<>(2);
    private final List<Entity> nearbyChiefs = new ArrayList<>(4);
    private int rosterTick;
    private AABB rosterArea;
    private final Predicate<Entity> chiefLabel = e -> RELEVANT.test(e) && cues.label(e)==Cues.Kind.CHIEF;
    private Entity soul;
    private int tick, lastSoulTick, lastMarkerTick;
    private double anchorX, anchorY, anchorZ;
    // A tick can consult the same sight line during acquisition, prediction, HUD and drawing.
    // Overflow simply uses an uncached raycast. Nothing survives into the next update.
    private final Entity[] sightTargets = new Entity[12];
    private final boolean[] sightResults = new boolean[sightTargets.length];
    private int sightCount;

    @Override public void onInitializeClient() {
        settings.load();
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
            net.minecraft.resources.Identifier.fromNamespaceAndPath("svensolver","turn"), (g, delta) -> {
                String text = fight.turn.visible(tick);
                if (text == null || !settings.enabled || !settings.directions) return;
                var mc = Minecraft.getInstance();
                if (mc.player == null || world != mc.level) return;
                var pose = g.pose();
                pose.pushMatrix();
                pose.translate(g.guiWidth()/2f,g.guiHeight()/2f-32);
                pose.scale(settings.hudScale/100f);
                g.centeredText(mc.font,text,0,0,fight.turn.estimate ? 0xffffcd67 : 0xffffffff);
                pose.popMatrix();
            });
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (settings.enabled && soul == null && !overlay) search.announced(tick,message.getString());
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::update);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommands.literal("svensolver").executes(ctx -> {
                Minecraft mc = Minecraft.getInstance();
                mc.schedule(() -> mc.gui.setScreen(new Settings.Menu(settings)));
                return 1;
            })));
    }

    private void reset() {
        soul = fight.marker = null;
        lastBody = null;
        lastBodyCue = null;
        fight.reset();
        search.reset();
        rosterArea = null;
        nearbyChiefs.clear();
        bodies.clear();
        cues.clear();
        nearby.clear();
    }

    private void update(Minecraft mc) {
        if (sightCount > 0) {
            java.util.Arrays.fill(sightTargets, 0, sightCount, null);
            sightCount = 0;
        }
        if (world != mc.level) { reset(); world = mc.level; }
        if (!settings.enabled || world == null || mc.player == null) {
            if (soul != null) reset();
            return;
        }
        tick++;
        if (soul == null) {
            if (!search.due(tick)) return;
            nearby.clear();
            world.getEntities(ALL, mc.player.getBoundingBox().inflate(26), soulLabel, nearby, 2);
            if (nearby.size() != 1 || mc.player.distanceToSqr(nearby.getFirst()) > 36*36
                    || !seen(mc,nearby.getFirst())) return;
            remember(nearby.getFirst());
        } else if (tick - lastSoulTick > 300 || mc.player.distanceToSqr(anchorX,anchorY,anchorZ) > 36*36) {
            reset();
            return;
        } else if (!soul.isRemoved() && cues.label(soul) == Cues.Kind.SOUL) {
            remember(soul);
        } else if (tick-lastSoulTick <= 6 || tick % 4 == 0) {
            nearby.clear();
            AABB area = new AABB(anchorX-16,anchorY-10,anchorZ-16,anchorX+16,anchorY+10,anchorZ+16);
            world.getEntities(ALL, area, soulLabel, nearby, 2);
            if (nearby.size() > 1) { reset(); return; }
            if (!nearby.isEmpty()) remember(nearby.getFirst());
        }
        if (fight.phase == 3) {
            fight.marker = null;
            drawSoul(mc);
            return;
        }
        if (!MergeWindow.draw(fight.phase, true, tick-lastSoulTick)) { fight.marker = null; drawSoul(mc); return; }

        if (fight.marker == null || fight.marker.isRemoved() || !cues.redstone(fight.marker)) {
            Entity previous = fight.marker;
            fight.marker = null;
            if (tick == lastSoulTick && seen(mc,soul)) {
                AABB area = new AABB(anchorX-1.25,anchorY-1.5,anchorZ-1.25,anchorX+1.25,anchorY+4,anchorZ+1.25);
                nearby.clear();
                world.getEntities(ALL,area,e -> cues.redstone(e) && seen(mc,e),nearby,2);
                fight.marker = MergeWindow.unique(nearby);
            }
            if (fight.marker == null && previous != null && previous.isRemoved() && tick - lastMarkerTick <= 4 && !(previous instanceof ItemEntity)) {
                nearby.clear();
                world.getEntities(ALL,previous.getBoundingBox().inflate(16),
                    e -> e.getType()==previous.getType() && e.tickCount<=4 && cues.redstone(e) && clearSight(mc,e),nearby,2);
                fight.marker = MergeWindow.unique(nearby);
                if (fight.marker == null) fight.marker = previous;
            }
        }
        if (fight.marker != null && !fight.marker.isRemoved()) lastMarkerTick = tick;
        if (fight.phase == 1) {
            updateFirstPhase(mc);
            return;
        }
        if (!haveMarker()) { drawSoul(mc); return; }
        double x = fight.marker.getX(), z = fight.marker.getZ(), y = visualY(fight.marker);
        var camera = mc.gameRenderer.mainCamera();
        boolean onScreen = camera.getCullFrustum()!=null && camera.getCullFrustum().pointInFrustum(x,y,z);
        boolean waiting = settings.directions && fight.turn.waiting();
        if ((!onScreen && !waiting) || !clearSight(mc,fight.marker)) return;
        if (waiting) {
            if (!fight.haveStart) { markerStartX = x; markerStartZ = z; fight.haveStart = true; }
            double travelX = x-markerStartX, travelZ = z-markerStartZ;
            double offsetX = x-anchorX, offsetZ = z-anchorZ;
            if (travelX*travelX + travelZ*travelZ >= 1.44 || offsetX*offsetX + offsetZ*offsetZ >= 1.44)
                fight.turn.show(tick,x,z,mc.player.getX(),mc.player.getZ(),camera.yRot(),false);
        }
        if (onScreen) drawBody(mc,fight.marker,y-2.1);
    }

    private boolean haveMarker() {
        return fight.marker != null && !fight.marker.isRemoved() && fight.marker.distanceToSqr(anchorX,anchorY,anchorZ)<=24*24;
    }

    private boolean drawSoul(Minecraft mc) {
        if (tick == lastSoulTick && !(soul instanceof Wolf wolf && (!wolf.isAlive() || wolf.isInvisibleTo(mc.player)))
                && seen(mc,soul)) {
            drawBody(mc,soul,anchorY-1.1);
        } else if (lastBodyCue == soul && lastBody != null && tick-lastBodyTick <= 6 && lastBody.isAlive()
                && !lastBody.isInvisibleTo(mc.player) && seen(mc,lastBody)) {
            drawBox(lastBody.getBoundingBox().inflate(.08));
        } else {
            lastBody = null;
            return false;
        }
        return true;
    }


    private void updateFirstPhase(Minecraft mc) {
        if (fight.lockedChief != null && ((!fight.confirmed && tick-predictionTick > 20) || fight.lockedChief.isRemoved() || cues.label(fight.lockedChief) != Cues.Kind.CHIEF
                || fight.lockedChief instanceof Wolf wolf && wolf.isInvisibleTo(mc.player)))
            fight.lockedChief = null;
        if (fight.lockedChief != null && fight.confirmed && fight.landingCue != null && !fight.landingCue.isRemoved()
                && (fight.landingCue == soul || fight.landingCue == fight.marker) && seen(mc,fight.landingCue)) {
            double dx = fight.landingCue.getX()-fight.lockedChief.getX(), dz = fight.landingCue.getZ()-fight.lockedChief.getZ();
            if (dx*dx + dz*dz > 4) fight.lockedChief = null;
        }
        Entity fromSoul = readFlight(mc, soul, fight.soulFlight);
        Entity fromMarker = soul != fight.marker && haveMarker() ? readFlight(mc, fight.marker, fight.markerFlight) : null;
        boolean soulLanded = fromSoul != null && fight.soulFlight.atEndpoint();
        boolean markerLanded = fromMarker != null && fight.markerFlight.atEndpoint();
        Entity candidate = markerLanded ? fromMarker : fromSoul != null ? fromSoul : fromMarker;
        boolean landed = soulLanded || markerLanded;
        if ((!landed && (fight.soulFlight.ambiguousArrival(tick) || fight.markerFlight.ambiguousArrival(tick)))
                || (fromSoul != null && fromMarker != null && fromSoul != fromMarker && soulLanded == markerLanded)) {
            candidate = null;
            fight.lockedChief = null;
        }
        if (candidate != null) {
            if (candidate != fight.lockedChief) predictionTick = tick;
            fight.lockedChief = candidate;
            fight.confirmed = landed;
            if (landed) fight.landingCue = markerLanded ? fight.marker : soul;
        }
        if (fight.lockedChief != null) {
            if (settings.directions && fight.turn.waiting() && clearSight(mc,fight.lockedChief))
                fight.turn.show(tick,fight.lockedChief.getX(),fight.lockedChief.getZ(),mc.player.getX(),mc.player.getZ(),
                    mc.gameRenderer.mainCamera().yRot(),true);
            if (candidate != null && landed)
                fight.turn.landed(tick,candidate.getX(),candidate.getZ());
            if (seen(mc,fight.lockedChief)) {
                drawBody(mc,fight.lockedChief,fight.lockedChief.getY()-1.1);
            }
            return;
        }
        if (!drawSoul(mc) && haveMarker() && seen(mc,fight.marker)) drawBody(mc,fight.marker,visualY(fight.marker)-2.1);
    }

    private Entity readFlight(Minecraft mc, Entity cue, FlightSample sample) {
        if (cue == null || cue.isRemoved() || cue instanceof Wolf wolf && wolf.isInvisibleTo(mc.player)) return null;
        double x = cue.getX(), z = cue.getZ();
        if (!seen(mc,cue)) return null;
        double cueY = visualY(cue);
        if (!sample.observe(cue,tick,x,cueY,z)) return null;
        if (fight.lockedChief != null && !sample.checkingArrival()) return null;
        // A complete pack can be reused briefly. Incomplete packs refresh on the next tick.
        AABB area = cue.getBoundingBox().inflate(18);
        if (rosterArea == null || tick-rosterTick >= (nearbyChiefs.size()==4 ? 4 : 1)
                || !rosterArea.contains(area.minX,area.minY,area.minZ)
                || !rosterArea.contains(area.maxX,area.maxY,area.maxZ)) {
            rosterArea = area.inflate(2);
            nearbyChiefs.clear();
            world.getEntities(ALL,rosterArea,chiefLabel,nearbyChiefs,5);
            rosterTick = tick;
        }
        if (nearbyChiefs.size() > 4) return null;
        for (int i = 0; i < nearbyChiefs.size(); i++) {
            Entity chief = nearbyChiefs.get(i);
            if (chief.isRemoved() || !area.intersects(chief.getBoundingBox()) || !chiefLabel.test(chief)) {
                rosterArea = null;
                continue;
            }
            if (chief instanceof Wolf wolf && (!wolf.isAlive() || wolf.isInvisibleTo(mc.player))) continue;
            double dx = chief.getX()-x, dz = chief.getZ()-z;
            if (fight.lockedChief != null && dx*dx+dz*dz > 1) continue;
            sample.consider(i, dx, dz, visualY(chief)-cueY);
        }
        int best = sample.destination();
        if (fight.lockedChief != null && !sample.atEndpoint()) return null;
        if (best < 0) return null;
        Entity winner = nearbyChiefs.get(best);
        return clearSight(mc,winner) ? winner : null;
    }
    private void drawBody(Minecraft mc, Entity cue, double feet) {
        double x = cue.getX(), z = cue.getZ();
        AABB box;
        if (cue instanceof Wolf wolf) {
            lastBody = wolf;
            box = wolf.getBoundingBox().inflate(.08);
        }
        else if (cue == lastBodyCue && lastBody != null && tick-bodySearchTick < 4
                && lastBody.isAlive() && !lastBody.isInvisibleTo(mc.player)
                && MergeWindow.aligned(lastBody.getX()-x,lastBody.getY()-feet,lastBody.getZ()-z)
                && seen(mc,lastBody)) {
            box = lastBody.getBoundingBox().inflate(.08);
        } else {
            bodySearchTick = tick;
            bodies.clear();
            world.getEntities(WOLF,new AABB(x-.65,feet-.9,z-.65,x+.65,feet+1.4,z+.65),
                wolf -> wolf.isAlive() && !wolf.isInvisibleTo(mc.player)
                    && MergeWindow.aligned(wolf.getX()-x,wolf.getY()-feet,wolf.getZ()-z) && seen(mc,wolf),bodies,2);
            lastBody = MergeWindow.body(bodies,lastBodyCue == cue ? lastBody : null);
            box = lastBody != null ? lastBody.getBoundingBox().inflate(.08)
                : new AABB(x-.55,feet,z-.55,x+.55,feet+1.05,z+.55);
        }
        lastBodyTick = tick;
        lastBodyCue = cue;
        drawBox(box);
    }

    private void drawBox(AABB box) {
        if (settings.shape == Settings.Shape.Footprint)
            box = new AABB(box.minX,box.minY,box.minZ,box.maxX,box.minY+.10,box.maxZ);
        Gizmos.cuboid(box,settings.style());
    }

    private boolean clearSight(Minecraft mc, Entity e) {
        if (e.isRemoved()) return false;
        return clearSight(mc, e, visualY(e));
    }

    private boolean clearSight(Minecraft mc, Entity e, double y) {
        for (int i=0; i<sightCount; i++) {
            if (sightTargets[i] == e) return sightResults[i];
        }
        Vec3 point = new Vec3(e.getX(),y,e.getZ());
        boolean clear = world.clip(new ClipContext(mc.gameRenderer.mainCamera().position(),point,ClipContext.Block.VISUAL,
            ClipContext.Fluid.NONE,mc.player)).getType()==HitResult.Type.MISS;
        if (sightCount < sightTargets.length) {
            sightTargets[sightCount] = e;
            sightResults[sightCount++] = clear;
        }
        return clear;
    }
    private void remember(Entity label) {
        soul = label;
        int next = cues.matchedPhase(label);
        if (fight.enter(next)) {
            lastBody = null;
            lastBodyCue = null;
            rosterArea = null;
            nearbyChiefs.clear();
        }
        lastSoulTick = tick;
        anchorX = label.getX(); anchorY = label.getY(); anchorZ = label.getZ();
    }
    private double visualY(Entity e) {
        return e.getY() + (e instanceof ArmorStand stand
            && !stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? stand.getBbHeight() * 0.85
            : e.getBbHeight() * 0.55);
    }

    private boolean seen(Minecraft mc, Entity e) {
        if (e.isRemoved()) return false;
        var camera = mc.gameRenderer.mainCamera();
        var frustum = camera.getCullFrustum();
        double y = visualY(e);
        return frustum != null && frustum.pointInFrustum(e.getX(), y, e.getZ()) && clearSight(mc,e,y);
    }
}
