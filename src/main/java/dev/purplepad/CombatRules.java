package dev.purplepad;

import java.util.regex.Pattern;

public final class CombatRules {
    static final int DURATION = 200;
    static int fillPixels(int remaining,int length) {
        return Math.ceilDiv(Math.clamp(remaining,0,DURATION)*length,DURATION);
    }
    private static final Pattern STRENGTH = Pattern.compile("\\bStrength:\\s*\\+([\\d,]+(?:\\.\\d+)?)");
    private static final Pattern FORMAT = Pattern.compile("§.");
    private static final Pattern ARMOR = Pattern.compile("(?:(?:HOT|BURNING|FIERY|INFERNAL)_)?CRIMSON_(?:HELMET|CHESTPLATE|LEGGINGS|BOOTS)");

    static final String RAG_DEFAULT="&fRagnarock &c&l+{strength} Strength &7(&e{time}&7)";

    static String ragMessage(String template,int gain) {
        if(template==null || template.isBlank()) {
            String strength=gain>0 ? "§c§l+"+gain+" Strength" : "§cStrength active";
            return "§fRagnarock "+strength+" §7(§e10s§7)";
        }
        return MessageDraft.colors(template.strip())
            .replace("{strength}",gain>0?Integer.toString(gain):"?")
            .replace("{time}","10s");
    }

    static int bonus(String line) {
        var m = STRENGTH.matcher(FORMAT.matcher(line).replaceAll(""));
        if (!m.find()) return 0;
        try { return (int)(1.5 * Double.parseDouble(m.group(1).replace(",", ""))); }
        catch (NumberFormatException ignored) { return 0; }
    }

    static float radius(boolean useTier,boolean wearing,boolean upgraded) {
        return 3f + (useTier && wearing ? (upgraded ? 1f : .5f) : 0f);
    }

    static int hex(String value) {
        int start=value.startsWith("#")?1:0;
        if(value.length()-start!=6)return -1;
        int rgb=0;
        for(int i=start;i<value.length();i++){
            int digit=Character.digit(value.charAt(i),16);
            if(digit<0)return -1;
            rgb=(rgb<<4)|digit;
        }
        return rgb;
    }

    static boolean crimson(String id) { return ARMOR.matcher(id).matches(); }

    static boolean completion(String sound, float pitch) {
        return castPitch(pitch) && wolfCue(sound);
    }

    static boolean wolfCue(String sound) {
        return sound.startsWith("entity.wolf") && sound.endsWith(".death")
            && (sound.charAt(11)=='.' || sound.charAt(11)=='_');
    }

    private static boolean castPitch(float pitch) {
        return Math.abs(pitch-1.4920635f)<.0001f || Math.abs(pitch-1.5f)<.0001f;
    }

    static String seconds(int ticks) {
        int tenths = (ticks + 1) / 2;
        return tenths / 10 + "." + tenths % 10;
    }
}
