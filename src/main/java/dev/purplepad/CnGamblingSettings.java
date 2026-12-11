package dev.purplepad;

import com.mojang.blaze3d.platform.InputConstants;
import com.nucleus.NucleusConfig;
import com.nucleus.NucleusConfig.Game;
import com.nucleus.client.*;
import com.nucleus.client.JackpotAnimation.DropType;
import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Settings for the local animation played after a Crystal Nucleus drop. */
final class CnGamblingSettings extends StudySettings {
    private static final String[] EFFECTS={"Wheels","Vaults","Briefcase","Reward titles"};
    private static final String[] TITLES={"MAX LOSE","BIG WIN","SUPER WIN","MEGA WIN","EPIC WIN","LEGENDARY WIN","INSANE WIN","JADE DYE!"};
    private static final String[] TIERS={"Under 1M","1M+","2.5M+","10M+","50M+","250M+","1B+","Jade Dye"};
    private static final DropType[] DROPS=DropType.values();
    private DropType drop=DropType.DIVANS_ALLOY;
    private int effects;
    private boolean binding;
    private String testMessage="";

    CnGamblingSettings(BrowseDetail window){super(window,"CN Gambling");}

    @Override void page(){
        rowRight=width-22;
        tabs("Animation","Drop chances","Timing","Effects","Audio");
        control("Test animation","Test animation",rowRight-103,8,103,false,this::test);
        switch(tab){
            case 1 -> chances();
            case 2 -> timing();
            case 3 -> effects();
            case 4 -> audio();
            default -> animation();
        }
    }

