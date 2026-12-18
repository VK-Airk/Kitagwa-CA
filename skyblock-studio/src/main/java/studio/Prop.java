package studio;

import com.google.gson.*;
import com.mojang.brigadier.StringReader;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.*;

final class Prop {
    final String material;
    final JsonObject components;
    final float scale, yaw;
    Prop(Looks.Look look, String base, String model, String name, String dye, int glint, String size, String angle) {
        material = resource(base, look.material());
        components = look.components().deepCopy();
        if (!base.isBlank() && !material.equals(look.material()) && !components.has("minecraft:item_model"))
            components.addProperty("minecraft:item_model", look.material());
        if (!model.isBlank()) components.addProperty("minecraft:item_model",resource(model, ""));
        if (!name.isBlank()) {
            JsonObject title = new JsonObject();
            title.addProperty("text",name);
            title.addProperty("italic",false);
            components.add("minecraft:custom_name",title);
        }
        if (!dye.isBlank()) {
            String hex = dye.strip().replaceFirst("^#", "");
            if (!hex.matches("[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Color needs six hex digits.");
            components.addProperty("minecraft:dyed_color",Integer.parseInt(hex,16));
        }
        if (glint != 0) components.addProperty("minecraft:enchantment_glint_override",glint == 1);
        scale = number(size,0.1f,8,"Scale");
        yaw = number(angle,-360,360,"Yaw");
    }
    private static String resource(String input, String fallback) {
        String value = input.isBlank() ? fallback : input.strip();
        Identifier id = Identifier.tryParse(value);
        if (id == null || id.getPath().isEmpty()) throw new IllegalArgumentException("Invalid item or model ID.");
        return id.toString();
    }
    static float number(String raw, float min, float max, String label) {
        try {
            float v = Float.parseFloat(raw);
            if (Float.isFinite(v) && v >= min && v <= max) return v;
        } catch (NumberFormatException ignored) {}
        throw new IllegalArgumentException(label + " must be " + min + " to " + max + ".");
    }
    String argument() {
        var pairs = new StringJoiner(",", material + "[","]");
        components.entrySet().forEach(e -> pairs.add(e.getKey() + "=" + e.getValue()));
        return pairs.toString();
    }
    ItemStack stack(HolderLookup.Provider registries) throws Exception {
        return new ItemParser(registries).parse(new StringReader(argument())).createItemStack(1);
    }
    String give() { return "give @s " + argument() + " 1"; }
    String displayData() {
        var item = new JsonObject();
        item.addProperty("id",material); item.addProperty("count",1); item.add("components",components);
        return "{Tags:[\"sbs.prop\"],item_display:\"fixed\",item:" + item
            + ",Rotation:[" + yaw + "f,0f],transformation:{translation:[0f,0f,0f],scale:[" + scale + "f," + scale + "f," + scale
            + "f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}";
    }
    String place(String pos) { return "summon minecraft:item_display " + pos + " " + displayData(); }
    static String position(String raw) {
        String[] parts = raw.strip().split("\\s+");
        if(parts.length != 3) throw new IllegalArgumentException("Use three coordinates, e.g. ~ ~1 ~.");
        for(String p:parts) if(!p.matches("~|~?-?(?:\\d{1,8}(?:\\.\\d{1,6})?|\\.\\d{1,6})")) throw new IllegalArgumentException("Use numbers or ~ coordinates.");
        return String.join(" ",parts);
    }
}
