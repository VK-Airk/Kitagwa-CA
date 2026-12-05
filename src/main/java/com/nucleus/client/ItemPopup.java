package com.nucleus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.nucleus.client.mixin.GuiSceneAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/** Composites the original item model directly into the reward HUD. */
final class ItemPopup {
    private final ItemStackRenderState model;
    private final float offX = java.util.concurrent.ThreadLocalRandom.current().nextFloat(-1f,1f);
    private final float offY = java.util.concurrent.ThreadLocalRandom.current().nextFloat(-1f,1f);
    private final boolean mirror = java.util.concurrent.ThreadLocalRandom.current().nextBoolean();
    private final float extent;
    private final float yaw;
    private final float peak;
    private final long started;
    private final long duration;

    ItemPopup(ItemStack stack, float yaw, float peak, long started, long duration) {
        this(resolve(stack),yaw,peak,started,duration);
    }

    private static ItemStackRenderState resolve(ItemStack stack){
        var model=new ItemStackRenderState();
        var client = Minecraft.getInstance();
        client.getItemModelResolver().updateForTopItem(model, stack, ItemDisplayContext.FIXED, client.level, null, 0);
        var modelId=stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
        if(model.isEmpty() && modelId!=null && modelId.getNamespace().equals("hypixel_skyblock")){
            var bundled=JackpotAnimation.DropType.bundledModel(stack,modelId);
            client.getItemModelResolver().updateForTopItem(model,bundled,ItemDisplayContext.FIXED,client.level,null,0);
        }
        if (model.isEmpty()) throw new IllegalArgumentException("Empty reward model for " + stack);
        return model;
    }

    static ItemPopup preview(JackpotAnimation.DropType drop){
        var client=Minecraft.getInstance();
        float yaw=JackpotAnimation.faceYaw(drop);
        if(client.level!=null)return new ItemPopup(drop.stack(),yaw,.5f,0,1000);
        // At the title screen the item registry has no bound stack components yet.
        var id=switch(drop){
            case DIVANS_ALLOY -> net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","divan_alloy");
            case QUICK_CLAW -> net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","reward/quick_claw");
            case JADE_DYE -> net.minecraft.resources.Identifier.fromNamespaceAndPath("kca","reward/jade_dye");
            case BUNDLE -> net.minecraft.resources.Identifier.withDefaultNamespace("bundle");
            default -> JackpotHud.dropIcon(drop,"ruby").withPath(path->path.replace("textures/item/","mado/").replace(".png",""));
        };
        var model=new ItemStackRenderState();
        client.getModelManager().getItemModel(id).update(model,ItemStack.EMPTY,client.getItemModelResolver(),ItemDisplayContext.FIXED,null,null,0);
        if(model.isEmpty())throw new IllegalArgumentException("Empty reward preview for "+id);
        return new ItemPopup(model,yaw,.5f,0,1000);
    }

