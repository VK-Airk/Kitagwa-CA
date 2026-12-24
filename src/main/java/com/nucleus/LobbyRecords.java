package com.nucleus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A server name can be recycled. Only restore a PB if the world's clock continued. */
public final class LobbyRecords {
    private static final long RETENTION_MS = 30L * 24 * 60 * 60 * 1000;
    public record Best(long totalMs, Map<String, Long> splits, long worldTicks, long seenAt) {}
    private record Route(List<String> order, long worldTicks, long seenAt) {}
    private final Map<String, Route> routes = new HashMap<>();
    private transient List<String> activeRoute;

    public List<String> route() { return activeRoute; }
    public void route(List<String> order, long ticks, long now) {
        activeRoute = order == null ? null : List.copyOf(order);
        if (server == null) return;
        if (order == null) routes.remove(server);
        else if (ticks >= 0) routes.put(server, new Route(activeRoute, ticks, now));
    }
    private static boolean matches(long worldTicks, long seenAt, long ticks, long now) {
            long elapsed = now - seenAt;
            if (elapsed < 0 || elapsed > RETENTION_MS || ticks < worldTicks - 100) return false;
            long expected = elapsed / 50;
            // Allow a little clock skew and slow server ticks, but reject a restarted world.
            return Math.abs((ticks - worldTicks) - expected) <= 400 + expected / 10;
    }

    private final Map<String, Best> saved = new HashMap<>();
    private transient String server;
    private transient Best current;

    public void leave() {
        server = null;
        activeRoute = null;
        current = null;
    }

    public Best current() { return current; }
    public long time() { return current == null ? -1 : current.totalMs; }

    /** A run can finish before the sidebar or warp message identifies this visit. */
    public void identify(String id, long ticks, long now) {
        if (id == null || id.isBlank() || ticks < 0) return;
        if (server != null && !server.equals(id)) leave();
        server = id;
        routes.values().removeIf(r -> r == null || now - r.seenAt > RETENTION_MS);
        Route prior = routes.remove(id);
        if (activeRoute == null && prior != null && matches(prior.worldTicks, prior.seenAt, ticks, now)
                && prior.order != null && prior.order.size() == com.nucleus.client.RouteLearner.DEFAULT_ORDER.size()
                && prior.order.containsAll(com.nucleus.client.RouteLearner.DEFAULT_ORDER)) activeRoute = prior.order;
        if (activeRoute != null) route(activeRoute, ticks, now);
        saved.values().removeIf(b -> b == null || b.totalMs < 0 || b.splits == null || now - b.seenAt > RETENTION_MS);
        Best previous = saved.remove(id);
        if (previous != null && matches(previous.worldTicks, previous.seenAt, ticks, now) && (current == null || previous.totalMs < current.totalMs))
            current = previous;
        if (current != null) {
            current = new Best(current.totalMs, current.splits, ticks, now);
            saved.put(server, current);
        }
    }

    public boolean finish(long total, List<String> ids, List<Long> times, long ticks, long now) {
        if (total < 0 || current != null && total >= current.totalMs) return false;
        Map<String, Long> splits = new HashMap<>();
        for (int i = 0; i < Math.min(ids.size(), times.size()); i++) splits.put(ids.get(i), times.get(i));
        current = new Best(total, splits, ticks, now);
        if (server != null && ticks >= 0) saved.put(server, current);
        return true;
    }
}
