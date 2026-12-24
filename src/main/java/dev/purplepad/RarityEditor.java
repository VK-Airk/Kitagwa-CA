package dev.purplepad;

import com.nucleus.NucleusConfig.ItemBackground;
import com.nucleus.NucleusConfig.RarityShape;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Per-item and tier overrides are drafts until Apply. Global options take effect immediately. */
final class RarityEditor extends StudySettings {
    private static final Identifier DIAMOND=Identifier.withDefaultNamespace("textures/item/diamond.png");
    private static final Pattern ITEM_ID=Pattern.compile("[A-Z0-9_][A-Z0-9_:.\\-]*|[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final RarityShape[] SHAPES=RarityShape.values();
    private static final String[] TIERS=Arrays.stream(RarityBackground.TIERS).map(t->t.label).toArray(String[]::new);
    private RarityBackground.Tier tier=RarityBackground.Tier.LEGENDARY;
    private String key="",hex="",notice="";
    private RarityShape itemShape;
    private int previewColor,lastTab=-1;

    RarityEditor(BrowseDetail window){super(window,"Item rarity backgrounds");}
    private ItemStack held(){return minecraft.player==null?ItemStack.EMPTY:minecraft.player.getMainHandItem();}
    private void load(){
        var rule=tab==2?cfg.rarityItems.get(key):null;
        itemShape=rule==null?null:rule.shape();
        previewColor=rule==null?RarityBackground.color(tier):rule.color();
        hex=String.format(Locale.ROOT,"#%06X",previewColor&0xffffff);
        notice="";
    }
    private void save(boolean reset){
        if(tab==2 && !ITEM_ID.matcher(key).matches())notice="Enter a valid item ID.";
        else if(!reset && CombatRules.hex(hex)<0)notice="Enter six hex digits.";
        else{
            if(tab==2){
                if(reset)cfg.rarityItems.remove(key);
                else cfg.rarityItems.put(key,new ItemBackground(previewColor,itemShape));
            }else{
                if(reset)cfg.rarityColors.remove(tier.name());
                else cfg.rarityColors.put(tier.name(),previewColor);
            }
            cfg.save();load();notice=reset?"Default restored.":"Saved.";
        }
        rebuildWidgets();
    }
    @Override void page(){
        rowRight=(int)(width*.62);
        tabs("Visibility","Tier colors","Per-item styles");
        if(lastTab!=tab){
            lastTab=tab;
            if(tab==2 && key.isEmpty())key=RarityBackground.itemKey(held());
            load();
        }
        if(tab==0){
            toggle("Rarity backgrounds","Color slots using the item's rarity.",cfg.rarityBackgrounds,v->cfg.rarityBackgrounds=v);
            toggle("Storage slots","Show backgrounds in storage and containers.",cfg.rarityStorage,v->cfg.rarityStorage=v);
            toggle("Hotbar slots","Show backgrounds on the hotbar.",cfg.rarityHotbar,v->cfg.rarityHotbar=v);
            slider("Opacity","Applies to all items.",0,100,cfg.rarityOpacity,"%",v->cfg.rarityOpacity=v);
            selectEnum("Default shape","Used unless an item overrides it.",cfg.backgroundShape(),SHAPES,v->cfg.rarityShape=v);
            return;
        }else if(tab==1){
            select("Palette","Custom colors take priority.",cfg.rarityLegacy?"Legacy":"Skyblocker",new String[]{"Skyblocker","Legacy"},
                i->{cfg.rarityLegacy=i==1;load();});
            select("Rarity tier","Choose a tier to customize.",tier.label,TIERS,i->{tier=RarityBackground.TIERS[i];load();});
        }else{
            int y=row("Item ID","SkyBlock or Minecraft ID.",186);
            var field=input("Item ID",key,rowRight-181,y,181,128);
            int actions=row("Choose item","Use your hand or a saved rule.",175);
            control("Use held item","Held item",rowRight-170,actions+6,82,false,()->{
                String heldId=RarityBackground.itemKey(held());
                if(heldId.isEmpty())notice="Hold an item first.";
                else {key=heldId;load();rebuildWidgets();}
            });
            control("Saved items","Saved ("+cfg.rarityItems.size()+")",rowRight-84,actions+6,84,false,()->{
                var ids=cfg.rarityItems.keySet().stream().sorted().toList();
                if(ids.isEmpty()){notice="No saved rules.";return;}
                key=ids.get((ids.indexOf(key)+1)%ids.size());load();rebuildWidgets();
            });
            int shapeY=row("Item shape","Only overrides this item.",103);
            button("Item shape",rowRight-100,shapeY+6,100,20,()->{
                itemShape=itemShape==null?SHAPES[0]:itemShape.ordinal()+1<SHAPES.length?SHAPES[itemShape.ordinal()+1]:null;
                notice="";
            },(g,x,t,hot)->{
                KcaTheme.controlSurface(g,x,t,100,20,hot,true,PINK);
                MenuType.center(g,itemShape==null?"Default":itemShape.name(),x+50,t+5,9.5f,TYPE);
            });
            var color=colorInput();
            field.setResponder(s->{key=RarityBackground.canonicalKey(s);load();color.setValue(hex);});
        }
        if(tab==1)colorInput();
        int y=row("Save changes","Apply the preview or reset.",168);
        control("Apply","Apply",rowRight-164,y+6,78,false,()->save(false));
        control("Reset",tab==2?"Remove":"Reset",rowRight-81,y+6,81,false,()->save(true));
    }
    private com.nucleus.client.NucleusUi.NEditBox colorInput(){
        int y=row("Background color","Enter #RRGGBB to preview.",104);
        var color=input("Background color",hex,rowRight-100,y,100,7);
        color.setResponder(s->{
            hex=s;int rgb=CombatRules.hex(s);
            if(rgb>=0)previewColor=rgb;
            color.setTextColor(rgb>=0?TYPE:0xffff7070);notice="";
        });
        return color;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        if(showingChoices())return;
        int left=rowRight+16,w=width-left-19,mid=left+w/2,top=60,h=Math.clamp(height-top-12,108,176);
        KcaMenu.round(g,left,top,w,h,3,LINE);KcaMenu.round(g,left+1,top+1,w-2,h-2,2,PAPER);
        MenuType.center(g,"Slot preview",mid,top+11,11,TYPE);
        int size=Math.min(56,h-62),x=mid-size/2,y=top+(h-size)/2-2;
        g.fill(x-2,y-2,x+size+2,y+size+2,0xff201925);
        g.fill(x,y,x+size,y+size,0xff59525a);
        RarityBackground.swatch(g,x,y,size,itemShape==null?cfg.backgroundShape():itemShape,previewColor);
        var stack=held();
        if(!stack.isEmpty() && (tab!=2 || RarityBackground.itemKey(stack).equals(key))){
            var pose=g.pose();pose.pushMatrix();pose.translate(x,y);pose.scale(size/16f,size/16f);
            g.item(stack,0,0);pose.popMatrix();
        }else g.blit(DIAMOND,x,y,x+size,y+size,0,1,0,1);
        MenuType.center(g,notice.isEmpty()?(tab==2?"Per-item override":tier.label):notice,mid,top+h-22,9,PINK);
    }
}