    @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        if(!testMessage.isEmpty() && !showingChoices())MenuType.draw(g,testMessage,rowRight-210,30,8,0xffeda1c1);
    }

    private void test(){
        String reason=minecraft.level==null?"Join a world to test a reward.":!cfg.kcaEnabled?"Enable KCA to test a reward.":
            !cfg.showGameplayHud?"Enable Gameplay HUD to test a reward.":!cfg.jackpotEnabled?"Enable Gambling animation to test a reward.":null;
        if(reason!=null){testMessage=reason;return;}
        flushVolume();
        minecraft.gui.setScreen(null);
        JackpotAnimation.startPreview(cfg.jackpotPreview);
    }

    private void animation(){
        toggle("Gambling animation","Play a reveal after a Crystal Nucleus run.",cfg.jackpotEnabled,v->cfg.jackpotEnabled=v);
        Game[] games=Arrays.copyOf(NucleusConfig.PLAYABLE,NucleusConfig.PLAYABLE.length+1);
        games[games.length-1]=Game.Random;
        selectEnum("Animation choice","Choose the game that plays before the prize.",cfg.shuffleGames?Game.Random:cfg.selectedGame(),games,v->{
            cfg.shuffleGames=v==Game.Random;
            if(!cfg.shuffleGames)cfg.gambleGame=v;
        });
        if(cfg.shuffleGames){
            for(Game game:NucleusConfig.PLAYABLE){
                boolean enabled=!cfg.excludedGames.contains(game);
                if(enabled && cfg.excludedGames.size()==NucleusConfig.PLAYABLE.length-1){
                    row(game.toString(),"Last game in the rotation. Add another to remove it.",0);
                }else toggle(game.toString(),"Include in the random rotation.",enabled,on->{
                    if(on)cfg.excludedGames.remove(game);else cfg.excludedGames.add(game);
                });
            }
        }
        selectEnum("Finale","Auto uses the ending paired with the game.",cfg.selectedEnding(),NucleusConfig.Ending.values(),v->cfg.gambleEnding=v);
        selectEnum("Item reveal","How the prize is uncovered during the finale.",cfg.rewardReveal,NucleusConfig.Reveal.values(),v->cfg.rewardReveal=v);
        select("Reward display","Choose how the final item is drawn.",cfg.legacyRewardPopup?"3D model":"2D item",
            new String[]{"2D item","3D model"},i->cfg.legacyRewardPopup=i==1);
        if(cfg.legacyRewardPopup)action("Model rotation","Drag the model to set its final angle.","Preview 3D",()->minecraft.gui.setScreen(new RewardRotationScreen(window)));
        else toggle("Spin 2D item","Rotate the flat item during the reveal.",cfg.spin2dRewards,v->cfg.spin2dRewards=v);
        toggle("Near misses","Let the next prize briefly come into view.",cfg.nearMiss,v->cfg.nearMiss=v);
        select("Test drop","Sample used by Test animation.",JackpotAnimation.previewLabel(cfg.jackpotPreview),
            Arrays.stream(JackpotAnimation.PREVIEW_OPTIONS).map(JackpotAnimation::previewLabel).toArray(String[]::new),i->cfg.jackpotPreview=JackpotAnimation.PREVIEW_OPTIONS[i]);
    }

    private void chances(){
        toggle("Animate every bundle","Play one reveal for each bundle, including ordinary loot.",cfg.everyBundle,v->cfg.everyBundle=v);
        if(cfg.everyBundle || cfg.rewardReveal==NucleusConfig.Reveal.Uncover)
            row("Every bundle plays",cfg.everyBundle?"Per-drop chances resume when this option and Uncover are off.":"The Uncover reveal plays on every bundle.",0);
        select("Drop","Choose a reward to edit its animation settings.",drop.displayName,
            Arrays.stream(DROPS).map(d->d.displayName).toArray(String[]::new),i->drop=DROPS[i]);
        if(drop==DropType.BUNDLE)row("Ordinary bundle","Eligible when Animate every bundle or Uncover is on.",0);
        else odds(JackpotDetector.animationOdds(drop),v->JackpotDetector.setAnimationOdds(drop,v));
        var games=Game.values();
        String[] labels=new String[games.length+1];
        labels[0]="Use main choice";
        for(int i=0;i<games.length;i++)labels[i+1]=games[i].toString();
        Game override=cfg.dropGames.get(drop.name());
        select("Drop animation","Override the main animation for this reward.",override==null?labels[0]:override.toString(),labels,i->{
            if(i==0)cfg.dropGames.remove(drop.name());else cfg.dropGames.put(drop.name(),games[i-1]);
        });
    }

    private void odds(int value,IntConsumer setter){
        var box=field("Animation chance · 1 in N","1 plays every time this item drops. Enter a number up to 1,000,000.",Integer.toString(value),7);
        int[] accepted={value};
        box.setResponder(s->{
            if(s.isEmpty())return;
            try{
                int n=Integer.parseInt(s);
                if(n>=1 && n<=1_000_000){accepted[0]=n;setter.accept(n);volumeDirty=true;return;}
            }catch(NumberFormatException ignored){}
            box.setValue(Integer.toString(accepted[0]));
        });
    }

    private NucleusUi.NEditBox field(String label,String desc,String value,int limit){
        int y=row(label,desc,140);
        var box=new NucleusUi.NEditBox(font,rowRight-135,y+6,135,19,Component.literal(label));
        box.setMaxLength(limit);box.setValue(value);addRenderableWidget(box);return box;
    }

    private void slider(String label,String desc,int min,int max,int value,String unit,IntConsumer setter){
        int y=row(label,desc,150);
        addRenderableWidget(new IntSlider(rowRight-143,y+3,143,"",min,max,value,unit,v->{setter.accept(v);volumeDirty=true;}));
    }

    private void timing(){
        toggle("Opening sequence","Show the title before the game starts.",cfg.wheelOpening,v->cfg.wheelOpening=v);
        if(cfg.wheelOpening)slider("Opening speed","100% plays at normal speed.",50,200,cfg.jackpotSpeedEarlyPct,"%",v->cfg.jackpotSpeedEarlyPct=v);
        slider("Game speed","Playback speed of the main animation.",50,200,cfg.jackpotSpeedWheelPct,"%",v->cfg.jackpotSpeedWheelPct=v);
        slider("Final reveal speed","Playback speed of the celebration.",50,200,cfg.jackpotSpeedCelebPct,"%",v->cfg.jackpotSpeedCelebPct=v);
        slider("Crystal vault opening","Time for the crystal gate to open.",500,3500,cfg.crystalGateMs," ms",v->cfg.crystalGateMs=v);
        slider("Briefcase reel speed","Speed of the briefcase reels.",50,200,cfg.caseSpeed,"%",v->cfg.caseSpeed=v);
        action("Quick-spin key","Skip to the last second of a roll. Esc cancels rebinding.",
            binding?"Press a key":NucleusKeybinds.quickSpinBoundKeyLabel().getString(),()->{binding=true;rebuildWidgets();});
    }

    boolean captureKey(KeyEvent event){
        if(!binding || tab!=2){binding=false;return false;}
        if(event.key()!=InputConstants.KEY_ESCAPE && NucleusKeybinds.QUICK_SPIN!=null){
            NucleusKeybinds.QUICK_SPIN.setKey(InputConstants.getKey(event));KeyMapping.resetMapping();minecraft.options.save();
        }
        binding=false;rebuildWidgets();return true;
    }

    private void effects(){
        toggle("Reward banner","Display the win or loss title at the end.",cfg.revealBanner,v->cfg.revealBanner=v);
        toggle("Reveal flashes","Flash the screen and border during the finale.",cfg.revealFlashes,v->cfg.revealFlashes=v);
        slider("Confetti","Amount of confetti during the reveal.",0,100,cfg.confettiPercent,"%",v->cfg.confettiPercent=v);
        toggle("Hide bundle","Cover the Nucleus until the item is revealed.",cfg.hideBundle,v->cfg.hideBundle=v);
        select("Customize","Choose which effects to edit below.",EFFECTS[effects],EFFECTS,i->effects=i);
        switch(effects){
            case 0 -> {
                selectEnum("Prism colors","Palette for the Prism wheel.",cfg.wheelPalette,NucleusConfig.WheelPalette.values(),v->cfg.wheelPalette=v);
                selectEnum("Prism roll","Motion of the Prism wheel.",cfg.wheelRoll,NucleusConfig.WheelRoll.values(),v->cfg.wheelRoll=v);
                toggle("Original wheel arrow","Use the large orange pointer.",cfg.originalWheelPointer,v->cfg.originalWheelPointer=v);
                toggle("Gold pointer mount","Add a gold disc above the pointer.",cfg.wheelMount,v->cfg.wheelMount=v);
                toggle("Wheel near misses","Include wheels when Near misses is enabled.",cfg.wheelNearMiss,v->cfg.wheelNearMiss=v);
                toggle("Wheel sparkles","Light up rare reward slices.",cfg.wheelSparkles,v->cfg.wheelSparkles=v);
                slider("Landing zoom","Camera push at the end of the roll.",0,100,cfg.jackpotZoomPct,"%",v->cfg.jackpotZoomPct=v);
            }
            case 1 -> {
                toggle("Jade Dye crystal flight","Bring the five crystals together.",cfg.dyeConvergence,v->cfg.dyeConvergence=v);
                toggle("Jade Dye halo","Light the dye with jade rays.",cfg.dyeHalo,v->cfg.dyeHalo=v);
                toggle("Vault key loops","Loop keys on their way to the locks.",cfg.vaultKeyLoops,v->cfg.vaultKeyLoops=v);
                toggle("Vault light trails","Draw a ribbon behind flying keys.",cfg.vaultKeyTrails,v->cfg.vaultKeyTrails=v);
                toggle("Cool trial accents","Use blue amethyst for the vault trim.",cfg.coolTrialAccent,v->cfg.coolTrialAccent=v);
            }
            case 2 -> toggle("Briefcase near misses","Include the reels when Near misses is enabled.",cfg.briefcaseNearMiss,v->cfg.briefcaseNearMiss=v);
            case 3 -> {
                for(int i=0;i<TITLES.length;i++){
                    String key=TITLES[i], fallback=NucleusConfig.defaultTitle(key);
                    var box=field(TIERS[i],"Default: "+fallback,cfg.gambleTitles.getOrDefault(key,""),28);
                    box.setHint(Component.literal(fallback));
                    box.setResponder(s->{if(s.isBlank())cfg.gambleTitles.remove(key);else cfg.gambleTitles.put(key,s.strip());volumeDirty=true;});
                }
            }
        }
    }

    private void audio(){
        slider("Animation volume","Music and effects during the roll.",0,200,cfg.jackpotVolume,"%",v->cfg.jackpotVolume=v);
        slider("Final reveal volume","Fanfare volume relative to the roll.",0,100,cfg.finalRevealVolume,"%",v->cfg.finalRevealVolume=v);
        toggle("Vault lock sounds","Play key clicks and the vault shutter.",cfg.vaultLockSounds,v->cfg.vaultLockSounds=v);
        var packs=Arrays.stream(NucleusSoundPack.PACKS).filter(NucleusSoundPack::unlocked).toList();
        select("Sound pack","Wheel clicks and landing cues. Packs unlock through achievements.",NucleusSoundPack.current().name(),
            packs.stream().map(NucleusSoundPack.Pack::name).toArray(String[]::new),i->{
                var pack=packs.get(i);NucleusSoundPack.select(pack);NucleusSoundPack.preview(pack);
            });
        sound("Win sound",cfg.winWav,v->cfg.winWav=v);
        sound("Loss sound",cfg.lossWav,v->cfg.lossWav=v);
    }

    private void sound(String name,String path,Consumer<String> setter){
        boolean custom=path!=null && !path.isBlank();
        action(name,custom?new java.io.File(path).getName():"Default landing sound.","Choose file",()->{
            String selected=ObjectiveSounds.browseWav();
            if(selected!=null){setter.accept(selected);cfg.save();rebuildWidgets();}
        });
        if(custom)action("Restore "+name.toLowerCase(java.util.Locale.ROOT),"Use the built-in landing sound.","Restore",()->{setter.accept("");cfg.save();rebuildWidgets();});
    }
}
