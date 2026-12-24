package dev.purplepad;

import com.nucleus.NucleusConfig.MapIcon;
import com.nucleus.NucleusConfig.PinColor;
import com.nucleus.NucleusConfig.PlayerMarker;
import com.nucleus.client.HollowsMap;
import com.nucleus.client.HollowsMap.Place;
import com.nucleus.client.HollowsMap.Pin;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** The preview uses the HUD renderer and a fixed sample, never the player's discovered locations. */
final class MapSheet extends StudySettings {
    private static final Place[] PLACES=Place.values();
    private static final MapIcon[] ICONS=MapIcon.values();
    private static final PinColor[] COLORS=PinColor.values();
    private static final MapIcon[] PACKS={MapIcon.Letter,MapIcon.Expedition,MapIcon.GemRoute};
    private static final List<Pin> SAMPLE=List.of(
        pin(Place.JUNGLE_TEMPLE,15,34),pin(Place.MINES_OF_DIVAN,93,41),
        pin(Place.GOBLIN_QUEENS_DEN,17,81),pin(Place.LOST_PRECURSOR_CITY,107,84),
        pin(Place.KHAZAD_DUM,60,92),pin(Place.FAIRY_GROTTO,108,60),
        pin(Place.DRAGONS_LAIR,38,85),pin(Place.KING_YOLKAR,18,62),
        pin(Place.CORLEONE,74,29),pin(Place.ODAWA,38,28),
        pin(Place.KEY_GUARDIAN,32,48),pin(Place.XALX,81,59));
    private static final long MASK=HollowsMap.mask(SAMPLE);
    private static Pin pin(Place place,int x,int y){return new Pin(place,0,0,0,x,y);}
    private Place selected=Place.JUNGLE_TEMPLE;
    private int previewX,previewY;
    private float scale;

