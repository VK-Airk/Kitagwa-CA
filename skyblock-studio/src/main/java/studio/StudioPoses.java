package studio;

import java.util.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Zero-value scale modifiers are synchronized, persist with the actor and leave actual size alone. */
public final class StudioPoses {
    public interface State {
        Preset studio$getPose();
        void studio$setPose(Preset pose);
    }
    private static final String PREFIX="skyblockstudio:pose/";
    static final String[] GROUPS={"Classic","Social","Reactions","Combat","Movement","Props","Dance"};
    static final String[] CLASSIC={"Standing","Crouching","Sitting","Swimming","Sleeping","Fall flying","Dinnerbone"};
    private static final Map<String,Preset> PRESETS=new LinkedHashMap<>();
    private static final float RAD=(float)(Math.PI/180);
    public static final Preset DINNERBONE=new Preset("Dinnerbone",0,false,null,null,null,null,null,null);
    public record Angle(int x,int y,int z){
        Angle mirror(){return new Angle(x,-y,-z);}
        Quaternionf rotation(){return new Quaternionf().rotationZYX(z*RAD,y*RAD,x*RAD);}
    }
    public record Preset(String label,int group,boolean mirrored,Angle right,Angle left,Angle rightLeg,Angle leftLeg,Angle body,Angle head){
        String id(){return PREFIX+label.toLowerCase(Locale.ROOT).replace(' ','_')+(mirrored?"/mirror":"");}
        Preset mirror(){return PRESETS.get(mirrored?id().replace("/mirror",""):id()+"/mirror");}
        public void apply(HumanoidModel<?> model){
            if(group==0)return;
            // Rotate the torso around the waist. Shoulders and neck follow the same pivot.
            var rot=body.rotation();
            place(model.body,rot,0,0,0,new Angle(0,0,0));
            place(model.rightArm,rot,-5,2,0,right);
            place(model.leftArm,rot,5,2,0,left);
            place(model.head,rot,0,0,0,new Angle(head.x+Math.round(model.head.xRot/RAD),head.y+Math.round(model.head.yRot/RAD),head.z));
            leg(model.rightLeg,rightLeg);
            leg(model.leftLeg,leftLeg);
        }
        private static void leg(ModelPart part,Angle angle){
            part.xRot=angle.x*RAD;part.yRot=angle.y*RAD;part.zRot=angle.z*RAD;
        }
        private static void place(ModelPart part,Quaternionf base,float x,float y,float z,Angle angle){
            var pivot=base.transform(new Vector3f(x,y-12,z));
            part.x=pivot.x;part.y=pivot.y+12;part.z=pivot.z;
            var r=new Quaternionf(base).mul(angle.rotation()).getEulerAnglesZYX(new Vector3f());
            part.xRot=r.x;part.yRot=r.y;part.zRot=r.z;
        }
    }
    private static Angle a(int pitch,int roll){return new Angle(pitch,0,roll);}
    private static Angle a(int pitch,int turn,int roll){return new Angle(pitch,turn,roll);}
    private static final Angle N=a(0,0),R=a(0,4),L=a(0,-4);
    private static int group;
    private static void p(String name,Angle right,Angle left,Angle body,Angle head){
        p(name,right,left,N,N,body,head);
    }
    private static void p(String name,Angle right,Angle left,Angle rl,Angle ll,Angle body,Angle head){
        var pose=new Preset(name,group,false,right,left,rl,ll,body,head);
        var flip=new Preset(name,group,true,left.mirror(),right.mirror(),ll.mirror(),rl.mirror(),body.mirror(),head.mirror());
        PRESETS.put(pose.id(),pose);PRESETS.put(flip.id(),flip);
    }
    static {
        PRESETS.put(DINNERBONE.id(),DINNERBONE);
        group=1;
        p("Wave",a(-20,145),L,N,a(0,-8));
        p("High five",a(-139,13),L,a(3,0),a(-9,0));
        p("Handshake",a(-62,-13,0),L,a(7,0),a(3,0));
        p("Point ahead",a(-90,0),L,N,a(0,12,0));
        p("Point up",a(-170,19),L,N,a(-28,12,0));
        p("Point down",a(-32,18),L,a(8,0),a(27,0));
        p("Present",a(-25,73),a(-36,-8),N,a(0,28,0));
        p("Welcome",a(-48,58),a(-48,-58),a(-4,0),a(-6,0));
        p("Hug",a(-82,32,0),a(-82,-32,0),a(6,0),a(0,-7));
        p("Bow",a(40,5),a(40,-5),a(43,0),a(10,0));
        p("Salute",a(-127,-24,0),L,N,a(-4,7,0));
        p("Selfie",a(-116,14,0),a(-20,-135),N,a(-9,12,-10));
        group=2;
        p("Cheer",a(-10,148),a(-10,-148),a(-6,0),a(-13,0));
        p("Fist pump",a(-163,11),a(21,-16),a(-5,8),a(-14,0));
        p("Shrug",a(-45,82),a(-45,-82),N,a(0,16));
        p("Facepalm",a(-111,-23,0),L,a(8,0),a(24,0));
        p("Gasp",a(-106,-19,0),a(-106,19,0),a(-9,0),a(5,0));
        p("Panic",a(-18,164),a(-133,-24),a(-30,2),a(28,0),a(-7,-12),a(-10,25,-8));
        p("Defeat",a(-11,6),a(-11,-6),a(18,0),a(32,0));
        p("Laugh",a(-39,-25,0),a(-30,24,0),a(-16,0),a(-18,10));
        p("Confused",R,L,a(0,6),a(7,-22,-28));
        p("Side eye",a(12,7),L,a(0,-20,0),a(0,72,3));
        p("Stop",a(-91,8),a(-91,-8),a(-12,0),a(8,0));
        p("Look back",a(-24,9),a(30,-9),a(0,46,0),a(0,78,0));
        group=3;
        p("Punch",a(-92,0),a(-40,-22),a(25,8),a(-26,-6),a(12,-23,0),a(-9,22,0));
        p("Uppercut",a(-142,0),a(-21,-9),a(-19,4),a(20,-3),a(-12,14,0),a(-15,-12,0));
        p("Guard",a(-83,-15,0),a(-74,12,0),a(10,0),a(-2,0));
        p("Round kick",a(-17,65),a(15,-70),a(-12,87),N,a(0,-18),a(4,52,10));
        p("Front kick",a(28,26),a(-55,-16),a(-104,0),N,a(-12,0),a(10,0));
        p("Sword ready",a(-58,23),a(-21,-12),a(-15,5),a(15,-6),a(1,20,0),a(0,-18,0));
        p("Overhead",a(-166,-12,0),a(-85,20,0),a(16,0),a(-16,0),a(-10,-10,0),a(6,12,0));
        p("Slash",a(-70,-48,0),a(39,-24),a(-26,3),a(31,-4),a(16,-32,0),a(-9,29,0));
        p("Block",a(-68,21),a(-90,19,0),a(11,16,0),a(-7,-13,0));
        p("Bow aim",a(-92,-16,0),a(-93,38,0),a(0,22,0),a(0,-22,0));
        p("Lunge",a(-102,0),a(45,-44),a(-38,0),a(43,0),a(18,-14,0),a(-14,14,0));
        p("Dual wield",a(-68,42),a(-68,-42),a(0,14),a(0,-14),a(4,0),a(6,0));
        group=4;
        p("Walk",a(31,5),a(-31,-5),a(-32,0),a(32,0),a(4,8,0),a(-4,-8,0));
        p("Sprint",a(-63,12),a(64,-12),a(55,0),a(-62,0),a(20,-9,0),a(-15,9,0));
        p("Jump",a(-28,113),a(-24,-113),a(30,15),a(30,-15),a(-5,0),a(-8,0));
        p("Leap",a(-147,6),a(55,-13),a(40,0),a(-74,0),a(13,0),a(-11,0));
        p("Sneak",a(-48,12),a(27,-12),a(18,3),a(-20,-3),a(27,0),a(-23,-18,0));
        p("Balance",a(0,93),a(0,-86),N,a(43,-19),a(6,9),a(16,-9));
        p("Climb",a(-166,0),a(-79,0),a(17,0),a(-58,0),a(4,0),a(-36,0));
        p("Slide",a(18,45),a(30,-52),a(-70,5),a(-12,-4),a(-28,0),a(26,0));
        p("Stumble",a(-107,22),a(-80,-33),N,a(54,-12),a(34,8),a(-16,-8));
        p("Dive",a(-174,0),a(-174,0),a(53,3),a(53,-3),a(56,0),a(-39,0));
        p("Take off",a(-173,0),a(35,-6),N,a(32,-11),a(13,0),a(-49,0));
        p("Hover",a(15,23),a(15,-23),a(8,4),a(-40,-4),a(-6,0),a(11,0));
        group=5;
        p("Show item",a(-83,18),a(-18,-14),N,a(3,18,0));
        p("Inspect",a(-77,-16,0),L,a(3,0),a(27,11,0));
        p("Offer",a(-67,-14,0),a(-67,14,0),a(5,0),a(12,0));
        p("Trophy",a(-152,22),a(-21,-39),a(-9,0),a(-24,19,0));
        p("Carry",a(-86,6),a(-86,-6),a(-6,0),a(8,0));
        p("Read",a(-62,-19,0),a(-62,19,0),N,a(36,0));
        p("Drink",a(-102,-22,0),L,a(-6,0),a(-19,0));
        p("Mine",a(-139,9),a(-64,-8),a(-16,0),a(16,0),a(17,9,0),a(18,-8,0));
        p("Dig",a(-25,-9,0),a(-39,19,0),a(25,10,0),a(29,-12,0));
        p("Fish",a(-47,-8,0),a(-12,-9),a(-4,0),a(19,0));
        p("Cast spell",a(-117,24),a(-78,-24),a(0,20,0),a(-10,-20,0));
        p("Throw",a(121,19),a(-85,-14),a(23,0),a(-22,0),a(-4,27,0),a(0,-27,0));
        group=6;
        p("T pose",a(0,90),a(0,-90),N,N);
        p("Star",a(0,129),a(0,-129),a(0,28),a(0,-28),N,N);
        p("Dab",a(0,119),a(-106,49,0),a(0,-14),a(28,-31,0));
        p("Disco",a(-13,147),a(4,-37),N,a(0,-24),a(0,-9),a(-8,35,4));
        p("Robot",a(-91,0),a(48,0),a(-24,0),N,N,a(0,-29,0));
        p("Twist",a(-39,58),a(22,-54),a(0,13),a(0,-9),a(0,54,0),a(0,-37,0));
        p("Groove",a(-90,38),a(13,-65),a(-33,10),N,a(-6,16),a(6,-18));
        p("Floss",a(-25,-14),a(22,-39),a(0,12),a(0,-12),a(0,12),a(3,-13));
        p("Ballet",a(-6,165),a(0,-88),N,a(67,-19),a(18,0),a(-27,0));
        p("Rock out",a(-135,33),a(-136,-36),a(-21,8),a(12,-10),a(9,-10),a(19,8));
        p("Victory",a(0,136),a(0,-136),a(0,11),a(0,-11),a(-5,0),a(-20,0));
        p("Freeze",a(0,67),a(-116,-11),a(-66,24),N,a(-18,-16),a(14,22,8));
    }
    static List<Preset> group(int group){return PRESETS.values().stream().filter(p->p.group==group&&!p.mirrored).toList();}
    public static Preset read(LivingEntity entity){
        var scale=entity.getAttribute(Attributes.SCALE);
        if(scale!=null)for(var m:scale.getModifiers()){
            if(m.id().getNamespace().equals("skyblockstudio")){
                var p=PRESETS.get(m.id().toString());
                if(p!=null)return p;
            }
        }
        return null;
    }
    static void store(CompoundTag data,Preset pose){
        if(pose==null)return;
        var attrs=data.getListOrEmpty("attributes");
        var scale=attrs.isEmpty()?new CompoundTag():attrs.getCompoundOrEmpty(0);
        if(attrs.isEmpty()){
            scale.putString("id","minecraft:scale");scale.putDouble("base",1);
            attrs.add(scale);data.put("attributes",attrs);
        }
        var mod=new CompoundTag();mod.putString("id",pose.id());mod.putString("operation","add_value");mod.putDouble("amount",0);
        var mods=new ListTag();mods.add(mod);scale.put("modifiers",mods);
    }
    static void change(List<String> commands,String uuid,Preset old,Preset next){
        if(old==next)return;
        var prefix="attribute "+uuid+" minecraft:scale modifier ";
        if(old!=null)commands.add(prefix+"remove "+old.id());
        if(next!=null)commands.add(prefix+"add "+next.id()+" 0 add_value");
    }
}
