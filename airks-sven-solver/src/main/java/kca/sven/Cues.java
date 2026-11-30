package kca.sven;

import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.ObjectContents;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;

final class Cues {
    enum Kind { OTHER, SOUL, REDSTONE, CHIEF }
    private record Entry(Component text, Kind kind, int phase) {}
    private final WeakHashMap<Entity, Entry> labels = new WeakHashMap<>();

    void clear() { labels.clear(); }

    Kind label(Entity e) {
        Component text;
        if (e instanceof Display.TextDisplay display) {
            var state = display.textRenderState();
            if (display.isInvisible() || state == null || (state.textOpacity().get(1) & 255) < 5)
                return Kind.OTHER;
            text = state.text();
        } else {
            if (!e.isCustomNameVisible()) return Kind.OTHER;
            text = e.getCustomName();
        }
        if (text == null) return Kind.OTHER;
        Entry old = labels.get(e);
        if (old != null && old.text == text) return old.kind;
        String s = ChatFormatting.stripFormatting(text.getString());
        Kind kind = Kind.OTHER;
        if (s != null && s.contains("Packmaster Soul") && !s.contains("spawned")) kind = Kind.SOUL;
        else if (s != null && (s.contains("Ranger Wolf") || s.contains("Warrior Wolf") || s.contains("Howling Wolf") || s.contains("Explosive Wolf"))) kind = Kind.CHIEF;
        else if (hasRedstoneSprite(text)) kind = Kind.REDSTONE;
        labels.put(e, new Entry(text, kind, kind == Kind.SOUL ? MergeWindow.phase(s) : 0));
        return kind;
    }

    // The caller just matched this entity against Kind.SOUL.
    int matchedPhase(Entity e) { return labels.get(e).phase; }

    private static boolean hasRedstoneSprite(Component text) {
        if (text.getContents() instanceof ObjectContents obj && obj.contents() instanceof AtlasSprite sprite) {
            String path = sprite.sprite().getPath();
            if (path.equals("item/redstone") || path.equals("redstone")) return true;
        }
        for (Component child : text.getSiblings()) if (hasRedstoneSprite(child)) return true;
        return false;
    }

    boolean redstone(Entity e) {
        if (e instanceof ArmorStand stand)
            return stand.getItemBySlot(EquipmentSlot.HEAD).getItem() == Items.REDSTONE
                || stand.getMainHandItem().getItem() == Items.REDSTONE
                || stand.getOffhandItem().getItem() == Items.REDSTONE || label(e) == Kind.REDSTONE;
        if (e.isInvisible()) return false;
        if (e instanceof ItemEntity item) return item.getItem().getItem() == Items.REDSTONE;
        if (e instanceof Display.ItemDisplay d)
            return d.itemRenderState() != null && d.itemRenderState().itemStack().getItem() == Items.REDSTONE;
        return label(e) == Kind.REDSTONE;
    }
}