    MapSheet(BrowseDetail w){super(w,"Map layers");}
    private void pick(Place p){
        selected=p;tab=1;window.sheetScroll(0);rebuildWidgets();
    }
    private MapIcon style(Place p){return cfg.mapIcons.getOrDefault(p.name(),MapIcon.Letter);}
    private void setIcon(Place p,MapIcon icon){
        if(icon==MapIcon.Letter)cfg.mapIcons.remove(p.name());
        else cfg.mapIcons.put(p.name(),icon);
    }
    private void changed(){volumeDirty=true;rebuildWidgets();}
    private static void tile(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean active,boolean hot){
        KcaMenu.round(g,x,y+2,w,h,3,0x75100913);
        KcaMenu.round(g,x,y,w,h,3,active?PINK:hot?DIM:LINE);
        KcaMenu.round(g,x+1,y+1,w-2,h-2,2,active?0xff58384c:hot?0xff433043:PAPER);
    }
    @Override void page(){
        rowRight=Math.round(width*.61f);
        tabs("Display","Landmarks");
        int room=width-rowRight-40;
        scale=Math.min(room/(float)HollowsMap.SIZE,(height-82f)/(HollowsMap.SIZE+(cfg.mapLegend?6*HollowsMap.LEGEND_ROW:0)));
        previewX=rowRight+12+(room-Math.round(HollowsMap.SIZE*scale))/2;
        previewY=57;
        if(tab==0){
            toggle("Region names","Label the four areas of the Hollows.",cfg.mapRegions,v->cfg.mapRegions=v);
            toggle("Map legend","List known landmarks below the map.",cfg.mapLegend,v->cfg.mapLegend=v);
            toggle("Nucleus marker","Mark the center of the map.",cfg.mapNucleus,v->cfg.mapNucleus=v);
            toggle("Waypoint pins","Show temple and custom waypoints.",cfg.mapWaypoints,v->cfg.mapWaypoints=v);
            selectEnum("Player marker","Choose how your position is shown.",cfg.mapPlayerMarker,PlayerMarker.values(),v->cfg.mapPlayerMarker=v);
            slider("Marker size","Applies to map pins.",50,200,cfg.mapMarkerPercent,"%",v->cfg.mapMarkerPercent=v);
            var pack=style(PLACES[0]);
            boolean same=true;
            for(var p:PLACES)if(style(p)!=pack){same=false;break;}
            select("All landmarks","Replace every icon style. Colors stay.",same?pack.toString():"Mixed",
                new String[]{"Letters","Expedition","Gem Route"},i->{for(var p:PLACES)setIcon(p,PACKS[i]);});
            return;
        }
        landmarks();
    }
    private void landmarks(){
        int span=rowRight-19;
        for(int i=0;i<PLACES.length;i++){
            var p=PLACES[i];
            int col=i%3,x=19+span*col/3,y=63+i/3*25,w=19+span*(col+1)/3-x-3;
            boolean hidden=(cfg.hiddenMapPins&(1L<<p.ordinal()))!=0;
            button(p.label,x,y,w,21,()->pick(p),(g,l,t,hot)->{
                tile(g,l,t,w,20,selected==p,hot);
                HollowsMap.drawIcon(g,p,l+12,t+10,style(p));
                MenuType.draw(g,p.label,l+24,t+6,9,hidden?0xff988996:TYPE);
                if(hidden)g.fill(l+5,t+10,l+19,t+11,DIM);
            });
        }
        nextY=167;
        var current=selected;
        String key=current.name();
        long bit=1L<<current.ordinal();
        int state=(cfg.hiddenMapPins&bit)!=0?2:(cfg.highlightedMapPins&bit)!=0?1:0;
        String[] modes={"Visible","Highlighted","Hidden"};
        select("Landmark visibility",current.label+" on the map and legend.",modes[state],modes,i->{
            cfg.hiddenMapPins=(cfg.hiddenMapPins&~bit)|(i==2?bit:0);
            cfg.highlightedMapPins=(cfg.highlightedMapPins&~bit)|(i==1?bit:0);
        });
        int y=row("Icon",style(current).toString(),165);
        for(int i=0;i<ICONS.length;i++){
            var icon=ICONS[i];
            button(icon.toString(),rowRight-162+i*27,y+5,24,23,()->{setIcon(current,icon);changed();},(g,l,t,hot)->{
                tile(g,l,t,24,22,style(current)==icon,hot);
                HollowsMap.drawIcon(g,current,l+12,t+11,icon);
            });
        }
        y=row("Pin color","Hex for letters, shapes and icon borders.",115);
        var field=input("Pin hex",String.format(Locale.ROOT,"#%06X",cfg.mapColor(key,state==1)),rowRight-83,y,83,7);
        field.setResponder(s->{
            int rgb=CombatRules.hex(s);
            field.setTextColor(rgb<0?0xffff7070:TYPE);
            if(rgb>=0){cfg.mapPinColors.remove(key);cfg.mapPinRgb.put(key,rgb);volumeDirty=true;}
        });
        button("Select color code",rowRight-110,y+5,23,22,()->{
            setFocused(field);field.moveCursorToEnd(false);field.setHighlightPos(0);
        },(g,l,t,hot)->DiamondControl.marker(g,l+11,t+11,8,0xff000000|cfg.mapColor(key,state==1),1,true));
        int palette=span-20;
        for(int i=0;i<COLORS.length;i++){
            var color=COLORS[i];
            int x=19+i*palette/COLORS.length+(i==0?0:20),w=39+(i+1)*palette/COLORS.length-x-2;
            button(color.name(),x,nextY,w,18,()->{
                cfg.mapPinRgb.remove(key);
                if(color==PinColor.Auto)cfg.mapPinColors.remove(key);
                else cfg.mapPinColors.put(key,color);
                changed();
            },(g,l,t,hot)->{
                boolean on=!cfg.mapPinRgb.containsKey(key) && cfg.mapPinColors.getOrDefault(key,PinColor.Auto)==color;
                tile(g,l,t,w,18,on,hot);
                if(color==PinColor.Auto)MenuType.center(g,"Auto",l+w/2,t+4,9,TYPE);
                else KcaMenu.round(g,l+3,t+3,w-6,12,2,0xff000000|color.rgb);
            });
        }
        nextY+=24;
    }
    private Place hit(double x,double y){
        double px=(x-previewX)/scale,py=(y-previewY)/scale;
        if(px<0 || px>=HollowsMap.SIZE || py<0)return null;
        if(py>=HollowsMap.SIZE){
            if(!cfg.mapLegend)return null;
            int n=2*(int)((py-HollowsMap.SIZE)/HollowsMap.LEGEND_ROW)+(px>=HollowsMap.SIZE/2?1:0);
            for(var p:PLACES)if((cfg.hiddenMapPins&(1L<<p.ordinal()))==0 && n--==0)return p;
            return null;
        }
        double radius=Math.max(6,6*cfg.mapMarkerPercent/100.0);
        for(int i=SAMPLE.size()-1;i>=0;i--){
            var pin=SAMPLE.get(i);
            if((cfg.hiddenMapPins&(1L<<pin.place().ordinal()))==0 && Math.abs(px-pin.mapX())<=radius && Math.abs(py-pin.mapY())<=radius)return pin.place();
        }
        return null;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(!showingChoices() && e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){
            Place p=hit(e.x(),e.y());
            if(p!=null){pick(p);return true;}
        }
        return super.mouseClicked(e,twice);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        if(showingChoices())return;
        int w=Math.round(HollowsMap.SIZE*scale);
        Place hot=hit(mx,my);
        MenuType.center(g,hot==null?"Map preview":hot.label,previewX+w/2,34,11,hot==null?TYPE:PINK);
        int visible=Long.bitCount(MASK & ~cfg.hiddenMapPins);
        int h=w+(cfg.mapLegend?Math.round((visible+1)/2*HollowsMap.LEGEND_ROW*scale):0);
        KcaMenu.round(g,previewX-4,previewY-4,w+8,h+8,4,LINE);
        HollowsMap.drawEditor(g,previewX,previewY,scale,SAMPLE,MASK);
        MenuType.center(g,"Click a pin or legend entry",previewX+w/2,height-17,8,DIM);
    }
}
