package studio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Measure in the same order as DisplayRenderer, including pack-specific fixed transforms. */
final class DisplayGeometry {
    private final Vector3f min=new Vector3f(Float.POSITIVE_INFINITY);
    private final Vector3f max=new Vector3f(Float.NEGATIVE_INFINITY);

    private void sample(Matrix4f matrix, Vector3fc vertex){
        var point=matrix.transformPosition(vertex,new Vector3f());
        if(point.isFinite()){
            min.min(point);
            max.max(point);
        }
    }

    static DisplayGeometry measure(Minecraft client, Display display){
        var result=new DisplayGeometry();
        var transform=display.renderState().transformation().get(1);
        var matrix=new Matrix4f().rotationYXZ((float)Math.toRadians(-display.getYRot()),
            (float)Math.toRadians(display.getXRot()),0).mul(transform.getMatrix());
        if(display instanceof Display.ItemDisplay item){
            var state=new ItemStackRenderState();
            var render=item.itemRenderState();
            client.getItemModelResolver().updateForNonLiving(state,render.itemStack(),render.itemTransform(),item);
            matrix.rotateY((float)Math.PI);
            state.visitExtents(vertex->result.sample(matrix,vertex));
        }else if(display instanceof Display.TextDisplay text){
            var render=text.textRenderState();
            var lines=client.font.split(render.text(),Math.max(1,render.lineWidth()));
            float halfWidth=lines.stream().mapToInt(client.font::width).max().orElse(1)*0.0125f;
            float height=Math.max(1,lines.size())*0.25f;
            for(int i=0;i<4;i++){
                result.sample(matrix,new Vector3f((i&1)==0?-halfWidth:halfWidth,(i&2)==0?0:height,0));
            }
        }
        if(!result.min.isFinite()){
            float origin=display instanceof Display.BlockDisplay?0:-0.5f;
            for(int i=0;i<8;i++){
                result.sample(matrix,new Vector3f(origin+(i&1),origin+((i>>1)&1),origin+((i>>2)&1)));
            }
        }
        return result;
    }

    Vector3f center(){
        return new Vector3f(min).add(max).mul(0.5f);
    }

    float span(){
        return Math.max(0.05f,max.distance(min));
    }

    String onSurface(Vec3 hit){
        Vector3f mid=center();
        // A small gap keeps single-sided sprites clear of the floor's depth buffer.
        return horizontal(hit.x-mid.x)+" "+SceneTarget.decimal(hit.y-min.y+0.002)+" "+horizontal(hit.z-mid.z);
    }

    private static String horizontal(double value){
        String number=SceneTarget.decimal(value);
        // Absolute integer X/Z command arguments otherwise snap to block centers.
        return number.contains(".")?number:number+".0";
    }
}
