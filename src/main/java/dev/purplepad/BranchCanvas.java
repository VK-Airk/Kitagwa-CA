package dev.purplepad;

import java.util.ArrayList;
import java.util.List;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nucleus.client.mixin.GuiSceneAccessor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;

/** The branches are placed in map space. The title bar and section rail stay in window space. */
final class BranchCanvas {
    private static final Identifier FACE=DiamondControl.texture("face"), LINE=DiamondControl.texture("soft_line"),
        RIBBON=DiamondControl.texture("ribbon"), MEDAL=DiamondControl.texture("trophy");
    private final KcaMenu host;
    private final List<Node> roots=new ArrayList<>(), leaves=new ArrayList<>();
    private int w,h,expanded=-1;
    private float panX,panY,targetX,targetY,pressAge=1;
    private long last;
    private Node pressed,hover,released,openGroup;
    private long hoverSince;
    private final List<Branch> branches=new ArrayList<>();
    private float velocityX,velocityY;
    private static final class Branch {
        final List<Node> nodes=new ArrayList<>();
        float age,duration;
    }
    // Section index, attachment in this list, outward and vertical distance, delay and curve bow.
    private record Shoot(int section,int from,int x,int y,float delay,int bow){}
    private static final Shoot[][] SHAPES={
        {new Shoot(3,-1,60,-47,0,-14), new Shoot(1,-1,129,-2,.16f,12), new Shoot(6,-1,48,55,.32f,13),
         new Shoot(0,0,143,-73,.41f,-13), new Shoot(4,0,35,-93,.55f,9),
         new Shoot(2,1,198,-39,.61f,12), new Shoot(5,1,223,13,.75f,-8)},
        {new Shoot(0,-1,65,79,0,-9),new Shoot(1,-1,-10,87,.16f,9),new Shoot(2,-1,-101,52,.31f,-9),
         new Shoot(3,0,132,120,.40f,9),new Shoot(4,1,2,153,.56f,8),
         new Shoot(5,0,77,169,.66f,12),new Shoot(6,-1,-105,73,.31f,-12),new Shoot(7,1,-100,141,.81f,-9)},
        {new Shoot(0,-1,57,-52,0,-16),new Shoot(1,-1,85,23,.23f,19),new Shoot(2,1,155,-16,.64f,-12),new Shoot(3,0,143,-80,.43f,-9)},
        {new Shoot(0,-1,62,-38,0,-15),new Shoot(1,-1,107,22,.26f,18)},
        {new Shoot(0,-1,66,37,0,14),new Shoot(1,-1,103,-29,.26f,-15)}
    };
    private static final float TRAVEL=.44f;
    private float startX,startY,baseX,baseY;
    private boolean grabbing,moved,pictureDown,pictureHot;
    private int portraitX,portraitY,portraitW,portraitH;
    private static final class Node {
        final int id,depth;
        final String name;
        final MenuType.MapLabel label;
        final Identifier icon;
        final float x,y,r;
        final Runnable action;
        float displayX,displayY,t,delay,controlX,controlY,revealAge,light,halfLabel;
        Trail trail;
        Node parent;
        boolean hasChildren;
        Node(int id,int depth,String name,Identifier icon,float x,float y,float r,Runnable action){
            this.id=id;this.depth=depth;this.name=name;label=new MenuType.MapLabel(name,depth==0?8.8f:7.6f);this.icon=icon;this.x=x;this.y=y;this.r=r;this.action=action;
        }
    }
    BranchCanvas(KcaMenu host){this.host=host;}
    void layout(int width,int height){
        if(w==width && h==height && !roots.isEmpty())return;
        w=width;h=height;roots.clear();
        float r=Math.clamp(h*.080f,14,23);int[] xx={26,50,75,25,74}, yy={31,78,62,62,31};
        String[] names={"Nucleus","General","Dungeons","Chat","Crimson"};
        for(int i=0;i<5;i++)if(KcaEdition.includesNode(i))roots.add(new Node(i,0,names[i],host.mapIcon(i),w*xx[i]/100f,h*yy[i]/100f,r,null));
        if(KcaEdition.GENERAL)roots.add(new Node(5,0,"Timer",DiamondControl.texture("rift_trophy_lazy_living"),w*.34f,h*.82f,r*.71f,()->host.mapOpen(1,"Timer and stopwatch")));
        if(KcaEdition.NUCLEUS)roots.add(new Node(6,0,"Music",DiamondControl.texture("harp"),w*.66f,h*.82f,r*.71f,()->host.mapOpen(0,"Sounds")));
        portraitW=Math.round(r*2.7f);portraitH=Math.round(portraitW*1.28f);portraitX=(w-portraitW)/2;portraitY=Math.round(h*.52f)-portraitH;
        for(Node n:roots){
            n.halfLabel=n.label.halfWidth;
            float cx=w*.5f,cy=portraitY+portraitH;
            boolean lower=n.id==1 || n.id>=5;
            float jx=lower?cx:cx+(n.x-cx)*.36f,jy=lower?cy+h*.11f:cy;
            n.trail=Trail.trunk(cx,cy,jx,jy,n.x,n.y);
        }
        branches.clear();
        for(int id=0;id<SHAPES.length;id++)branches.add(new Branch());
        for(Node main:roots)if(main.action==null)buildBranch(main);
        if(expanded>=0)expand(expanded,false);else if(host.mapInitial()>=0)expand(host.mapInitial(),false);
    }
    private Node root(int id){for(var n:roots)if(n.id==id)return n;throw new IllegalArgumentException();}
    private void buildBranch(Node root){
        int id=root.id,sign=(id==2 || id==4)?1:-1;
        var names=host.mapNames(id);
        float sx=Math.clamp((w-75f)/350f,.66f,1.09f),sy=Math.clamp((h-51f)/201f,.64f,1.11f);
        Branch branch=branches.get(id);
        Node[] anchors=new Node[SHAPES[id].length];
        for(int i=0;i<anchors.length;i++){
            Shoot shoot=SHAPES[id][i];
            if(shoot.section>=names.size() || (id==1 && shoot.section==2))continue; // Timer already has a permanent home shortcut.
            Node parent=shoot.from<0?root:anchors[shoot.from];
            if(parent==null)parent=root;
            String name=names.get(shoot.section);
            Node n=new Node(shoot.section,parent.depth+1,name,
                host.mapLeafIcon(id,shoot.section),root.x+sign*shoot.x*sx,root.y+shoot.y*sy,
                root.r*(parent==root?.79f:.62f),()->host.mapOpen(id,name));
            n.parent=parent;
            parent.hasChildren=true;
            n.delay=id==0 && n.depth==2?(i%2==1?0:.12f):shoot.delay;
            float vx=n.x-parent.x,vy=n.y-parent.y;
            float bend=shoot.bow*sign*Math.min(sx,sy)/(float)Math.max(1,Math.hypot(vx,vy));
            n.controlX=parent.x+.45f*vx-vy*bend;n.controlY=parent.y+.45f*vy+vx*bend;
            n.halfLabel=n.label.halfWidth;
            n.trail=Trail.twig(n);
            anchors[i]=n;branch.nodes.add(n);branch.duration=Math.max(branch.duration,n.delay+TRAVEL);
        }
    }
    private void expand(int id,boolean animate){
        expanded=id;openGroup=null;leaves.clear();
        if(id<0){targetX=targetY=0;if(!animate)settle();return;}
        Node main=root(id);Branch branch=branches.get(id);leaves.addAll(branch.nodes);
        float left=main.x-main.r,right=main.x+main.r,top=main.y-main.r,bottom=main.y+main.r+12;
        for(Node n:leaves){
            float half=Math.max(n.r,n.halfLabel);
            left=Math.min(left,n.x-half);right=Math.max(right,n.x+half);
            top=Math.min(top,n.y-n.r);bottom=Math.max(bottom,n.y+n.r+12);
        }
        float desired=id==1?0:w*(id==2 || id==4?.47f:.53f)-main.x;
        targetX=Math.clamp(desired,Math.min(6-left,w-6-right),Math.max(6-left,w-6-right));
        targetY=h*.5f-(top+bottom)*.5f;
        if(!animate)settle();
    }
    private static float ease(float t){return t*t*(3-2*t);}
    private static float quad(float a,float c,float b,float t){float v=1-t;return v*v*a+2*v*t*c+t*t*b;}
    private void update(){
        long now=System.nanoTime();float dt=last==0?0:Math.min(.20f,(now-last)/1e9f);last=now;
        dt*=com.nucleus.NucleusMod.CONFIG.menuMotionScale();
        if(panX!=targetX || panY!=targetY || velocityX!=0 || velocityY!=0){
            float damp=(float)Math.exp(-9*dt),dx=panX-targetX,dy=panY-targetY;
            float cx=velocityX+9*dx,cy=velocityY+9*dy;
            panX=targetX+(dx+cx*dt)*damp;panY=targetY+(dy+cy*dt)*damp;
            velocityX=(velocityX-9*cx*dt)*damp;velocityY=(velocityY-9*cy*dt)*damp;
            if(Math.abs(panX-targetX)+Math.abs(panY-targetY)<.015f && Math.abs(velocityX)+Math.abs(velocityY)<.14f){
                panX=targetX;panY=targetY;velocityX=velocityY=0;
            }
        }
        pressAge=Math.min(1,pressAge+dt/.20f);
        for(Node n:roots){n.displayX=n.x+panX;n.displayY=n.y+panY;}
        for(int i=0;i<branches.size();i++){
            Branch branch=branches.get(i);
            branch.age=Math.clamp(branch.age+(i==expanded?dt:-dt*2.2f),0,branch.duration);
            if(branch.age==0 && i!=expanded){
                if(i==0 && branch.nodes.size()>0 && branch.nodes.getFirst().t!=0)
                    for(Node n:branch.nodes){n.t=n.revealAge=n.light=0;}
                continue;
            }
            for(Node n:branch.nodes){
                Node p=n.parent;
                boolean gated=i==0 && n.depth==2;
                if(gated)n.revealAge=Math.clamp(n.revealAge+(p==openGroup && i==expanded?dt:-dt*2),0,n.delay+TRAVEL);
                float u=Math.clamp(((gated?n.revealAge:branch.age)-n.delay)/TRAVEL,0,1);
                n.t=ease(u);
                if(n.t==0)continue;
                n.displayX=(u==1?n.x:quad(p.x,n.controlX,n.x,n.t))+panX;
                n.displayY=(u==1?n.y:quad(p.y,n.controlY,n.y,n.t))+panY;
            }
        }
    }
    private static boolean hits(Node n,float x,float y){
        float dx=Math.abs(x-n.displayX),dy=y-n.displayY;
        return dx+Math.abs(dy)<=n.r+2 || (dy>=n.r && dy<=n.r+12 && dx<=n.halfLabel+2);
    }
    private Node hit(float x,float y){
        for(Node n:leaves)if(n.t>.85f && (expanded!=0 || n.depth==1 || n.parent==openGroup) && hits(n,x,y))return n;
        for(Node n:roots)if(hits(n,x,y))return n;
        return null;
    }
    private boolean picture(float x,float y){return Math.abs(x-w*.5f-panX)<=portraitW*.5f+2 && y>=portraitY+panY-2 && y<=portraitY+portraitH+panY+8;}
    boolean down(float x,float y){
        velocityX=velocityY=0;startX=x;startY=y;baseX=panX;baseY=panY;targetX=panX;targetY=panY;grabbing=true;moved=false;
        pressed=hit(x,y);pictureDown=pressed==null && picture(x,y);pressAge=0;return true;
    }
    boolean drag(float x,float y){
        if(!grabbing)return false;
        if(Math.hypot(x-startX,y-startY)>3)moved=true;
        if(moved){panX=targetX=Math.clamp(baseX+x-startX,-w*.7f,w*.7f);panY=targetY=Math.clamp(baseY+y-startY,-h*.65f,h*.65f);}
        return true;
    }
    boolean up(float x,float y){
        if(!grabbing)return false;grabbing=false;
        var node=pressed;pressed=null;
        if(!moved && ((node!=null && Math.hypot(x-startX,y-startY)<=3) || (pictureDown && picture(x,y)))){
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),1.12f,.32f));
            released=node;pressAge=0;
            if(node==null)host.mapPortrait();else if(node.action!=null)node.action.run();else expand(expanded==node.id?-1:node.id,true);
        }
        pictureDown=false;return true;
    }
    private Node suppressedHover;
    boolean back(){
        if(openGroup!=null){suppressedHover=hover;openGroup=null;settle();return true;}
        if(expanded<0)return false;
        home();return true;
    }
    void home(){expand(-1,false);}
    // Back navigation presents the destination immediately, including any open hover group.
    void settle(){
        panX=targetX;panY=targetY;velocityX=velocityY=0;pressAge=1;released=null;last=0;
        for(int i=0;i<branches.size();i++){
            Branch branch=branches.get(i);
            branch.age=i==expanded?branch.duration:0;
            for(Node n:branch.nodes){
                boolean visible=i==expanded && (i!=0 || n.depth==1 || n.parent==openGroup);
                n.t=visible?1:0;n.revealAge=visible?n.delay+TRAVEL:0;
                n.displayX=n.x+panX;n.displayY=n.y+panY;
                n.light=n==openGroup?1:0;
            }
        }
        for(Node n:roots){n.displayX=n.x+panX;n.displayY=n.y+panY;n.light=n.id==expanded?1:0;}
    }
    /** Joined strips share their endpoints. A growing branch submits one draw state for both colors. */
    private static final class Trail {
        final float[] xs,ys,nx,ny;
        final ScreenRectangle localBounds;
        Stroke cached;
        Trail(float[] xs,float[] ys){
            this.xs=xs;this.ys=ys;nx=new float[xs.length];ny=new float[xs.length];
            float left=xs[0],right=left,top=ys[0],bottom=top;
            for(int i=0;i<xs.length;i++){
                int a=Math.max(0,i-1),b=Math.min(xs.length-1,i+1);
                float dx=xs[b]-xs[a],dy=ys[b]-ys[a];
                float scale=1.2f/Math.max(.001f,(float)Math.hypot(dx,dy));
                nx[i]=-dy*scale;ny[i]=dx*scale;
                left=Math.min(left,xs[i]);right=Math.max(right,xs[i]);
                top=Math.min(top,ys[i]);bottom=Math.max(bottom,ys[i]);
            }
            int x=(int)Math.floor(left)-2,y=(int)Math.floor(top)-2;
            localBounds=new ScreenRectangle(x,y,(int)Math.ceil(right)+3-x,(int)Math.ceil(bottom)+3-y);
        }
        static Trail trunk(float x,float y,float jx,float jy,float ex,float ey){
            int a=Math.max(1,(int)Math.hypot(jx-x,jy-y)/7),b=Math.max(1,(int)Math.hypot(ex-jx,ey-jy)/6);
            float[] xs=new float[a+b+1],ys=new float[xs.length];
            for(int i=0;i<xs.length;i++){
                boolean first=i<a;float u=first?i/(float)a:(i-a)/(float)b;
                xs[i]=first?x+(jx-x)*u:jx+(ex-jx)*u;ys[i]=first?y+(jy-y)*ease(u):jy+(ey-jy)*ease(u);
            }
            return new Trail(xs,ys);
        }
        static Trail twig(Node n){
            Node p=n.parent;int steps=Math.clamp((int)Math.hypot(n.x-p.x,n.y-p.y)/6,4,30);
            float[] xs=new float[steps+1],ys=new float[steps+1];
            for(int i=0;i<=steps;i++){
                float u=i/(float)steps;
                xs[i]=quad(p.x,n.controlX,n.x,u);ys[i]=quad(p.y,n.controlY,n.y,u);
            }
            return new Trail(xs,ys);
        }
        void draw(GuiGraphicsExtractor g,ScreenRectangle clip,TextureSetup texture,float visible,float gold,int accent){
            if(cached==null || cached.visible!=visible || cached.gold!=gold || cached.accent!=accent ||
                !cached.pose.equals(g.pose(),0f) || !cached.scissorArea.equals(clip) || !cached.textureSetup.equals(texture)){
                var pose=new Matrix3x2f(g.pose());
                var bounds=localBounds.transformMaxBounds(pose).intersection(clip);
                if(bounds==null)return;
                cached=new Stroke(this,pose,clip,bounds,texture,visible,gold,accent);
            }
            ((GuiSceneAccessor)g).kcaSceneState().addGuiElement(cached);
        }
    }
    private record Stroke(Trail path,Matrix3x2f pose,ScreenRectangle scissorArea,ScreenRectangle bounds,
                          TextureSetup textureSetup,float visible,float gold,int accent) implements GuiElementRenderState {
        public RenderPipeline pipeline(){return RenderPipelines.GUI_TEXTURED;}
        public void buildVertices(VertexConsumer out){
            int count=path.xs.length-1;
            float end=visible*count,highlight=gold*count;
            for(int i=0;i<end;i++){
                float until=Math.min(1,end-i),split=Math.clamp(highlight-i,0,until);
                if(split>0)segment(out,i,0,split,accent);
                if(split<until)segment(out,i,split,until,0xffa38a9c);
            }
        }
        private void segment(VertexConsumer out,int i,float start,float end,int color){
            vertex(out,i,start,-1,0,color);vertex(out,i,start,1,1,color);
            vertex(out,i,end,1,1,color);vertex(out,i,end,-1,0,color);
        }
        private void vertex(VertexConsumer out,int i,float t,int side,float v,int color){
            float x=path.xs[i]+side*path.nx[i],y=path.ys[i]+side*path.ny[i];
            x+=t*(path.xs[i+1]+side*path.nx[i+1]-x);
            y+=t*(path.ys[i+1]+side*path.ny[i+1]-y);
            out.addVertexWith2DPose(pose,x,y).setUv(.5f,v).setColor(color);
        }
    }
    private void node(GuiGraphicsExtractor g,ScreenRectangle clip,Node n,boolean selected){
        if(n.depth>0 && n.t<.16f)return;
        var pose=g.pose();pose.pushMatrix();pose.translate(n.displayX,n.displayY);
        float size=n.depth==0?1:ease(Math.clamp((n.t-.16f)/.73f,0,1));
        pose.scale(size,size);
        int x=0,y=0;
        boolean hot=n==hover;int accent=com.nucleus.NucleusMod.CONFIG.navigationAccent;int r=Math.max(5,Math.round(n.r));
        if(n==pressed && !moved){y++;r--;}
        else if(n==released && pressAge<1){float rebound=(float)Math.sin(Math.PI*pressAge);r+=Math.round(rebound*1.3f);}
        g.blit(RenderPipelines.GUI_TEXTURED,FACE,x-r+1,y-r+2,0f,0f,2*r,2*r,128,128,128,128,0xa90d0911);
        DiamondControl.marker(g,x,y,r,n.light>0?accent:0xffa98b9e,.22f+n.light*.78f,false);
        if(n.light>.01f){
            int inset=Math.round((r-3)*ease(n.light));
            if(inset>0)g.blit(RenderPipelines.GUI_TEXTURED,FACE,x-inset,y-inset,0,0,inset*2,inset*2,
                128,128,128,128,0x62000000|(accent&0xffffff));
        }
        boolean photo=n.icon.getPath().startsWith("portraits/");int ir=Math.round(r*(photo?.89f:n.icon.equals(MEDAL)?.54f:.48f));
        CenteredIcon.draw(g,n.icon,x,y,ir);
        pose.popMatrix();
        float alpha=n.depth==0?1:ease(Math.clamp((n.t-.72f)/.28f,0,1));
        if(alpha>.02f){
            pose.pushMatrix();pose.translate(n.displayX,n.displayY);
            n.label.draw(g,clip,x,y+r+2,((int)(255*alpha)<<24)|(hot||selected?(accent&0xffffff):0xf4e4ec));
            n.halfLabel=n.label.halfWidth;
            pose.popMatrix();
        }
    }
    private void trail(GuiGraphicsExtractor g,ScreenRectangle clip,TextureSetup texture,Node n,Node route,float visible,float dt,int accent){
        if(visible<=0){n.light=0;return;}
        boolean onRoute=n==openGroup || (n.depth==0 && n.id==expanded);
        for(Node p=route;p!=null;p=p.parent)if(p==n){onRoute=true;break;}
        float before=n.parent==null?1:n.parent.light;
        n.light=Math.clamp(n.light+(onRoute && before>.86f?dt/.22f:-dt/.15f),0,1);
        n.trail.draw(g,clip,texture,visible,Math.min(visible,ease(n.light)),accent);
    }
    void draw(GuiGraphicsExtractor g,int mx,int my){
        long prior=last;update();
        float dt=prior==0?0:Math.min(.1f,(last-prior)*1e-9f);
        dt*=com.nucleus.NucleusMod.CONFIG.menuMotionScale();
        Node hit=hit(mx,my);
        if(hit!=hover){suppressedHover=null;hover=hit;hoverSince=last;}
        if(expanded==0 && hover!=suppressedHover && hover!=null && hover.depth==1 && last-hoverSince>100_000_000L && !grabbing)openGroup=hover.hasChildren?hover:null;
        pictureHot=hover==null && picture(mx,my);
        Node route=hover==suppressedHover?null:hover;
        int accent=com.nucleus.NucleusMod.CONFIG.navigationAccent|0xff000000;
        var pose=g.pose();
        var clip=new ScreenRectangle(1,0,w-2,h-1).transformMaxBounds(pose);
        var line=Minecraft.getInstance().getTextureManager().getTexture(LINE);
        var texture=TextureSetup.singleTexture(line.getTextureView(),line.getSampler());
        pose.pushMatrix();pose.translate(panX,panY);
        for(Node n:roots)trail(g,clip,texture,n,route,1,dt,accent);
        for(Branch branch:branches)if(branch.age>0)for(Node n:branch.nodes)trail(g,clip,texture,n,route,n.t,dt,accent);
        pose.popMatrix();
        int x=Math.round(portraitX+panX),y=Math.round(portraitY+panY);
        KcaMenu.round(g,x-2,y-1,portraitW+6,portraitH+6,3,0xaa100a11);
        KcaMenu.round(g,x-2,y-2,portraitW+4,portraitH+4,2,pictureHot?0xfff1c58c:0xffaa8197);
        g.fill(x,y,x+portraitW,y+portraitH,0xff342b34);
        var art=host.mapArt();
        if(art.visible()){
            float src=art.width/(float)art.height,box=portraitW/(float)portraitH;
            float u=Math.min(1,box/src),v=Math.min(1,src/box),u0=(1-u)/2,v0=(1-v)*.2f;
            g.blit(art.texture,x+1,y+1,x+portraitW-1,y+portraitH-1,u0,u0+u,v0,v0+v);
        }
        int center=x+portraitW/2;g.blit(RIBBON,center-portraitW*2/3,y+portraitH-3,center+portraitW*2/3,y+portraitH+10,0,1,0,1);
        for(Branch branch:branches)if(branch.age>0)for(Node n:branch.nodes)node(g,clip,n,n==openGroup);
        for(Node n:roots)node(g,clip,n,n.id==expanded);
    }
}
