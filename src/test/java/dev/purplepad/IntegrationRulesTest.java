package dev.purplepad;

import java.util.List;
import java.util.Locale;
import static dev.purplepad.ChestRules.*;

public final class IntegrationRulesTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    private static void messageEditor(){
        var rag=new MessageDraft(CombatRules.RAG_DEFAULT,true,"strength","time");
        check(rag.text().equals("Ragnarock +[Strength] Strength ([Time])"),"readable values");
        check(rag.template().equals(CombatRules.RAG_DEFAULT),"formatting round trip");
        int at=rag.text().indexOf("[Strength]");
        rag.paint(at+1,at+4,'b');
        check(rag.template().contains("&b&l{strength}&c&l Strength"),"token stays whole and bold");
        rag.paint(at,at+10,'l');
        check(rag.template().contains("&b{strength}"),"bold off");
        var party=new MessageDraft("A&B at {coords} with {player}",false,"coords","player");
        check(party.template().equals("A&B at {coords} with {player}"),"plain party text");
        var d=new MessageDraft("Rag",true,"time");
        d.paint(3,3,'e');d.edit("Rag [Time]",10);
        check(d.template().equals("Rag&e {time}"),"typing in selected color");
        d.paint(0,3,'d');d.edit("Go [Time]",2);
        check(d.template().equals("&dGo&e {time}"),"replace selection");
        d.paint(0,d.text().length(),'r');
        check(d.template().equals("Go {time}"),"remove formatting");
        d.edit("",0);
        check(d.template().isEmpty(),"clear text");
        check(SecretMessage.format("&b{name} &a{secrets} &e{rooms}","Alex",2,3,"9",1,false,'4','5')
            .equals("§bAlex §a9 §e2-5"),"colored report");
        System.out.println("PASS: visual message editor, old templates, dynamic values and party text");
    }
    private static void ragCast() {
        for(int size:new int[]{21,45,50}){
            int previous=0;
            for(int tick=0;tick<=CombatRules.DURATION;tick++){
                int filled=CombatRules.fillPixels(tick,size);
                check(filled>=previous && filled<=size && (tick==0)==(filled==0),"remaining strength fill");
                previous=filled;
            }
            check(previous==size && CombatRules.fillPixels(100,size)==(size+1)/2,"full and half strength");
        }
        var state=new RagCast();
        check(CombatRules.ragMessage("",988).equals("§fRagnarock §c§l+988 Strength §7(§e10s§7)"),"colored default");
        check(CombatRules.ragMessage("   ",0).contains("Strength active"),"unknown bonus");
        check(CombatRules.ragMessage("&bRag &a+{strength} &7{time}",988).equals("§bRag §a+988 §710s"),"custom template");
        check(CombatRules.ragMessage("Rag & roll {strength}",0).equals("Rag & roll ?"),"plain ampersand and missing bonus");
        check(RagCast.parse("§6§lCASTING IN §a3s")==RagCast.Signal.CHARGING,"cast countdown");
        check(RagCast.parse("§lCASTING §7IN 2")==RagCast.Signal.CHARGING,"styled countdown");
        check(RagCast.parse("§d§lCASTING 9s")==RagCast.Signal.ACTIVE,"cast completion");
        check(RagCast.parse("§c§lCANCELLED")==RagCast.Signal.CANCELLED,"cancellation");
        check(RagCast.parse("BROADCASTING")==RagCast.Signal.NONE,"ignore unrelated text");
        check(state.start(0,988,false) && state.chargeTicks(0)==60,"local click");
        check(!state.start(500,0,false) && state.chargeTicks(500)==50,"ignore repeated clicks");
        check(!state.confirm(3000,true,false) && state.expired(5000),"click alone never grants strength");
        state.reset();
        check(state.start(100,988,false) && state.start(200,0,true),"server charging");
        check(!state.confirm(500,true,false),"ignore early changed pitch");
        check(state.confirm(3100,true,false) && state.gain()==988,"late sound during confirmed channel");
        check(!state.confirm(3150,true,true) && !state.start(3500,988,true),"duplicate packets");
        state.reset();
        check(!state.confirm(0,false,true),"unrelated cast");
        state.start(0,988,true);
        check(state.confirm(3000,false,true),"release just after swapping away");
        state.reset();
        state.start(0,988,true);
        state.cancel(2950);
        check(!state.confirm(3000,true,true) && !state.pending(),"cancel beats late release");
        check(state.start(20000,988,true) && state.confirm(23000,true,true),"next cast after cancellation");
        System.out.println("PASS: Ragnarock channel, completion, duplicate cues, cancellation and timeouts");
    }

    private static void command(String input, String alias) {
        var parsed = PartyChat.parse(input, "Party >,.pc", "!,!!,?");
        check(alias == null ? parsed == null : parsed != null && parsed.alias().equals(alias)
            && parsed.sender().equals("Name_1"), input);
    }
    private static void timerStyles() throws java.io.IOException {
        var path = java.nio.file.Files.createTempFile("kca-timer-", ".json");
        try {
            java.nio.file.Files.writeString(path,"{\"simpleMode\":false,\"madoBackdrop\":true}");
            var timer = TimerConfig.load(path);
            check(timer.style()==HudStyle.KCA,"legacy timer style");
            for (var style : HudStyle.values()) {
                timer.setStyle(style);
                timer.save(path);
                check(TimerConfig.load(path).style()==style,"persist timer style "+style);
            }
        } finally {
            java.nio.file.Files.deleteIfExists(path);
        }
    }

    private static boolean responds(String input,String self){
        var request=PartyChat.parse("Party > [MVP+] Rish_21: "+input,"Party >","!");
        return request!=null && request.accepts(PartyCatalog.aliases.get(request.alias()),self);
    }

    private static void partyGuides(){
        for(var item:PartyCatalog.aliases.entrySet()){
            var request=PartyChat.parse("Party > [MVP+] Rish_21: !"+item.getKey()+" HeLp","Party >","!");
            check(request.guide() && request.accepts(item.getValue(),"Airk"),"help for "+item.getKey());
        }
        check(responds("!pb","Airk") && responds("!pb","Rish_21"),"both clients can share their PB");
        for(String alias:List.of("!pb","!cnpb")){
            check(!responds(alias+" Rish_21","Airk") && responds(alias+" RISH_21","Rish_21"),"only addressed client responds");
            check(!responds(alias+" squid Airk","Airk"),"unrelated creature command");
        }
        for(String bad:List.of("!kick","!pt","!invite","!tpb","!tpb f8","!ptme someone","!kpt other","!reinv Alex",
                "!help pb","!warp now","!since","!promote bad!","!kick Alex help"))
            check(!responds(bad,"Airk"),"no action or guide for "+bad);
        for(String ok:List.of("!help 2","!kick Al","!ptme","!tpb M7","!promote","!reinv","!boop Alex","!dt need a break"))
            check(responds(ok,"Airk"),"valid command "+ok);
        System.out.println("PASS: two-client PB routing, explicit party guides and silent malformed requests");
    }

    private static void routesAndDyes() {
        var learner = new com.nucleus.client.RouteLearner();
        var ids = java.util.List.of("amethyst","jade","amber","sapphire","topaz");
        check(learner.observe("jade crystal",10)==null,"unpaired pickup");
        for (int i=0; i<ids.size(); i++) {
            String header="   ✦ crystal found ("+(i+1)+"/5)";
            learner.observe(header,10000*i);
            check(learner.observe("party > rick: jade crystal",10000*i+1)==null,"party spoof");
            check(learner.observe("you placed the jade crystal!",10000*i+2)==null,"placement");
            check(learner.observe("   "+ids.get(i)+" crystal  ",10000*i+3).equals(ids.get(i)),"pickup");
            learner.observe(header,10000*i+4);
            check(learner.observe(ids.get(i)+" crystal",10000*i+5)==null,"echo");
            if(i<4)check(learner.result()==null,"incomplete");
        }
        var route=learner.result();
        check(route.equals(java.util.List.of("amethyst","tool","jade","yolkar","amber","sapphire","topaz")),"trade fallback");
        var records=new com.nucleus.LobbyRecords();
        records.route(route,1010,10000);
        records.identify("m1",1010,10000);
        records.leave();
        records.identify("m2",1110,15000);
        check(records.route()==null,"other server order");
        records.leave();
        records.identify("m1",1210,20000);
        check(records.route().equals(route),"restored order");
        records.leave();
        records.identify("m1",3,25000);
        check(records.route()==null,"reset lobby order");
        learner.restart();
        learner.observe("crystal found (1/5)",0);
        check(learner.observe("amber crystal",2100)==null,"expired header");
        learner.observe("crystal found (2/5)",3100);
        check(learner.observe("jade crystal",3101)==null,"partial run");
        check("yolkar".equals(learner.observe("[npc] yolkar: well done!",4000)),"egg split");
        String[] names={"diamond","gold","lapis","emerald"};
        String[] tools={"diamond axe","golden hammer","lapis sword","emerald hammer"};
        for(int i=0;i<4;i++){
            String npc="[npc] keeper of "+names[i]+": ";
            String line=npc+"excellent! you have returned the scavenged "+tools[i]+" to its rightful place!";
            check(learner.observe("party > alex: "+line,4010)==null,"spoof");
            check(java.util.Objects.equals(learner.observe(line,4020),i==3?"tool":null),"tool "+i);
            check(learner.observe(line,4030)==null,"repeat");
            var k=com.nucleus.client.HollowsTrades.missing(npc+"talk to me when you have found a scavenged "+tools[i]+"!");
            check(k!=null && k.tool.equalsIgnoreCase("scavenged "+tools[i]),"tool name");
            check(com.nucleus.client.HollowsTrades.missing(npc+"take this metal detector to scavenge the ground for lost items!")==k,"detector");
            check(com.nucleus.client.HollowsTrades.missing(line)==null,"successful trade");
        }
        String done="[npc] keeper of gold: you found all of the items! behold... the jade crystal!";
        check(learner.observe(done,4050)==null,"fourth tool confirmed once");
        learner.restart();
        check("tool".equals(learner.observe(done,4060)),"final confirmation after partial run");
        check(com.nucleus.client.HollowsTrades.egg("[npc] king yolkar: i'm covering you in my foul stench as we speak."),"stench");
        check(!com.nucleus.client.HollowsTrades.egg("[npc] king yolkar: bring me a goblin egg of any type!"),"request");
        check(com.nucleus.client.HollowsTrades.missing("party > alex: [npc] keeper of gold: take this metal detector")==null,"fake keeper");
        check(com.nucleus.client.HollowsNotices.format("","&a{keeper} {tool} {player} {coords}",
            com.nucleus.client.HollowsTrades.Keeper.GOLD,"Alex","1 2 3").equals("§aGold Scavenged Golden Hammer Alex 1 2 3"),"colored notice");
        String[] results = {
            "Midnight|Cyclamen|Celadon",
            "Copper|Emerald|Frostbitten",
            "Aquamarine|Celeste|Matcha",
            "Wild Strawberry|Pelt|Archfiend",
            "Nadeshiko|Celeste|Bone",
            "Pearlescent|Dung|Carmine",
            "Celadon|Flame|Secret",
            "Archfiend|Jade|Periwinkle",
            "Dark Purple|Bone|Celadon",
            "Fossil|Jade|Frostbitten",
            "Mango|Dark Purple|Mythological",
            "Jade|Fossil|Frostbitten"
        };
        for(int i=0;i<results.length;i++) {
            var d=Vincent.predict(533+i);
            check((d.first()+"|"+d.second()+"|"+d.triple()).equals(results[i]),"dyes year "+(533+i));
        }
        long boundary=java.time.Instant.parse("2026-11-29T17:55:00Z").toEpochMilli();
        check(Vincent.year(boundary-1)==528 && Vincent.year(boundary)==529,"year boundary");
        System.out.println("PASS: pickup pairing, trade placement, lobby isolation, Vincent years 533-544 and year rollover");
    }

    private static void lobbyRecords() {
        var records = new com.nucleus.LobbyRecords();
        var ids = java.util.List.of("jade","place");
        var splits = java.util.List.of(40000L,90000L);
        records.identify("m1",100000,10000);
        check(records.finish(90000,ids,splits,102000,110000),"initial lobby best");
        check(!records.finish(92000,ids,splits,104000,210000),"slower time");
        check(!records.finish(90000,ids,splits,106000,310000),"tie");
        records.leave();
        records.identify("m2",106000,310000);
        check(records.time()==-1,"other server");
        check(records.finish(75000,ids,java.util.List.of(30000L,75000L),107500,385000),"other lobby record");
        records.leave();
        records.identify("m1",108000,410000);
        check(records.time()==90000 && records.current().splits().get("jade")==40000L,"revisit with splits");
        check(records.finish(84000,ids,java.util.List.of(31000L,84000L),109680,494000),"improved time");
        records.leave();
        records.identify("m1",200,500000);
        check(records.time()==-1,"reused server after world reset");
        records.leave();
        records.finish(90000,ids,splits,111000,560000);
        records.identify("m2",111100,565000);
        check(records.time()==75000,"late lobby identification keeps fastest");
        System.out.println("PASS: lobby records, splits, rejoin, reset and late identification");
    }
    public static void main(String[] args) throws java.io.IOException {
        com.nucleus.client.BriefcaseBoardTest.run();
        lobbyRecords();
        routesAndDyes();
        check(CombatRules.bonus("§7Strength: §c+1,234.5 §8(+20)") == 1851,"Ragnarock formatted bonus");
        check(CombatRules.bonus("Damage: +300")==0,"Ragnarock ignores unrelated stats");
        check(CombatRules.completion("entity.wolf.death",1.4920635f) && CombatRules.completion("entity.wolf_grumpy.death",1.5f),"completed cast");
        check(!CombatRules.completion("entity.wolf.death",1f) && !CombatRules.completion("entity.wolf.bark",1.4920635f),"unrelated sounds");
        check(CombatRules.seconds(200).equals("10.0") && CombatRules.seconds(1).equals("0.1"),"buff countdown");
        check(CombatRules.radius(true,true,false)==3.5f && CombatRules.radius(true,true,true)==4f,"full stacks");
        check(CombatRules.radius(false,true,true)==3f && CombatRules.radius(true,false,false)==3f,"manual and unarmored reach");
        check(CombatRules.hex("#00cFe0")==0x00cfe0 && CombatRules.hex("000000")==0 && CombatRules.hex("FFFFFF")==0xffffff,"custom colors");
        check(CombatRules.hex("#123")==-1 && CombatRules.hex("#FFZZFF")==-1,"invalid colors");
        com.nucleus.client.TerrorStacks.onActionBar("§c1,200/1,200❤  §6§l10⁑");
        check(!com.nucleus.client.TerrorStacks.fullDominus(),"Terror is not Dominus");
        com.nucleus.client.TerrorStacks.onActionBar("§c1,200/1,200❤  §6§l10ᝐ");
        check(com.nucleus.client.TerrorStacks.fullDominus(),"full Dominus");
        com.nucleus.client.TerrorStacks.onActionBar("9ᝐ");
        check(!com.nucleus.client.TerrorStacks.fullDominus(),"drops below ten");
        com.nucleus.client.TerrorStacks.onActionBar("10ᝐ");
        com.nucleus.client.TerrorStacks.onActionBar("1,200/1,200❤");
        check(!com.nucleus.client.TerrorStacks.fullDominus(),"no stacks");
        com.nucleus.client.TerrorStacks.onActionBar("110ᝐ");
        check(!com.nucleus.client.TerrorStacks.fullDominus(),"reject suffix matches");
        com.nucleus.client.TerrorStacks.onActionBar("4⁑  10\u00a0ᝐ");
        com.nucleus.client.TerrorStacks.onActionBar("Ability activated");
        check(com.nucleus.client.TerrorStacks.fullDominus(),"keep full stacks through unrelated notices");
        com.nucleus.client.TerrorStacks.reset();
        check(!com.nucleus.client.TerrorStacks.fullDominus(),"reset between worlds");
        check(CombatRules.crimson("CRIMSON_BOOTS") && CombatRules.crimson("INFERNAL_CRIMSON_LEGGINGS") && !CombatRules.crimson("CRIMSON_ESSENCE"),"Crimson tiers");
        messageEditor();
        ragCast();
        timerStyles();
        var panel = new ChestPlacement();
        panel.place(480,270,160,96,30,20,-1,-1);
        check(!panel.begin(190,30) && !panel.begin(29,20),"click outside must reach inventory");
        check(panel.begin(50,30),"drag starts");
        panel.move(200,100,480,270);
        check(panel.x==180 && panel.y==90,"preserve pointer offset");
        panel.move(900,900,480,270);
        check(panel.x==316 && panel.y==170,"clamp right and bottom");
        int sx=panel.savedX(480),sy=panel.savedY(270);
        panel.dragging=false;
        panel.place(320,180,120,11,30,20,sx,sy);
        check(panel.x==196 && panel.y==165 && panel.begin(201,170),"Classic resize and drag");
        panel.move(-80,-100,320,180);
        check(panel.x==4 && panel.y==4,"clamp left and top");
        panel.dragging=false;
        panel.place(480,270,174,175,12,10,-1,-1);
        check(panel.begin(182,180) && panel.resizing,"resize corner");
        panel.move(200,220,480,270);
        check(panel.x==12 && panel.y==10,"resize keeps anchor");
        check(panel.resizedWidth(202,480,1)==194 && panel.resizedRows(218,270,42,19,1)==9,"grow");
        check(panel.resizedWidth(-200,480,1)==134 && panel.resizedRows(-200,270,42,19,1)==1,"minimum size");
        check(panel.resizedWidth(900,280,1)==264 && panel.resizedRows(900,270,42,19,1)==11,"window bounds");
        check(panel.resizedWidth(208,480,1.25f)==160 && panel.resizedRows(216,270,42,19,1.25f)==7,"scaled grip");
        check(net(10000,false,2000,true,2,300)==7500,"net after fees and extras");
        check(net(10000,false,-1,false,5,0)==9500,"ignored unknown cost");
        check(net(100,false,500,true,0,0)==-400,"preserve losses");
        check(Double.isNaN(net(10000,true,0,false,0,0)) && Double.isNaN(net(1,false,-1,true,0,0)),"incomplete net");
        check(startSlot("Ender Chest (1/9)")==9 && startSlot("Small Backpack (Slot #1)")==9
              && startSlot("Large Chest")==0,"separate storage controls from items");
        var index=SettingsSearch.INDEX;
        check(index.stream().anyMatch(h->h.page().equals("Gameplay") && h.label().equals("Chest value") && h.tab()==1),"chest search");
        check(index.stream().anyMatch(h->h.label().equals("Selling fee") && h.tab()==1),"profit search");
        check(index.stream().anyMatch(h->h.label().equals("Set all HUD styles") && h.page().equals("Appearance")),"style search");
        check(index.stream().anyMatch(h->h.label().equals("Bal arrival in party") && h.tab()==2),"party Bal search");
        for(String name:java.util.List.of("Bal spawning","Bal arrival","Missing tool","Egg accepted","Message editor"))
            check(index.stream().anyMatch(h->h.page().equals("HUD & alerts") && h.label().equals(name) && h.tab()==3),"local alert search "+name);
        check(index.stream().anyMatch(h->h.label().equals("Wrong pet") && h.tab()==1),"alerts search");
        check(index.stream().anyMatch(h->h.label().equals("Reward titles") && h.tab()==3 && h.effect()==3),"reward title search");
        check(index.stream().anyMatch(h->h.label().equals("SkyBlock pack priority") && h.keywords().contains("resource pack")),"pack search");
        check(index.stream().anyMatch(h->h.page().equals("Waypoints") && h.tab()==1 && h.label().equals("Import waypoints")),"custom waypoint search");
        check(index.stream().anyMatch(h->h.page().equals("Waypoints") && h.tab()==2 && h.label().equals("Outline width")),"waypoint display search");
        check(index.stream().anyMatch(h->h.page().equals("Map layers") && h.tab()==1 && h.label().equals("Pin color")),"landmark hex search");
        check(index.stream().anyMatch(h->h.page().equals("Secrets and rooms") && h.tab()==2 && h.label().equals("Rooms color")),"report palette search");
        check(index.stream().anyMatch(h->h.page().equals("Gameplay") && h.tab()==0 && h.label().equals("Minecraft controls")),"bindings search");
        System.out.println("PASS: overlay dragging, scaling, inventory boundaries and settings index");
        String sb = "server/00000023/242681e6-5e10-3cc8-8a64-451bdbf97e0b";
        var packs = List.of("vanilla","fabric","file/A","file/B","server/other",sb);
        var result = SkyBlockPacks.reorder(packs,s->s,p->true);
        check(result.equals(List.of("vanilla","fabric",sb,"file/A","file/B","server/other")), "pack order");
        check(SkyBlockPacks.reorder(result,s->s,p->true) == result, "stable pack order");
        check(SkyBlockPacks.reorder(packs,s->s,p->false) == packs, "disabled");
        var noLocal = List.of("vanilla",sb);
        check(SkyBlockPacks.reorder(noLocal,s->s,p->true) == noLocal, "base packs");
        var unrelated = List.of("file/A","server/00000023/other");
        check(SkyBlockPacks.reorder(unrelated,s->s,p->true) == unrelated, "other servers");
        for (String title:List.of("Chest","Large Chest","Ender Chest (2/9)","Jumbo Backpack (Slot #5)"))
            check(kind(title)==Kind.STORAGE, title);
        for (String tier:List.of("Wood","Gold","Diamond","Emerald","Obsidian","Bedrock"))
            check(kind(tier+" Chest")==Kind.REWARD, tier);
        for (String title:List.of("Chest Shop","Dungeon Reward Chest Menu","Storage","Bazaar","Chestplate"))
            check(kind(title)==Kind.OTHER, title);
        check(cost("1,250,000 Coins")==1250000 && cost("Free")==0 && cost("???")==-1,"unlock costs");
        check(coins(-500_000).equals("-500.00k") && coins(1500000).equals("1.50M"),"values");
        for (var e:PartyCatalog.aliases.entrySet()) {
            command("§9Party > §b[MVP++] Name_1: !"+e.getKey().toUpperCase(Locale.ROOT),e.getKey());
            check(PartyCatalog.aliases.get(e.getValue().key())==e.getValue(), "alias grouping");
        }
        if(KcaEdition.NUCLEUS && KcaEdition.DUNGEONS)partyGuides();
        command(".pc Name_1: !!all inv", "allinv");
        command("Party > Name_1: ?f 7","f7");
        command("Party > Name_1: !m 6","m6");
        command("Party > Name_1: !t 5","t5");
        command("Party > Name_1: !ptme","ptme");
        command("Guild > Name_1: !warp",null);
        command("Party > Name_1: talking about !kick",null);
        command("Party > Name_1: !warp\n!kick",null);
        command("Party > Name_1:\n!warp",null);
        command("Party > VeryLongInvalidUsername: !warp",null);
        command("Party > "+"★".repeat(300)+": !warp",null);
        command("Party > Name_1: !"+"x".repeat(520),null);
        System.out.println("PASS: pack priority, chest rules, "+PartyCatalog.aliases.size()+" aliases and chat boundaries");
    }
}
