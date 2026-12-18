package studio.mixin;

import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.StudioPacks;

@Mixin(FolderRepositorySource.class)
abstract class StudioPackMixin {
    @Shadow @Final private Path folder;
    @Shadow @Final private PackType packType;
    @Inject(method="loadPacks",at=@At("RETURN"))
    private void studioModels(Consumer<Pack> packs, CallbackInfo ci) {
        if(packType==PackType.CLIENT_RESOURCES) StudioPacks.discover(folder,packs);
    }
}
