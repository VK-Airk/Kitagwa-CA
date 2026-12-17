package dev.purplepad;

import net.minecraft.gizmos.Gizmo;
import net.minecraft.gizmos.GizmoPrimitives;
import net.minecraft.world.phys.Vec3;

/** A closed, horizontal loop. Only the center changes as the player moves. */
record SwipeRing(Vec3 center, float radius, int rgb) implements Gizmo {
    static final int SEGMENTS=96;
    private static final double[] X=new double[SEGMENTS], Z=new double[SEGMENTS];
    static {
        for(int i=0;i<SEGMENTS;i++){
            double angle=i*(2*Math.PI/SEGMENTS);
            X[i]=Math.cos(angle);
            Z[i]=Math.sin(angle);
        }
    }

    @Override public void emit(GizmoPrimitives sink,float opacity) {
        int argb=(Math.round(opacity*255)<<24)|(rgb&0xffffff);
        Vec3 first=center.add(radius,0,0), previous=first;
        for(int i=1;i<SEGMENTS;i++){
            Vec3 next=center.add(X[i]*radius,0,Z[i]*radius);
            sink.addLine(previous,next,argb,2f);
            previous=next;
        }
        sink.addLine(previous,first,argb,2f);
    }
}
