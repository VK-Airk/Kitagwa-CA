package studio;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.zip.*;
import org.slf4j.LoggerFactory;

public final class StudioPacks {
    private static final String ROOT = "assets/hypixel_skyblock/";
    public static final String LOOSHY = "sbs_looshy";
    public static final String HYPIXEL = "sbs_hypixel";
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("SkyBlock Studio");
    private StudioPacks() {}

    public static void discover(Path folder, Consumer<Pack> output) {
        if (!Files.isDirectory(folder)) return;
        Set<String> loaded=new HashSet<>();
        try (var listing=Files.list(folder)) {
            var candidates=listing.filter(Files::isRegularFile)
                .filter(p->p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip"))
                .sorted(Comparator.comparingLong((Path p)->p.toFile().lastModified()).reversed()).toList();
            for(Path file:candidates){
                try(var zip=new ZipFile(file.toFile())){
                    String namespace=identify(file,zip);
                    if(namespace==null || loaded.contains(namespace))continue;
                    String title=namespace.equals(HYPIXEL)?"Hypixel Base":"Looshy";
                    String id=namespace.equals(HYPIXEL)?"hypixel":"looshy";
                    Path cache=Files.createDirectories(folder.resolveSibling(".skyblockstudio"));
                    String source=file+":"+Files.size(file)+":"+Files.getLastModifiedTime(file)+":"+namespace+":v4";
                    Path target=cache.resolve(UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8))+".zip");
                    if(!Files.isRegularFile(target)){
                        var mod=FabricLoader.getInstance().getModContainer("skyblockstudio").orElseThrow();
                        var icon=mod.findPath("pack.png").orElseThrow(()->new IOException("Missing Studio pack icon"));
                        build(zip,cache,target,namespace,title,icon);
                    }
                    var info=new PackLocationInfo("skyblockstudio/"+id,Component.literal("Studio - "+title+" models"),PackSource.BUILT_IN,Optional.empty());
                    var pack=Pack.readMetaAndCreate(info,new FilePackResources.FileResourcesSupplier(target),
                        PackType.CLIENT_RESOURCES,new PackSelectionConfig(true,Pack.Position.BOTTOM,true));
                    if(pack!=null){
                        output.accept(pack);
                        loaded.add(namespace);
                        if(loaded.size()==2)break;
                    }
                }catch(IOException | JsonParseException ex){LOG.warn("Could not load Studio models from {}",file,ex);}
            }
        }catch(IOException ex){LOG.warn("Could not discover Studio model packs",ex);}
    }

    static String identify(Path path,ZipFile zip) throws IOException {
        String name=path.getFileName().toString().toLowerCase(Locale.ROOT);
        if(name.contains("looshy")){
            return zip.stream().anyMatch(e->e.getName().startsWith(ROOT+"items/") && e.getName().endsWith(".json"))?LOOSHY:null;
        }
        var license=zip.getEntry("LICENSE");
        if(license==null || zip.getEntry(ROOT+"items/item/uncategorized/hyperion.json")==null)return null;
        try(var in=zip.getInputStream(license)){
            String header=new String(in.readNBytes(128),StandardCharsets.UTF_8);
            return header.contains("HYPIXEL SKYBLOCK RESOURCE PACK LICENSE")?HYPIXEL:null;
        }
    }

    static void build(ZipFile zip,Path cache,Path target,String namespace,String title,Path icon) throws IOException {
        Path tmp=Files.createTempFile(cache,"models-",".tmp");
        try {
            try (var out=new ZipOutputStream(Files.newOutputStream(tmp))) {
                var format=SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES);
                String version="["+format.major()+","+format.minor()+"]";
                out.putNextEntry(new ZipEntry("pack.mcmeta"));
                out.write(("{\"pack\":{\"description\":\"Studio "+title+" models\",\"min_format\":"+version+",\"max_format\":"+version+"}}").getBytes(StandardCharsets.UTF_8));
                out.putNextEntry(new ZipEntry("pack.png"));
                Files.copy(icon, out);
                for (var e : Collections.list(zip.entries())) {
                    if (e.isDirectory() || !e.getName().startsWith(ROOT)) continue;
                    String path=e.getName().substring(ROOT.length());
                    if (!path.matches("(items|models|textures)/[a-z0-9_./-]+") || path.contains("..")) continue;
                    // A few beta definitions supply a sprite but omit its inventory model.
                    if(path.startsWith("textures/") && path.endsWith(".png")){
                        String id=path.substring(9,path.length()-4);
                        if(zip.getEntry(ROOT+"items/"+id+".json")!=null && zip.getEntry(ROOT+"models/"+id+".json")==null){
                            out.putNextEntry(new ZipEntry("assets/"+namespace+"/models/"+id+".json"));
                            var misplaced=zip.getEntry(ROOT+"textures/"+id+".json");
                            if(misplaced!=null){
                                try(var reader=new InputStreamReader(zip.getInputStream(misplaced),StandardCharsets.UTF_8)){
                                    out.write(remap(JsonParser.parseReader(reader),zip,namespace).toString().getBytes(StandardCharsets.UTF_8));
                                }
                            }else{
                                String model="{\"parent\":\"minecraft:item/handheld\",\"textures\":{\"layer0\":\""+namespace+":"+id+"\"}}";
                                out.write(model.getBytes(StandardCharsets.UTF_8));
                            }
                        }
                    }
                    out.putNextEntry(new ZipEntry("assets/"+namespace+"/"+path));
                    try(var in=zip.getInputStream(e)) {
                        if(path.endsWith(".json")) {
                            var json=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8));
                            out.write(remap(json,zip,namespace).toString().getBytes(StandardCharsets.UTF_8));
                        } else in.transferTo(out);
                    }
                }
            }
            Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }
    private static JsonElement remap(JsonElement value,ZipFile zip,String namespace) {
        if (value.isJsonObject()) value.getAsJsonObject().entrySet().forEach(e -> e.setValue(remap(e.getValue(),zip,namespace)));
        else if(value.isJsonArray()) {
            var a=value.getAsJsonArray();
            for(int i=0;i<a.size();i++) a.set(i,remap(a.get(i),zip,namespace));
        } else if(value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            String s=value.getAsString();
            if(s.startsWith("hypixel_skyblock:")) {
                String p=s.substring(s.indexOf(':')+1);
                if(zip.getEntry(ROOT+"models/"+p+".json")!=null || zip.getEntry(ROOT+"textures/"+p+".png")!=null || zip.getEntry(ROOT+"items/"+p+".json")!=null)
                    return new JsonPrimitive(namespace+":"+p);
            }
        }
        return value;
    }
}
