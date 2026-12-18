package studio.mixin;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.StudioPoses;

@Mixin(HumanoidModel.class)
abstract class ActorModelMixin {
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",at=@At("RETURN"))
    private void studio$apply(HumanoidRenderState state,CallbackInfo ci){
        if(state instanceof StudioPoses.State posed && posed.studio$getPose()!=null)
            posed.studio$getPose().apply((HumanoidModel<?>)(Object)this);
    }
}