    private ItemPopup(ItemStackRenderState model,float yaw,float peak,long started,long duration){
        this.model=model;
        var box = model.getModelBoundingBox();
        extent = (float)Math.max(.25, Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize())));
        this.yaw = yaw;
        this.peak = peak;
        this.started = started;
        this.duration = Math.clamp(Math.round(duration / 50f), 1, 400) * 50L;
    }

    void drawStage(GuiGraphicsExtractor gfx,float x,float y,float size){
        submit(gfx,Math.round(x),Math.round(y),size/extent,rotation(0,0,0));
    }

    void draw(GuiGraphicsExtractor gfx,float x,float y,float hatchSize,float spinBlend,long now,float turn,float progress) {
        float bank=8f*Mth.sin(2*Math.PI*progress);
        var rotation=rotation(turn,bank,progress);
        boolean anchored=JackpotAnimation.reveal!=com.nucleus.NucleusConfig.Reveal.Classic || CrystalVaultHud.dyeEnding();
        if(anchored){
            submit(gfx,Math.round(x),Math.round(y),hatchSize/extent,rotation);
            return;
        }
        float t = Math.clamp((now - started) / (float)duration, 0f, 1f);
        float p = t < peak ? .5f * t / peak : .5f + .5f * (t - peak) / (1f - peak);
        float curve = p * (4f + p * (-13.8f + p * (25.5f + p * (-24.95f + 10.25f * p))));
        // Project the original totem camera path into GUI pixels. Its projected scale grows
        // tenfold between the distant entrance and the closest approach.
        float depth = 10f - 9f * Mth.sin(Math.PI * curve);
        float h = gfx.guiHeight(), w = gfx.guiWidth();
        float focal = h * .714074f; // half-height / tan(70-degree HUD FOV / 2)
        float fade = Math.clamp((1f-p)/.15f, 0f, 1f);
        float scale = Mth.lerp(spinBlend,hatchSize/extent,.65f*focal/depth) * fade * fade;
        float hold=JackpotAnimation.turnProgress((t-.70)/.20);
        scale=Mth.lerp(hold,scale,hatchSize/extent);
        if (scale < .5f) return;
        float drift = .3f * focal / depth * Math.abs(Mth.sin(2*Math.PI*curve));
        if (mirror) {
            if (p>.5f) drift=-drift;
            if (p>.3f && p<.7f) drift *= .5f-.5f*Mth.cos(5*Math.PI*(p-.5f));
        }
        // x/y already interpolate from the hatch to the normal reveal position.
        int cx = Math.round(x + (1-hold)*spinBlend * offX * (w/h) * drift);
        int cy = Math.round(y + (1-hold)*spinBlend * (.02f*h - offY * drift));
        submit(gfx,cx,cy,scale,rotation);
    }

    private void submit(GuiGraphicsExtractor gfx,int cx,int cy,float scale,Quaternionf rotation) {
        scale*=com.nucleus.NucleusMod.CONFIG.rewardSizePercent/100f;
        if(scale<.5f)return;
        int radius = (int)Math.ceil(gfx.guiHeight()*.36f);
        ((GuiSceneAccessor)gfx).kcaSceneState().addPicturesInPictureState(
            new Frame(this, rotation, scale, cx-radius, cy-radius, cx+radius, cy+radius,null));
    }

    private Quaternionf rotation(float spin,float tilt,float poseWeight){
        var cfg=com.nucleus.NucleusMod.CONFIG;
        return rotation(spin,tilt,poseWeight,cfg.rewardPitch,cfg.rewardYaw,cfg.rewardRoll);
    }
    private Quaternionf rotation(float spin,float tilt,float poseWeight,int pitch,int poseYaw,int roll){
        float radians=(float)(Math.PI/180);
        return new Quaternionf().rotationX((float)Math.PI).rotateY(yaw*radians).rotateX(6f*radians)
            .rotateY((6f+spin%360f)*radians)
            .rotateX(tilt*radians).rotateZ(tilt*radians)
            .rotateXYZ(pitch*radians*poseWeight,poseYaw*radians*poseWeight,roll*radians*poseWeight);
    }

    boolean previewFailed;
    void drawPreview(GuiGraphicsExtractor gfx,int x,int y,float size,int pitch,int yaw,int roll,int percent,float spin,float phase){
        var pose=gfx.pose();
        var center=pose.transformPosition(x,y,new org.joml.Vector2f());
        size*=percent/100f;
        float factor=(float)Math.hypot(pose.m00(),pose.m01());
        int radius=Math.max(1,Math.round(size*.72f*factor));
        int cx=Math.round(center.x),cy=Math.round(center.y);
        var clip=dev.purplepad.KcaWindow.contentClip();
        if(clip!=null && !clip.overlaps(new ScreenRectangle(cx-radius,cy-radius,2*radius,2*radius)))return;
        ((GuiSceneAccessor)gfx).kcaSceneState().addPicturesInPictureState(
            new Frame(this,rotation(spin,0,phase,pitch,yaw,roll),size*factor/extent,cx-radius,cy-radius,cx+radius,cy+radius,clip));
    }

    private record Frame(ItemPopup reward, Quaternionf rotation, float scale, int x0, int y0, int x1, int y1, ScreenRectangle scissorArea)
            implements PictureInPictureRenderState {
        public ScreenRectangle bounds() { return PictureInPictureRenderState.getBounds(x0,y0,x1,y1,scissorArea); }
    }

    // Both adjacent models share one render target. Submitting two independent
    // item frames would let the second overwrite the first frame's texture.
    static void drawStrip(GuiGraphicsExtractor gfx, ItemPopup first, ItemPopup second, int x, int y,
                          int half, int window, int spacing, float offset) {
        float size=2f*half*com.nucleus.NucleusMod.CONFIG.rewardSizePercent/100f;
        ((GuiSceneAccessor)gfx).kcaSceneState().addPicturesInPictureState(
            new StripFrame(first,second,size,spacing,offset,x-window,y-window,x+window,y+window));
    }

    private record StripFrame(ItemPopup first, ItemPopup second, float size, int spacing, float offset,
                             int x0, int y0, int x1, int y1) implements PictureInPictureRenderState {
        public float scale(){return 1f;}
        public ScreenRectangle scissorArea(){return null;}
        public ScreenRectangle bounds(){return PictureInPictureRenderState.getBounds(x0,y0,x1,y1,null);}
    }

    private static final class StripRenderer extends PictureInPictureRenderer<StripFrame> {
        @Override public Class<StripFrame> getRenderStateClass(){return StripFrame.class;}
        @Override protected String getTextureLabel(){return "KCA prize strip";}
        @Override protected float getTranslateY(int height,int guiScale){return height*.5f;}
        @Override protected void renderToTexture(StripFrame f,PoseStack pose,SubmitNodeCollector collector){
            Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_FLAT);
            drawItem(f.first,-f.offset,f.size,pose,collector);
            drawItem(f.second,f.spacing-f.offset,f.size,pose,collector);
        }

        private void drawItem(ItemPopup item,float x,float size,PoseStack pose,SubmitNodeCollector collector){
            pose.pushPose();
            try {
                pose.translate(x,0,0);
                float scale=size/item.extent;
                pose.scale(scale,scale,scale);
                pose.mulPose(item.rotation(0,0,0));
                item.model.submit(pose,collector,0xF000F0,OverlayTexture.NO_OVERLAY,0);
            } catch(RuntimeException failure) {
                JackpotAnimation.rewardRenderFailed(item,failure);
            } finally { pose.popPose(); }
        }
    }

    static void register() {
        PictureInPictureRendererRegistry.register(context -> new Renderer());
        PictureInPictureRendererRegistry.register(context -> new StripRenderer());
    }

    private static final class Renderer extends PictureInPictureRenderer<Frame> {
        @Override public Class<Frame> getRenderStateClass() { return Frame.class; }
        @Override protected String getTextureLabel() { return "KCA reward"; }
        @Override protected float getTranslateY(int height,int guiScale) { return height * .5f; }
        @Override protected void renderToTexture(Frame frame, PoseStack pose, SubmitNodeCollector collector) {
            try {
                var game = Minecraft.getInstance().gameRenderer;
                game.lighting().setupFor(Lighting.Entry.ITEMS_FLAT);
                pose.mulPose(frame.rotation);
                frame.reward.model.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
            } catch (RuntimeException failure) {
                if(frame.scissorArea!=null)frame.reward.previewFailed=true;
                else JackpotAnimation.rewardRenderFailed(frame.reward, failure);
            }
        }
    }
}
