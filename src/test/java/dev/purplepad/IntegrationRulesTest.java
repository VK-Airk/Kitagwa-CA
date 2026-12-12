package dev.purplepad;

import java.util.List;
import java.util.Locale;
import static dev.purplepad.ChestRules.*;

public final class IntegrationRulesTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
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

    public static void main(String[] args) throws java.io.IOException {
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
        check(index.stream().anyMatch(h->h.label().equals("Wrong pet") && h.tab()==1),"alerts search");
        check(index.stream().anyMatch(h->h.label().equals("Reward titles") && h.tab()==3 && h.effect()==3),"reward title search");
        check(index.stream().anyMatch(h->h.label().equals("SkyBlock pack priority") && h.keywords().contains("resource pack")),"pack search");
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
