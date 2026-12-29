package dev.eotp.core.client.skilltree;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.*;
import static dev.eotp.core.client.skilltree.TreeChrome.*;

final class TreeOverview extends Screen {
    private final TreeTab tab;
    private EditBox search;
    private String selected="";
    private List<TreeData> entries=List.of();
    private int first,detailPage;
    TreeOverview(TreeTab tab) { super(TreeTab.text("title"));this.tab=tab; }
    @Override public boolean isPauseScreen(){return false;}
    @Override protected void init() {
        String query=search==null?"":search.getValue();
        search=new EditBox(font,width-96,BAR+4,88,14,TreeTab.text("search"));
        search.setHint(TreeTab.text("search"));search.setValue(query);
        search.setResponder(v->{first=0;detailPage=0;});
        addRenderableWidget(search);refresh();
    }
    private void refresh(){entries=minecraft.player==null?List.of():tab==TreeTab.SKILLS?SkillData.read():KnowledgeData.read();}
    private int refreshTicks;
    @Override public void tick(){if(++refreshTicks>=5){refreshTicks=0;refresh();}}
    private int split(){return width/2;}
    private int top(){return BAR+24;}
    private int columns(){return tab==TreeTab.SKILLS?Math.max(2,Math.min(4,(split()-10)/34)):Math.max(1,Math.min(2,(split()-10)/56));}
    private int cellHeight(){return tab==TreeTab.SKILLS?32:26;}
    private int capacity(){return Math.max(1,(height-top()-21)/cellHeight())*columns();}
    private int perPage(){return Math.max(1,(height-top()-83)/17);}
    private List<TreeData> filtered(){
        String q=search.getValue().strip().toLowerCase(Locale.ROOT);
        return entries.stream().filter(e->q.isEmpty()||e.name().getString().toLowerCase(Locale.ROOT).contains(q)||e.id().toLowerCase(Locale.ROOT).contains(q)).toList();
    }
    private TreeData current(List<TreeData> shown) {
        for(var e:shown)if(e.id().equals(selected))return e;
        return shown.isEmpty()?null:shown.getFirst();
    }
    private String trim(Component c,int max){return font.plainSubstrByWidth(c.getString(),Math.max(1,max));}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){
        g.fill(0,0,width,height,FACE);header(g,width,tab);
        g.drawString(font,tab.title(),7,BAR+7,WHITE,false);search.render(g,mx,my,delta);
        int sx=split(),y0=top(),cols=columns(),cw=(sx-10)/cols,ch=cellHeight(),cap=capacity();
        box(g,4,y0-1,sx-6,height-y0-3,SLOT,true);
        box(g,sx+2,y0-1,width-sx-6,height-y0-3,0xff383943,true);
        var shown=filtered();var d=current(shown);
        first=Mth.clamp(first,0,shown.isEmpty()?0:((shown.size()-1)/cap)*cap);
        for(int i=first;i<Math.min(shown.size(),first+cap);i++){
            var e=shown.get(i);int n=i-first,x=6+n%cols*cw,y=y0+1+n/cols*ch;
            box(g,x,y,cw,ch,e==d?0xff484956:SLOT,true);
            if(e==d)g.renderOutline(x+1,y+1,cw-2,ch-2,SELECT);
            e.icon().draw(g,x+3,y+3,15);
            g.drawString(font,String.valueOf(e.level()),x+cw-3-font.width(""+e.level()),y+3,TEXT,false);
            g.drawString(font,trim(e.name(),cw-5),x+3,y+ch-11,WHITE,false);
        }
        if(shown.isEmpty())g.drawString(font,TreeTab.text("empty"),8,y0+8,TEXT,false);
        if(shown.size()>cap)arrows(g,sx-8,first/cap,(shown.size()-1)/cap);
        if(d==null)return;
        int x=sx+9,right=width-10,y=y0+6;
        box(g,x,y,25,25,SLOT,true);d.icon().draw(g,x+3,y+3,19);
        g.drawString(font,trim(d.name(),right-x-30),x+30,y+1,WHITE,false);
        g.drawString(font,TreeTab.text("level",d.level()),x+30,y+13,TEXT,false);
        float fraction=d.required()>0?Mth.clamp(d.xp()/d.required(),0,1):0;
        y+=32;g.drawString(font,TreeTab.text("experience"),x,y,TEXT,false);
        String pct=Math.round(100*fraction)+"%";g.drawString(font,pct,right-font.width(pct),y,TEXT,false);
        g.fill(x,y+11,right,y+16,EDGE);g.fill(x+1,y+12,x+1+Math.round((right-x-2)*fraction),y+15,SELECT);
        y+=21;g.drawString(font,TreeTab.text(tab==TreeTab.SKILLS?"abilities":"exploration"),x,y,WHITE,false);
        if(!d.extra().getString().isEmpty())g.drawString(font,d.extra(),right-font.width(d.extra()),y,TEXT,false);
        y+=13;int count=perPage(),last=Math.max(0,(d.rows().size()-1)/count);
        detailPage=Math.min(detailPage,last);
        Component hover=null;
        for(int i=detailPage*count;i<Math.min(d.rows().size(),(detailPage+1)*count);i++,y+=17){
            var row=d.rows().get(i);int vw=font.width(row.value());
            g.fill(x,y,right,y+1,0xff51525c);
            g.drawString(font,trim(row.name(),right-x-vw-8),x,y+4,WHITE,false);
            g.drawString(font,row.value(),right-vw,y+4,row.action()==null?TEXT:0xffbcdfbd,false);
            if(mx>=x&&mx<right&&my>=y&&my<y+17)hover=row.tooltip();
        }
        if(last>0)arrows(g,right,detailPage,last);
        if(hover!=null)g.renderComponentTooltip(font,List.of(hover),mx,my);
    }
    private void arrows(GuiGraphics g,int right,int page,int last){
        int y=height-18;
        box(g,right-60,y,14,12,FACE,false);box(g,right-14,y,14,12,FACE,false);
        g.drawString(font,"<",right-56,y+2,page>0?WHITE:LIGHT,false);
        g.drawCenteredString(font,(page+1)+"/"+(last+1),right-30,y+2,TEXT);
        g.drawString(font,">",right-10,y+2,page<last?WHITE:LIGHT,false);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(headerClick(width,mx,my,button,tab))return true;
        if(button!=0||my<top())return super.mouseClicked(mx,my,button);
        setFocused(null);
        var shown=filtered();int sx=split(),cap=capacity();
        if(mx<sx){
            if(my>=height-18 && shown.size()>cap){
                if(mx>=sx-68&&mx<sx-54)first=Math.max(0,first-cap);
                if(mx>=sx-22&&mx<sx-8&&first+cap<shown.size())first+=cap;
                return true;
            }
            int cols=columns(),cw=(sx-10)/cols,ix=(int)mx-6,iy=(int)my-top()-1;
            if(ix>=0&&ix<cw*cols&&iy>=0){int offset=iy/cellHeight()*cols+ix/cw;
                if(offset<cap&&first+offset<shown.size()){selected=shown.get(first+offset).id();detailPage=0;return true;}}
        }else{
            var d=current(shown);if(d==null)return false;
            int right=width-10,count=perPage(),last=Math.max(0,(d.rows().size()-1)/count);
            if(my>=height-18&&last>0){
                if(mx>=right-60&&mx<right-46)detailPage=Math.max(0,detailPage-1);
                if(mx>=right-14&&mx<right)detailPage=Math.min(last,detailPage+1);
                return true;
            }
            int y=(int)my-(top()+72);
            if(y>=0&&mx>=sx+9&&mx<right&&y/17<count){
                int i=detailPage*count+y/17;
                if(i<d.rows().size()&&d.rows().get(i).action()!=null){d.rows().get(i).action().run();return true;}
            }
        }
        return false;
    }
}
