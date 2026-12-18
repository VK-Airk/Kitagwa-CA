package studio.mixin;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.StudioCamera;

@Mixin(Gui.class)
abstract class PhotoGuiMixin {
    @Shadow @Final private GuiRenderState guiRenderState;
    @Inject(method="extractRenderState",at=@At("RETURN"))
    private void studio$cleanFrame(CallbackInfo ci){
        Gui gui=(Gui)(Object)this;
        if(StudioCamera.active() && gui.screen()==null && gui.overlay()==null && gui.hud.isHidden()){
            guiRenderState.reset();
            guiRenderState.isHudHidden=true;
        }
    }
}
