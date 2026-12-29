package dev.eotp.core.compat.extendedjar;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.StyleManager;
import com.hollingsworth.arsnouveau.common.block.SourceJar;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.AuroraLink;
import dev.eotp.core.compat.aurora.SpecialSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class ExtendedJarClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent e) {
        if (!net.neoforged.fml.ModList.get().isLoaded("arseng") || !net.neoforged.fml.ModList.get().isLoaded("extendedae")) return;
        e.register(ExtendedJar.MENU.get(), Screen::new);
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        if (!net.neoforged.fml.ModList.get().isLoaded("arseng") || !net.neoforged.fml.ModList.get().isLoaded("extendedae")) return;
        e.registerBlockEntityRenderer(ExtendedJar.ENTITY.get(), context -> new Contents());
    }
    private static final class Screen extends AEBaseScreen<ExtendedJarMenu> {
        private static final ResourceLocation GUI = ResourceLocation.fromNamespaceAndPath("ae2","textures/guis/interface.png");
        Screen(ExtendedJarMenu menu, Inventory inv, Component title) {
            super(menu,inv,title,StyleManager.loadStyleDoc("/screens/eotp_core/me_extended_source_jar.json"));
        }
        @Override public void drawBG(GuiGraphics graphics,int x,int y,int mx,int my,float partial) {
            super.drawBG(graphics,x,y,mx,my,partial);
            for (var slot : menu.slots)
                graphics.blit(GUI,x+slot.x-1,y+slot.y-1,7,122,18,18,256,256);
        }
    }
    private static final class Contents implements BlockEntityRenderer<ExtendedJarEntity> {
        @Override public void render(ExtendedJarEntity jar,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
            int mark=jar.getBlockState().getValue(ExtendedJar.MARK);
            if (mark==0 || jar.displayAmount<=0) return;
            int layer = 1 + jar.displayAmount / 1000;
            SpecialSource kind = SpecialSource.byState(mark-1);
            var texture = kind==null ? ResourceLocation.fromNamespaceAndPath("ars_nouveau","block/mana_still") : kind.texture();
            var state=BlockRegistry.SOURCE_JAR.get().defaultBlockState().setValue(SourceJar.fill,layer)
                    .setValue(AuroraLink.AURORA,kind==null ? 0 : kind.jarState);
            var model=Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            var out=buffers.getBuffer(Sheets.cutoutBlockSheet());
            for (var quad:model.getQuads(state,null,RandomSource.create(42))) {
                if (quad.getSprite().contents().name().equals(texture)) {
                    float shade=jar.getLevel().getShade(quad.getDirection(),quad.isShade());
                    out.putBulkData(pose.last(),quad,shade,shade,shade,1,light,overlay);
                }
            }
        }
    }
}
