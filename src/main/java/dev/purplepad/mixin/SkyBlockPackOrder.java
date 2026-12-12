package dev.purplepad.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.nucleus.NucleusMod;
import dev.purplepad.SkyBlockPacks;
import java.util.List;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PackRepository.class)
abstract class SkyBlockPackOrder {
    @ModifyReturnValue(method = "rebuildSelected", at = @At("RETURN"))
    private List<Pack> kca$belowLocal(List<Pack> packs) {
        return SkyBlockPacks.reorder(packs, Pack::getId, pack -> pack.getPackSource() == PackSource.SERVER
            && NucleusMod.CONFIG.kcaEnabled && NucleusMod.CONFIG.skyBlockPackBelowLocal);
    }
}
