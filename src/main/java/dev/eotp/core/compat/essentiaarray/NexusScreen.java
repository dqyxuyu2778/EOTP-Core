package dev.eotp.core.compat.essentiaarray;

import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AEKey;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import java.util.*;

public final class NexusScreen extends AbstractContainerScreen<NexusMenu> {
    private static final int ROWS = 6;
    private static final int WHITE = 0xfff2f4f8, INK = 0xff192536;
    private EditBox search;
    private Button previous,next;
    private int page;
    private NexusMenu.Stock displayed;
    private String filter;
    private List<Row> rows = List.of();
    private record Row(ResourceLocation id, AEKey key, String name,long amount) {}
    public NexusScreen(NexusMenu menu,Inventory inventory,Component title) {
        super(menu,inventory,title);
        imageWidth=306;
        imageHeight=222;
    }
    private static Component label(String key,Object... args) {
        return Component.translatable("gui.eotp_core.arcane_nexus."+key,args);
    }
    private static String number(long n) { return String.format(Locale.ROOT,"%,d",n); }
    @Override protected void init() {
        super.init();
        String old = search == null ? "" : search.getValue();
        search = new EditBox(font,leftPos+213,topPos+77,82,14,label("search"));
        search.setHint(label("search"));
        search.setValue(old);
        search.setResponder(s -> page=0);
        addRenderableWidget(search);
        previous=addRenderableWidget(Button.builder(Component.literal("◀"),b -> page--)
                .bounds(leftPos+232,topPos+201,18,16).build());
        next=addRenderableWidget(Button.builder(Component.literal("▶"),b -> page++)
                .bounds(leftPos+279,topPos+201,18,16).build());
    }
    private void update() {
        String query=search.getValue().strip().toLowerCase(Locale.ROOT);
        if (displayed != menu.stock || !query.equals(filter)) {
            displayed=menu.stock;
            filter=query;
            var result=new ArrayList<Row>();
            displayed.cells().amounts().forEach((id,n) -> {
                var key=ArcaneResource.decode(id);
                String name=key==null ? id.toString() : key.getDisplayName().getString();
                if (name.toLowerCase(Locale.ROOT).contains(query) || id.toString().contains(query))
                    result.add(new Row(id,key,name,n));
            });
            result.sort(Comparator.comparingLong(Row::amount).reversed().thenComparing(Row::id));
            rows=result;
        }
        int last=Math.max(0,(rows.size()-1)/ROWS);
        page=Math.clamp(page,0,last);
        previous.active=page>0;
        next.active=page<last;
    }
    @Override protected void renderBg(GuiGraphics g,float tick,int mx,int my) {
        update();
        int x=leftPos,y=topPos;
        g.fill(x,y,x+306,y+222,0xff363944);
        g.fill(x+1,y+1,x+305,y+221,0xffeceef1);
        g.fill(x+3,y+3,x+304,y+220,0xffc8cbd1);
        g.renderItem(menu.tier.blocks.get(EssentiaArray.Part.CONTROLLER).get().asItem().getDefaultInstance(),x+9,y+6);
        g.drawString(font,title,x+30,y+10,INK,false);
        var status=label(displayed.online()?"online":"offline");
        int sx=x+296-font.width(status);
        g.fill(sx-8,y+12,sx-3,y+17,displayed.online()?0xff52c69a:0xff908c97);
        g.drawString(font,status,sx,y+10,INK,false);
        g.fill(x+9,y+28,x+297,y+73,0xff26303b);
        g.drawString(font,label("capacity"),x+15,y+34,WHITE,false);
        right(g,number(displayed.cells().usedBytes())+" / "+number(displayed.cells().bytes())+" B",x+290,y+34,WHITE);
        g.fill(x+15,y+49,x+291,y+53,0xff141820);
        double ratio = displayed.cells().bytes() == 0 ? 0 : (double)displayed.cells().usedBytes()/displayed.cells().bytes();
        int width=(int)(276*ratio);
        g.fill(x+15,y+49,x+15+width,y+53,menu.tier==EssentiaArray.Tier.I?0xff79c6d5:0xffbc97dd);
        g.drawString(font,label("types").getString()+"  "+number(displayed.cells().usedTypes())+" / "+number(displayed.cells().types()),x+15,y+58,WHITE,false);
        right(g,String.format(Locale.ROOT,"%.1f%%",100.0*ratio),x+290,y+58,WHITE);
        g.drawString(font,label("detail"),x+10,y+80,INK,false);
        g.fill(x+9,y+95,x+297,y+107,0xffa7aeb8);
        g.drawString(font,label("resource"),x+14,y+97,INK,false);
        right(g,label("amount").getString(),x+292,y+97,INK);
        for (int i=0;i<ROWS;i++) {
            int ry=y+107+i*15;
            g.fill(x+9,ry,x+297,ry+15,i%2==0?0xff303a43:0xff36404a);
            int index=page*ROWS+i;
            if (index>=rows.size()) continue;
            var row=rows.get(index);
            if(row.key()!=null) {
                g.pose().pushPose();
                g.pose().translate(x+14,ry,0);
                g.pose().scale(.875f,.875f,1);
                AEKeyRendering.drawInGui(minecraft,g,0,0,row.key());
                g.pose().popPose();
            }
            g.drawString(font,font.plainSubstrByWidth(row.name(),176),x+32,ry+3,WHITE,false);
            right(g,number(row.amount()),x+292,ry+3,WHITE);
        }
        if (rows.isEmpty()) g.drawCenteredString(font,label("empty"),x+153,y+145,WHITE);
        g.drawString(font,label("range",rows.isEmpty()?0:page*ROWS+1,Math.min((page+1)*ROWS,rows.size()),rows.size()),x+10,y+205,INK,false);
        g.drawCenteredString(font,(page+1)+"/"+Math.max(1,(rows.size()+5)/ROWS),x+265,y+205,INK);
    }
    private void right(GuiGraphics g,String value,int x,int y,int color) {
        g.drawString(font,value,x-font.width(value),y,color,false);
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y) {}
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if(search.isFocused() && key!=256 && (search.keyPressed(key,scan,mods) || minecraft.options.keyInventory.matches(key,scan))) return true;
        return super.keyPressed(key,scan,mods);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float tick) {
        super.render(g,mx,my,tick);
        int y=my-topPos-107;
        if(mx<leftPos+9 || mx>=leftPos+297 || y<0 || y>=15*ROWS) return;
        int i=page*ROWS+y/15;
        if(i<rows.size() && rows.get(i).key()!=null)
            g.renderComponentTooltip(font,AEKeyRendering.getTooltip(rows.get(i).key()),mx,my);
    }
}
