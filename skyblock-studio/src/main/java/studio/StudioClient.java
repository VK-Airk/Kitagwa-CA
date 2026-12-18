package studio;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class StudioClient implements ClientModInitializer {
    static KeyMapping openKey;
    @Override public void onInitializeClient() {
        var category=KeyMapping.Category.register(net.minecraft.resources.Identifier.parse("skyblockstudio:controls"));
        StudioCamera.register(category);
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblockstudio.open", GLFW.GLFW_KEY_K, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            StudioTransport.tick(client);
            StudioCamera.tick(client);
            while (openKey.consumeClick()) if (client.player != null && client.gui.screen() == null) open(client);
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
            dispatcher.register(ClientCommands.literal("studio").executes(command -> {
                var client = Minecraft.getInstance();
                client.schedule(() -> open(client));
                return 1;
            })));
    }

    private static void open(Minecraft client) {
        if (client.level != null && client.player != null) client.gui.setScreen(new StudioHome());
    }
}
