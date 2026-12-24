package dev.purplepad;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Compact forecast. Build the six visible rows only when the page changes. */
final class DyeSheet extends StudySettings {
    private static final int COUNT=6, GOLD=0xffffce88;
    private int current=Vincent.year(System.currentTimeMillis()), start=current;
    private record Row(String year, String when, Vincent.Forecast forecast) {}
    private final Row[] forecast = new Row[COUNT];

    DyeSheet(BrowseDetail window) { super(window,"Dyes"); }

    private void show(int year) {
        start=Math.clamp(year,1,Integer.MAX_VALUE-COUNT);
        rebuildWidgets();
    }
    private void nav(String name,int left,int w,Runnable action){
        button(name,left,12,w,20,action,(g,x,y,hot)->{
            KcaTheme.controlSurface(g,x,y,w,20,hot,true,PINK);
            MenuType.center(g,name,x+w/2,y+5,9.5f,hot?PINK:TYPE);
        });
    }
    @Override void page(){
        rowRight=width-20;
        nextY=178;
        nav("‹ 6 years",rowRight-207,60,()->show(start-COUNT));
        nav("Current year",rowRight-141,75,()->show(current));
        nav("6 years ›",rowRight-60,60,()->show(start+COUNT));
        for(int i=0;i<COUNT;i++){
            int year=start+i;
            forecast[i]=new Row(Integer.toString(year),year==current?"Now":year==current+1?"Next":"",Vincent.predict(year));
        }
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        int now=Vincent.year(System.currentTimeMillis());
        if(now!=current){
            if(start==current)start=now;
            current=now;
            rebuildWidgets();
        }
        super.extractRenderState(g,mx,my,dt);
        int x=19,w=rowRight-x,a=x+w/5,b=x+w*47/100,c=x+w*74/100;
        int step=Math.clamp((height-78)/COUNT,18,30);
        MenuType.draw(g,"Vincent’s predicted dye boosts",x,37,9.5f,DIM);
        MenuType.draw(g,"SkyBlock year",x+6,55,9,DIM);
        MenuType.draw(g,"2× boost",a,55,9,PINK);
        MenuType.draw(g,"2× boost",b,55,9,PINK);
        MenuType.draw(g,"3× boost",c,55,9,GOLD);
        for(int i=0;i<COUNT;i++){
            var row=forecast[i];
            int y=69+i*step,top=y+(step-10)/2;
            if(!row.when.isEmpty())KcaMenu.round(g,x,y,w,step,3,i+start==current?0x655b364c:0x332f4a54);
            else g.fill(x,y,rowRight,y+1,LINE);
            MenuType.draw(g,row.year,x+6,top,10,TYPE);
            MenuType.draw(g,row.when,x+43,top,9,i+start==current?PINK:0xff91e2d8);
            MenuType.draw(g,row.forecast.first(),a,top,10,TYPE);
            MenuType.draw(g,row.forecast.second(),b,top,10,TYPE);
            MenuType.draw(g,row.forecast.triple(),c,top,10,GOLD);
        }
    }
}
