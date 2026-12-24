package dev.purplepad;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/** Loaded once, on the first search. The build extracts the setting names from the UI. */
final class SettingsSearch {
    private static final Pattern SEPARATORS=Pattern.compile("[^\\p{L}\\p{N}]+");
    record Hit(String page,int tab,int effect,String label,String description) {
        String keywords(){
            String extra=switch(label){
                case "Chest value","Chest panel position" -> "skysoft sbo storage dungeon profit overlay drag move reset detailed classic simple";
                case "SkyBlock pack priority" -> "pack disabler bottom resource packs textures";
                case "Automatic placement" -> "waypoint mode manual jungle temple";
                case "Scavenged tools" -> "scavenger tracker";
                case "Dungeons accent","Nucleus accent" -> "appearance color";
                case "Custom waypoints" -> "custom coordinates coords capture import export";
                case "Landmarks","Pin color" -> "landmark icons color hex map pins edit";
                case "Map layers" -> "pins markers colors hex landmarks expedition gem route map icons";
                case "Splits" -> "drag drop reorder checkpoint route";
                case "Minecraft controls" -> "keybind keyboard shortcuts";
                case "Menu typeface" -> "font minecraft book serif";
                case "Reward display","Model rotation" -> "3d item model preview";
                default -> "";
            };
            return page+" "+description+" "+extra;
        }
    }
    static String normalize(String s) {
        return SEPARATORS.matcher(s.toLowerCase(Locale.ROOT)).replaceAll(" ").strip();
    }
    static final List<Hit> INDEX=load();
    private static List<Hit> load(){
        try(var stream=SettingsSearch.class.getResourceAsStream("/kca-search.tsv")){
            if(stream==null)return List.of();
            var result=new ArrayList<Hit>();
            var reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8));
            for(String line;(line=reader.readLine())!=null;){
                var p=line.split("\\t",-1);
                result.add(new Hit(p[0],Integer.parseInt(p[1]),Integer.parseInt(p[2]),p[3],p[4]));
            }
            return List.copyOf(result);
        }catch(IOException | IllegalArgumentException e){
            System.getLogger("KCA").log(System.Logger.Level.WARNING,"Cannot read setting index",e);
            return List.of();
        }
    }
}
