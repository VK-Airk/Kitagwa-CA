package studio.mixin;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.*;
import studio.StudioPoses;

@Mixin(AvatarRenderState.class)
abstract class ActorStateMixin implements StudioPoses.State {
    @Unique private StudioPoses.Preset studio$pose;
    public StudioPoses.Preset studio$getPose(){return studio$pose;}
    public void studio$setPose(StudioPoses.Preset value){studio$pose=value;}
}
