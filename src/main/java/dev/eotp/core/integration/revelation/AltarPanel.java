package dev.eotp.core.integration.revelation;

import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import static dev.eotp.core.integration.revelation.AltarUI.tr;

final class AltarPanel implements IGuiTexture {
    static final int W=176,H=229,JW=164,JH=114;
    // N, NE, E, SE, S, SW, W, NW. The same order as RevelationAltar.RING.
    static final int[] X={0,27,38,27,0,-27,-38,-27},Y={-38,-27,0,27,38,27,0,-27};
    static final int[] JX={0,28,40,28,0,-28,-40,-28}, JY={-40,-28,0,28,40,28,0,-28};
    static final int[][] SPREAD={{},{0},{0,4},{0,3,5},{0,2,4,6},{0,1,3,5,7},{0,1,3,4,5,7},{0,1,2,3,4,5,7},{0,1,2,3,4,5,6,7}};
    private final AltarUI view;
    private final Player player;
    AltarPanel(AltarUI view,Player player){this.view=view;this.player=player;}
    static ResourceLocation art(String key){return EOTPCore.id("textures/gui/ritual/"+key+".png");}
    static void blit(GuiGraphics g,String path,int x,int y,int w,int h){
        g.blit(art(path),x,y,0,0,w,h,w,h);
    }
    static void center(GuiGraphics g,Component text,int x,int y,int color,int width){
        var f=Minecraft.getInstance().font;
        int pixels=f.width(text);
        float s=Math.min(1f,width/(float)Math.max(1,pixels));
        g.pose().pushPose();
        g.pose().translate(x,y+(1-s)*4,0);
        g.pose().scale(s,s,1);
        g.drawString(f,text,-pixels/2,0,color,false);
        g.pose().popPose();
    }
    static void diamond(GuiGraphics g,int x,int y,int radius,int c){
        for(int n=-radius;n<=radius;n++){
            int d=radius-Math.abs(n);g.fill(x-d,y+n,x+d+1,y+n+1,c);
        }
    }
    static void tier(GuiGraphics g,int x,int y,int tier){
        var marks=art("marks");
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        for(int i=0;i<4;i++)
            g.blit(marks,x-3+i*8,y-3,(i<tier?i:4)*8,0,8,8,40,8);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }
    static int tint(AltarRecipe r){
        return switch(r.page()){
            case REVEAL -> 0xffcfb0ff;
            case CRAFT -> 0xff93dbff;
            case SUMMON -> 0xffffce8d;
        };
    }
    static void field(GuiGraphics g,AltarRecipe r,boolean jei,boolean moving){
        String key=jei?"page":"altar";
        int w=jei?JW:W,h=jei?JH:H;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        blit(g,key,0,0,w,h);
        if(r!=null&&OpeningSigil.index(r.sigil())>=0){
            double t=net.minecraft.Util.getMillis()/1000.0;
            float scale=(jei?102:96)/126f;
            g.pose().pushPose();
            g.pose().translate(jei?53:58,jei?57:75,0);
            g.pose().mulPose(Axis.ZP.rotationDegrees((float)(t*9%360)));
            g.pose().scale(scale,scale,1);
            float gain=(float)((moving?.91:jei?.75:.71)+.045*Math.sin(t*2.6));
            OpeningSigil.preview(g,r.sigil(),t,gain);
            g.pose().popPose();
        }
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        blit(g,key+"_slots",0,0,w,h);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }
    static String seconds(int ticks){
        return java.math.BigDecimal.valueOf(ticks*5L,2).stripTrailingZeros().toPlainString()+" s";
    }
    static ItemStack product(AltarRecipe r){
        return switch(r.page()){
            case SUMMON -> ItemStack.EMPTY;
            case REVEAL -> new ItemStack(AltarRecipe.item(ResourceLocation.fromNamespaceAndPath("kubejs",r.sigil()+"_ore")));
            case CRAFT -> new ItemStack(AltarRecipe.item(r.result()));
        };
    }
    static Component name(AltarRecipe r){
        return r.page()==RitualLogic.Page.SUMMON ? BuiltInRegistries.ENTITY_TYPE.get(r.result()).getDescription()
                :product(r).getHoverName();
    }
    static void result(GuiGraphics g,AltarRecipe r,int x,int y){
        if(r.page()==RitualLogic.Page.SUMMON){
            var icon=switch(r.sigil()){
                case "slider","valkyrie_queen","sun_spirit","eots" -> r.sigil();
                default -> "call";
            };
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            blit(g,icon,x-8,y-8,16,16);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }else g.renderItem(product(r),x-8,y-8);
    }
    @Override public void draw(GuiGraphics g,float mx,float my,float x,float y,float w,float h,float partial){
        g.pose().pushPose();
        try {
            g.pose().translate(x,y,0); g.pose().scale(w/W,h/H,1);
            paint(g,(mx-x)*W/w,(my-y)*H/h,partial);
        } finally {g.pose().popPose();}
    }
    private void paint(GuiGraphics g,float mx,float my,float partial){
        AltarRecipe r=view.recipe;
        boolean ready=view.status.equals("ready"),finished=view.status.equals("done");
        boolean active=view.status.equals("rays")||view.status.equals("active");
        int ink=0xffe6edf8,soft=0xffbdc3d8,minor=0xffbc9bf6,accent=0xff8ee6ff,mint=0xff88eccc;
        field(g,r,false,active);
        tier(g,11,10,view.tier);
        center(g,Component.translatable("block.kubejs.holystone_ritual_altar"),88,6,ink,94);
        g.drawString(Minecraft.getInstance().font,Component.translatable("container.inventory"),7,135,ink,false);
        Component head=r==null?tr("result"):tr("tab_"+r.page().ordinal());
        center(g,head,139,26,r==null?soft:tint(r),59);
        if(r!=null) {
            if(!view.hasResult() && !(finished && r.action().equals("item")))result(g,r,139,55);
            center(g,name(r),139,75,ink,59);
        }
        for(int i=0;i<8;i++){
            int a=58+X[i],b=75+Y[i];
            if((view.mask&(2<<i))==0){
                for(int q=-3;q<=3;q++){
                    g.fill(a+q,b+q,a+q+1,b+q+1,0xffff8d78);g.fill(a+q,b-q,a+q+1,b-q+1,0xffff8d78);
                }
            }else if(view.filled(i+1)){
                g.fill(a-2,b-9,a+2,b-8,active?accent:minor);
                if(active){
                    double t=net.minecraft.Util.getMillis()/1000.0;
                    double f=.34+((t*1.4+(i+1)*.25)%1)*.32;
                    int px=(int)Math.round(a-X[i]*f),py=(int)Math.round(b-Y[i]*f);
                    diamond(g,px,py,1,accent);
                    g.fill(px,py,px+1,py+1,0xfffffcf3);
                }
            }
        }
        int color=ready||finished?mint:active?accent:r==null?soft:0xffffab93;
        center(g,tr("status_"+view.status),139,88,color,59);
        boolean hover=ready&&mx>=109&&mx<169&&my>=106&&my<122;
        boolean pressed=hover&&Minecraft.getInstance().mouseHandler.isLeftPressed();
        g.blit(art("action"),109,106,0,16*(!ready?3:pressed?2:hover?1:0),60,16,60,64);
        var label=r==null?tr("begin"):tr("start_"+r.page().ordinal());
        if(active&&r!=null){
            int ticks=RitualLogic.WINDUP+r.duration();
            double done=Math.clamp(player.level().getGameTime()+partial-view.start+RitualLogic.WINDUP,0.,ticks);
            g.fill(109,100,169,103,0xff191b2c);
            g.fill(110,101,110+(int)(58*done/ticks),102,accent);
            label=Component.literal(seconds((int)Math.ceil((ticks-done)/2)*2));
        }else if(finished&&r!=null)label=tr("finished_"+r.action());
        center(g,label,139,pressed?111:110,ready||active?0xfff2f6ff:soft,56);
    }
}
