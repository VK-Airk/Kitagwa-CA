package dev.purplepad;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;

import com.nucleus.NucleusConfig.ChestStyle;
import com.nucleus.client.DropPrices;
import com.nucleus.NucleusMod;
import com.nucleus.client.SkyBlockDetector;
import dev.purplepad.mixin.ChestOverlay;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import java.lang.reflect.Method;
import java.util.*;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

import static dev.purplepad.ChestRules.*;

/** One snapshot per open container. No inventory scans or price lookups in the drawing loop. */
public final class ChestValue {
    private static final Pattern ESSENCE = Pattern.compile("(?i)(wither|undead|dragon|spider|ice|gold|diamond|crimson) essence x([0-9,]+)");
    private final ChestMenu menu;
    private final ChestPlacement panel = new ChestPlacement();

    public interface Host {
        void kca$attachChest(ChestValue view);
        ChestValue kca$chestView();
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, sw, sh) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)
                    || !(container.getMenu() instanceof ChestMenu menu)) return;
            var view = new ChestValue(screen.getTitle().getString(), menu);
            ((Host)screen).kca$attachChest(view.kind == Kind.OTHER ? null : view);
            if (view.kind == Kind.OTHER) return;
            var bounds = (ChestOverlay)container;
            var panel = view.panel;
            // Resolve the row before slots render, then draw the panel above the completed inventory.
            ScreenEvents.beforeExtract(screen).register((s,g,mx,my,dt) -> {
                panel.visible = false;
                view.hovered = null;
                if (!view.liveMatches.isEmpty()) view.liveMatches.clear();
                var cfg = NucleusMod.CONFIG;
                if (cfg.chestValue == ChestStyle.Off || !cfg.kcaEnabled || !cfg.showGameplayHud
                        || !SkyBlockDetector.isOnSkyBlock()) return;
                view.layout(cfg.chestValue,bounds.kca$left(),bounds.kca$top(),bounds.kca$width(),s.width,s.height,mx,my);
            });
            ScreenEvents.afterExtract(screen).register((s,g,mx,my,dt) -> {
                if (panel.visible) view.draw(g,mx,my);
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s,mx,my,dx,dy) -> {
                if (dy==0 || !panel.contains(mx,my) || !menu.getCarried().isEmpty() || view.rows.size()<=view.lastRows) return true;
                if (!panel.dragging) view.offset = Math.clamp(view.offset+(dy>0?-1:1),0,view.rows.size()-view.lastRows);
                return false;
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s,e) -> {
                if (e.button()!=MOUSE_BUTTON_LEFT || !menu.getCarried().isEmpty() || !panel.begin(e.x(),e.y())) return true;
                // Keep the fitted width when moving out of automatic docking.
                if (NucleusMod.CONFIG.chestPanelX < 0) NucleusMod.CONFIG.chestWidth = view.lastWidth;
                return false;
            });
            ScreenMouseEvents.allowMouseDrag(screen).register((s,e,dx,dy) -> {
                if (!panel.dragging || e.button()!=MOUSE_BUTTON_LEFT) return true;
                view.move(e.x(),e.y(),s.width,s.height);
                return false;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s,e) -> {
                if (!panel.dragging || e.button()!=MOUSE_BUTTON_LEFT) return true;
                view.move(e.x(),e.y(),s.width,s.height);
                panel.dragging = panel.resizing = false;
                var cfg = NucleusMod.CONFIG;
                cfg.chestPanelX = panel.savedX(s.width);
                cfg.chestPanelY = panel.savedY(s.height);
                cfg.save();
                return false;
            });
        });
    }
    private void move(double mx,double my,int sw,int sh) {
        if (!panel.resizing) { panel.move(mx,my,sw,sh); return; }
        var cfg = NucleusMod.CONFIG;
        cfg.chestWidth = panel.resizedWidth(mx,sw,scale);
        if (panel.heightChanged(my)) cfg.chestRows = panel.resizedRows(my,sh,base,stride,scale);
    }

    public void highlight(GuiGraphicsExtractor g,net.minecraft.world.inventory.Slot slot) {
        if (matchesRow(slot)) RarityBackground.highlight(g,slot.x,slot.y);
    }

    boolean matchesRow(net.minecraft.world.inventory.Slot slot) {
        int i = slot.index;
        return hovered != null && i >= startSlot && i < snapshot.length && (hovered.slots & (1L << i)) != 0
            && menu.getSlot(i) == slot && ItemStack.matches(snapshot[i],slot.getItem());
    }

    // Storage grids draw ItemStacks directly. Use live references, so a copy on a
    // different page or in the player's inventory never lights up by accident.
    private final IdentityHashMap<ItemStack,Boolean> liveMatches = new IdentityHashMap<>(4);

    private void indexHoveredStacks() {
        for (long mask=hovered.slots; mask!=0; mask&=mask-1) {
            int i=Long.numberOfTrailingZeros(mask);
            ItemStack stack=menu.getSlot(i).getItem();
            if (ItemStack.matches(snapshot[i],stack)) liveMatches.put(stack,Boolean.TRUE);
        }
    }

    public boolean matchesStorage(ItemStack stack) {
        return hovered!=null && liveMatches.containsKey(stack);
    }

    private final Kind kind;
    private final ItemStack[] snapshot;
    private final int startSlot;
    private final List<Row> rows = new ArrayList<>();
    private long nextCheck, nextPrices, cost;
    private String totalText, costText, netText, note, footer;
    private int offset, lastOffset, stride, base, header;
    private Row hovered;
    private HudStyle backdrop;
    private int lastWidth, lastRows;
    private String lastFace;
    private boolean lastPlain;
    private int netColor;
    private float scale;
    private boolean showNet;

    private static final class Row {
        final ItemStack icon;
        final String key, name;
        int count;
        long slots;
        double value;
        String label, amount, visible;
        Row(ItemStack icon, String name, String key) { this.icon = icon; this.name = name; this.key = key; }
    }

    public ChestValue(String title, ChestMenu menu) {
        this.menu = menu;
        String name=plain(title);
        this.kind = kind(name);
        this.startSlot = startSlot(name);
        this.snapshot = new ItemStack[kind == Kind.OTHER ? 0 : menu.getRowCount()*9];
    }

    private static String plain(String s) { return ChatFormatting.stripFormatting(s).strip(); }

    private static String id(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return "";
        var tag = data.copyTag();
        if (!tag.contains("id")) tag = tag.getCompoundOrEmpty("ExtraAttributes");
        String id = tag.getStringOr("id", "");
        if ("ENCHANTED_BOOK".equals(id)) {
            var enchants = tag.getCompoundOrEmpty("enchantments");
            if (enchants.size() != 1) return "";
            String key = enchants.keySet().iterator().next();
            return "ENCHANTMENT_" + key.toUpperCase(Locale.ROOT) + "_" + enchants.getIntOr(key,0);
        }
        return id;
    }

    private static long unlockCost(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        if (lore == null) return -1;
        boolean afterCost = false;
        for (var part : lore.lines()) {
            String line = plain(part.getString());
            if (line.startsWith("Cost:")) {
                afterCost = true;
                line = line.substring(5).strip();
            }
            if (line.equalsIgnoreCase("Free")) return 0;
            if (afterCost && !line.isEmpty()) return cost(line);
        }
        return -1;
    }

    private boolean changed() {
        for (int i=startSlot; i<snapshot.length; i++)
            if (snapshot[i] == null || !ItemStack.matches(snapshot[i], menu.getSlot(i).getItem())) return true;
        return false;
    }

    private void scan() {
        rows.clear();
        lastWidth = 0;
        cost = -1;
        Map<String,Row> grouped = new LinkedHashMap<>();
        for (int i=startSlot; i<snapshot.length; i++) {
            ItemStack stack = snapshot[i] = menu.getSlot(i).getItem().copy();
            if (stack.isEmpty()) continue;
            String name = plain(stack.getHoverName().getString());
            if (name.isBlank()) continue;
            if (kind == Kind.REWARD) {
                if (name.equalsIgnoreCase("Open Reward Chest") || name.equalsIgnoreCase("Open Chest")) {
                    cost = unlockCost(stack);
                    continue;
                }
                // Buttons and rerolls occupy the bottom rows, never the loot grid.
                if (i < 9 || i >= 27 || i%9 == 0 || i%9 == 8) continue;
            }
            String key = id(stack);
            int count = stack.getCount();
            if (kind == Kind.REWARD) {
                var essence = ESSENCE.matcher(name);
                if (essence.matches()) {
                    key = "ESSENCE_" + essence.group(1).toUpperCase(Locale.ROOT);
                    try { count = Integer.parseInt(essence.group(2).replace(",", "")); }
                    catch (NumberFormatException ignored) { continue; }
                    name = essence.group(1) + " Essence";
                }
            }
            if (key.isEmpty()) key = "?" + name;
            Row row = grouped.get(key);
            if (row == null) grouped.put(key, row = new Row(stack, name, key));
            row.count += count;
            row.slots |= 1L << i;
        }
        for (Row row : grouped.values()) {
            row.label = (row.count > 1 ? row.count + "× " : "") + row.name;
            rows.add(row);
        }
        reprice();
    }

    private void reprice() {
        boolean dirty = lastWidth == 0;
        for (Row row : rows) {
            double value = row.key.startsWith("?") ? 0 : quote(row.key) * row.count;
            if (value != row.value) { dirty = true; row.value = value; }
        }
        if (!dirty) return;
        lastWidth = 0;
        var cfg = NucleusMod.CONFIG;
        rows.sort(switch (cfg.chestOrder) {
            case Name -> Comparator.comparing((Row r) -> r.name, String.CASE_INSENSITIVE_ORDER);
            case Quantity -> Comparator.comparingInt((Row r) -> r.count).reversed();
            case Value -> Comparator.comparingDouble((Row r) -> r.value).reversed();
        });
        int missing = 0;
        double total = 0;
        for (Row r : rows) {
            total += r.value;
            if (r.value == 0) missing++;
            r.amount = r.value > 0 ? coins(r.value) : "—";
        }
        totalText = total > 0 ? coins(total) : "—";
        note = missing == 0 ? "Estimated base prices" : missing + " unpriced · partial";
        showNet = kind == Kind.REWARD || cfg.chestStorageNet;
        costText = kind == Kind.STORAGE ? coins(cfg.chestExtraCost) :
            !cfg.chestDeductCost ? "Ignored" : cost < 0 ? "Unknown" : coins(cost);
        double profit = net(total,missing != 0,cost,kind == Kind.REWARD && cfg.chestDeductCost,cfg.chestFeePercent,cfg.chestExtraCost);
        netText = Double.isFinite(profit) ? coins(profit) : "—";
        netColor = !Double.isFinite(profit) ? KcaTheme.MUTED : profit >= 0 ? 0xff86e5bc : KcaTheme.ROSE;
    }

    private void layout(ChestStyle style, int left, int top, int width, int sw, int sh, int mx, int my) {
        long now = net.minecraft.util.Util.getMillis();
        if (totalText == null || now >= nextCheck) {
            nextCheck = now + 150;
            boolean pricesDue = totalText == null || now >= nextPrices;
            if (pricesDue) {
                DropPrices.refreshIfStale();
                nextPrices = now + 5000;
            }
            // State IDs also change for unrelated player inventory updates.
            if (totalText == null || changed()) scan();
            else if (pricesDue && !rows.isEmpty()) reprice();
        }
        if (rows.isEmpty() || sw < 100 || sh < 60) return;
        var cfg = NucleusMod.CONFIG;
        int summary = showNet ? 24 : 0;
        scale = Math.min(cfg.chestScale/100f,Math.min((sw-8)/134f,(sh-8)/(45f+summary)));
        int availableHeight = (int)((sh-8)/scale);
        int w = Math.min(cfg.chestWidth,(int)((sw-8)/scale));
        if (!panel.dragging && cfg.chestPanelX < 0 && cfg.chestWidth == 174) {
            int space = Math.max(left,sw-left-width)-12;
            w = Math.min(w,Math.max(134,(int)(space/scale)));
        }
        boolean plain = style == ChestStyle.Classic || availableHeight < 61 + summary;
        backdrop = plain ? HudStyle.SIMPLE : switch (style) {
            case KCA -> HudStyle.KCA;
            case Fancy -> HudStyle.FANCY;
            default -> HudStyle.DETAILED;
        };
        header = plain ? 15 : 25;
        stride = plain ? 12 : 19;
        base = header + summary + 17;
        int n = Math.min(Math.min(rows.size(),cfg.chestRows),(availableHeight-base)/stride);
        if (n < 1) return;
        offset = Math.clamp(offset,0,rows.size()-n);
        if (lastWidth != w || lastRows != n || lastOffset != offset || plain != lastPlain || !MenuType.face().equals(lastFace)) {
            lastFace=MenuType.face();
            lastPlain=plain;
            lastWidth = w;
            lastRows = n;
            lastOffset = offset;
            for (int i = offset; i < offset+n; i++) {
                Row row = rows.get(i);
                int room = w-(plain?21:39)-MenuType.inventoryWidth(row.amount);
                row.visible = MenuType.fit(row.label,room,10);
            }
            String more = n < rows.size() ? (offset+1)+"–"+(offset+n)+"/"+rows.size()+" · " : "";
            footer = MenuType.fit(more+note,w-22,10);
        }
        int pw = Math.round(w*scale), ph = Math.round((base+n*stride)*scale);
        int dock = left >= pw+12 ? left-pw-6 : sw-left-width >= pw+12 ? left+width+6 : 6;
        panel.place(sw,sh,pw,ph,dock,top,cfg.chestPanelX,cfg.chestPanelY);
        if (cfg.chestHighlight && !panel.dragging && menu.getCarried().isEmpty() && panel.contains(mx,my)) {
            int localY = (int)((my-panel.y)/scale)-header;
            if (localY>=0 && localY<n*stride) {
                hovered = rows.get(offset+localY/stride);
                if (kind==Kind.STORAGE) indexHoveredStacks();
            }
        }
    }

    private void draw(GuiGraphicsExtractor g, int mx, int my) {
        g.nextStratum();
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(panel.x,panel.y);
        pose.scale(scale,scale);
        int x=0, y=0, w=lastWidth, h=base+lastRows*stride;
        boolean plain = backdrop == HudStyle.SIMPLE;
        int accent = NucleusMod.CONFIG.navigationAccent;
        backdrop.backdrop(g,x,y,x+w,y+h,panel.dragging ? accent : KcaTheme.EDGE);
        if (!plain) {
            for(int dx=-4;dx<=4;dx+=4) g.fill(x+w/2+dx,y+3,x+w/2+dx+2,y+4,KcaTheme.MUTED);
            g.fill(x+7,y+21,x+w-7,y+22,0x885a4056);
        }
        int titleY=y+(plain?2:8);
        MenuType.inventory(g,MenuType.fit("Chest value",w-20-MenuType.inventoryWidth(totalText),10),x+7,titleY,KcaTheme.PETAL,plain);
        right(g,totalText,x+w-7,titleY,0xffffd78c,plain);
        int yy = y+header;
        for (int i=0; i<lastRows; i++, yy+=stride) {
            Row row = rows.get(lastOffset+i);
            boolean hot = row==hovered;
            if (hot) g.fill(x+3,yy-1,x+w-3,yy+stride-1,0x33000000|(accent&0xffffff));
            if (!plain) g.item(row.icon,x+6,yy);
            int textY=yy+(plain?1:4);
            MenuType.inventory(g,row.visible,x+(plain?7:26),textY,hot?accent:0xfff9edf3,plain);
            right(g,row.amount,x+w-7,textY,hot?accent:KcaTheme.PETAL,plain);
        }
        if (showNet) {
            MenuType.inventory(g,kind == Kind.REWARD ? "Open cost" : "Extra costs",x+7,yy,KcaTheme.MUTED,plain);
            right(g,costText,x+w-7,yy,KcaTheme.MUTED,plain);
            MenuType.inventory(g,"Est. net",x+7,yy+12,netColor,plain);
            right(g,netText,x+w-7,yy+12,netColor,plain);
            yy+=24;
        }
        MenuType.inventory(g,footer,x+7,yy+2,KcaTheme.MUTED,plain);
        int color = panel.grip(mx,my) || panel.resizing ? accent : KcaTheme.MUTED;
        for (int d=0;d<3;d++) g.fill(x+w-5-2*d,y+h-9+2*d,x+w-3-2*d,y+h-7+2*d,color);
        pose.popMatrix();
    }

    private static void right(GuiGraphicsExtractor g,String text,int x,int y,int color,boolean shadow) {
        MenuType.inventory(g,text,x-MenuType.inventoryWidth(text),y,color,shadow);
    }

    private static double quote(String id) {
        long local = DropPrices.known(id);
        if (local > 0) return local;
        double bin = SKY.get(id);
        return bin > 0 ? bin : FISH.get(id);
    }

    // Optional, read-only provider caches. Never initiate a request for a slot.
    private static final Provider SKY = new Provider("skysoft","com.skysoft.data.skyblock.price.SkyBlockPriceData","getLowestBin");
    private static final Provider FISH = new Provider("fishmod-dungeons","fishmod.features.dungeon.trackers.CroesusPrices","cachedPrice");
    private static final class Provider {
        private Object instance;
        private Method lookup;
        Provider(String mod, String type, String method) {
            if (!FabricLoader.getInstance().isModLoaded(mod)) return;
            try {
                Class<?> c = Class.forName(type);
                Method m = c.getMethod(method, String.class);
                if (!java.lang.reflect.Modifier.isStatic(m.getModifiers())) instance = c.getField("INSTANCE").get(null);
                lookup = m;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {}
        }
        double get(String id) {
            if (lookup == null) return 0;
            try {
                if (lookup.invoke(instance,id) instanceof Number n && n.doubleValue()>0 && Double.isFinite(n.doubleValue()))
                    return n.doubleValue();
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) { lookup = null; }
            return 0;
        }
    }
}
