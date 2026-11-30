package kca.sven;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

final class Settings {
    private enum Color {
        MINT(0xff55ffba), AMBER(0xffffc94f), PINK(0xffff76ba);
        final GizmoStyle stroke, fill, solid;
        Color(int rgb) {
            stroke = GizmoStyle.stroke(rgb, 3);
            fill = GizmoStyle.strokeAndFill(rgb, 2, (rgb & 0xffffff) | 0x34000000);
            solid = GizmoStyle.strokeAndFill(rgb, 2, (rgb & 0xffffff) | 0xb8000000);
        }
    }
    enum Shape { Box, Filled, Solid, Footprint }
    Shape shape = Shape.Box;
    boolean directions = true;
    int hudScale = 100;
    private Color color = Color.MINT;
    boolean enabled = true;
    private final Path path = FabricLoader.getInstance().getConfigDir().resolve("svensolver.properties");

    GizmoStyle style() {
        return switch (shape) {
            case Box -> color.stroke;
            case Solid -> color.solid;
            case Filled, Footprint -> color.fill;
        };
    }

    void load() {
        Path source = Files.exists(path) ? path : path.resolveSibling("svenmerge.properties");
        if (!Files.isRegularFile(source)) return;
        Properties p = new Properties();
        try (var r = Files.newBufferedReader(source)) {
            p.load(r);
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
            directions = Boolean.parseBoolean(p.getProperty("directions", "true"));
            shape = Shape.valueOf(p.getProperty("shape", "Box"));
            color = Color.valueOf(p.getProperty("color", "MINT"));
            hudScale = Math.clamp(Integer.parseInt(p.getProperty("hudScale","100")),75,200);
            if (!source.equals(path)) save();
        } catch (IOException | IllegalArgumentException ex) {
            LoggerFactory.getLogger("Airk's Sven Solver").warn("Could not read settings", ex);
        }
    }

    private boolean save() {
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("directions", Boolean.toString(directions));
        p.setProperty("hudScale",Integer.toString(hudScale));
        p.setProperty("shape", shape.name());
        p.setProperty("color", color.name());
        Path tmp = path.resolveSibling("svensolver.properties.tmp");
        try {
            try (var w = Files.newBufferedWriter(tmp)) { p.store(w, "Airk's Sven Solver"); }
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException ex) {
            LoggerFactory.getLogger("Airk's Sven Solver").warn("Could not save settings", ex);
            return false;
        }
    }

    static final class Menu extends Screen {
        private final Settings settings;
        private boolean saved = true;
        Menu(Settings settings) { super(Component.literal("Airk's Sven Solver")); this.settings = settings; }

        @Override protected void init() {
            int x = width / 2 - 89, y = height / 2 - 51;
            addRenderableWidget(Button.builder(toggleText(), b -> {
                settings.enabled = !settings.enabled;
                b.setMessage(toggleText());
                saved = settings.save();
            }).bounds(x, y, 178, 20).build());
            addRenderableWidget(Button.builder(colorText(), b -> {
                var colors = Color.values();
                settings.color = colors[(settings.color.ordinal() + 1) % colors.length];
                b.setMessage(colorText());
                saved = settings.save();
            }).bounds(x, y + 24, 178, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Style   " + settings.shape), b -> {
                var shapes = Shape.values();
                settings.shape = shapes[(settings.shape.ordinal()+1) % shapes.length];
                b.setMessage(Component.literal("Style   " + settings.shape));
                saved = settings.save();
            }).bounds(x,y+48,178,20).build());
            addRenderableWidget(Button.builder(directionText(), b -> {
                settings.directions = !settings.directions;
                b.setMessage(directionText());
                saved = settings.save();
            }).bounds(x,y+72,87,20).build());
            addRenderableWidget(Button.builder(scaleText(), b -> {
                settings.hudScale = settings.hudScale >= 200 ? 75 : Math.min(200,settings.hudScale+25);
                b.setMessage(scaleText());
                saved = settings.save();
            }).bounds(x+91,y+72,87,20).build());
            addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x, y + 98, 178, 20).build());
        }
        private Component scaleText() { return Component.literal("Size " + settings.hudScale + "%"); }
        private Component directionText() { return Component.literal("Turn cue   " + (settings.directions ? "On" : "Off")); }
        private Component toggleText() {
            return Component.literal("Highlight   " + (settings.enabled ? "On" : "Off"));
        }
        private Component colorText() {
            String s = settings.color.name().toLowerCase(java.util.Locale.ROOT);
            return Component.literal("Color   " + Character.toUpperCase(s.charAt(0)) + s.substring(1));
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int x = width / 2, y = height / 2;
            g.fill(x-100, y-79, x+100, y+76, 0xff303237);
            g.fill(x-99, y-78, x+99, y+75, 0xff191a1d);
            g.text(font, title, x-89, y-69, 0xfff3f3f3);
            super.extractRenderState(g, mx, my, delta);
            if (!saved) g.centeredText(font, "Settings could not be saved", x, y+80, 0xffffb658);
        }
        @Override public boolean isPauseScreen() { return false; }
    }
}
