package studio.mixin;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.Mannequin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.StudioPoses;
import studio.StudioCamera;

@Mixin(LivingEntityRenderer.class)
abstract class ActorRendererMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",at=@At("RETURN"))
    private void studio$extract(LivingEntity entity, LivingEntityRenderState state,float delta,CallbackInfo ci){
        var preset=entity instanceof Mannequin || entity instanceof Mob && entity.hasCustomName()?StudioPoses.read(entity):null;
        if(state instanceof StudioPoses.State posed)posed.studio$setPose(preset);
        if(preset==StudioPoses.DINNERBONE)state.isUpsideDown=true;
    }
    // Change only the HUD gate. Keep vanilla team, distance and invisibility checks.
    @Redirect(method="shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/Hud;isHidden()Z"))
    private boolean studio$keepNames(Hud hud){return hud.isHidden() && !StudioCamera.active();}
}
