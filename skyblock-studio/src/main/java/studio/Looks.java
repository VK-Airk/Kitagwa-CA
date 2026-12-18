package studio;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Looks {
    record Look(String id, String name, String material, String appearance, JsonObject components, String search) {}
    static final List<Look> ALL = load();
    private static List<Look> load() {
        var list = new ArrayList<Look>();
        try (var input = Looks.class.getResourceAsStream("/studio-catalog.json");
             var reader = new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8)) {
            for (var value : JsonParser.parseReader(reader).getAsJsonArray()) {
                var row = value.getAsJsonObject();
                String id = row.get("id").getAsString(), name = row.get("name").getAsString();
                list.add(new Look(id, name, row.get("material").getAsString(),row.get("appearance").getAsString(),
                    row.getAsJsonObject("components"), (name + " " + id).toLowerCase(Locale.ROOT)));
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return List.copyOf(list);
    }
    static Look initial() { return ALL.stream().filter(l -> l.id().equals("HYPERION")).findFirst().orElseThrow(); }
}
