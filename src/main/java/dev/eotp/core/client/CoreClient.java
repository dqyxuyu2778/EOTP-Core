package dev.eotp.core.client;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.storage.*;
import appeng.api.client.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import java.util.List;
import appeng.client.gui.style.Blitter;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
@EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CoreClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){event.enqueueWork(()->{
        AEKeyRendering.register(BiomeKeyType.INSTANCE,BiomeKey.class,new BiomeRenderer());
        AEKeyRendering.register(EUKeyType.INSTANCE,EUKey.class,new EURenderer());
    });}
    public static int biomeColor(ResourceLocation id){
        var level=Minecraft.getInstance().level;
        if(level!=null){
            var holder=level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(ResourceKey.create(Registries.BIOME,id));
            if(holder.isPresent()){
                var h=holder.get();var b=h.value();
                int color=h.is(BiomeTags.IS_NETHER)||h.is(BiomeTags.IS_END)?b.getFogColor():h.is(BiomeTags.IS_OCEAN)||h.is(BiomeTags.IS_RIVER)?b.getWaterColor():b.getGrassColor(0,0);
                return 0xFF000000|color;
            }
        }
        return 0xFF000000|(id.hashCode()&0x7F7F7F)|0x404040;
    }
    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.Item event){event.register((stack,tint)->{
        var id=ResourceLocation.tryParse(stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getString("biome"));
        return id==null?0xFF65A648:biomeColor(id);
    },EOTPCore.BIOME_ICON.get());}
    @SubscribeEvent public static void screens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event){event.register(dev.eotp.core.compat.essentiaarray.NexusMenu.TYPE.get(), dev.eotp.core.compat.essentiaarray.NexusScreen::new);event.register(dev.eotp.core.compat.essentiaarray.ArrayDriveMenu.TYPE.get(), dev.eotp.core.compat.essentiaarray.ArrayDriveScreen::new);event.register(EOTPCore.EXTRACTOR_MENU.get(),EnvironmentExtractorScreen::new);event.register(dev.eotp.core.MissionContent.MACHINE_MENU.get(),CoreMachineScreen::new);}
    @SubscribeEvent public static void nativeCellColors(RegisterColorHandlersEvent.Item event){
        EOTPCore.CELLS.forEach((id,item)->{if(!id.startsWith("eco_"))event.register((stack,tint)->0xFF000000|appeng.items.storage.BasicStorageCell.getColor(stack,tint),item.get());});
    }
    private static ItemStack icon(BiomeKey key){var stack=EOTPCore.BIOME_ICON.toStack();var data=new CompoundTag();data.putString("biome",key.getId().toString());stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));return stack;}
    private static void render(PoseStack pose,MultiBufferSource buffers,ItemStack stack,float scale,int light,Level level){pose.pushPose();pose.translate(0,0,0.01);pose.scale(scale,scale,0.001f);Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.GUI,light,OverlayTexture.NO_OVERLAY,pose,buffers,level,0);pose.popPose();}
    private static final class BiomeRenderer implements AEKeyRenderHandler<BiomeKey>{
        @Override public void drawInGui(Minecraft mc,GuiGraphics graphics,int x,int y,BiomeKey key){graphics.renderItem(icon(key),x,y);}
        @Override public void drawOnBlockFace(PoseStack pose,MultiBufferSource buffers,BiomeKey key,float scale,int light,Level level){render(pose,buffers,icon(key),scale,light,level);}
        @Override public Component getDisplayName(BiomeKey key){return key.getDisplayName();}
        @Override public List<Component> getTooltip(BiomeKey key){return List.of(key.getDisplayName(),Component.literal(net.neoforged.fml.ModList.get().getModContainerById(key.getId().getNamespace()).map(c->c.getModInfo().getDisplayName()).orElse(key.getId().getNamespace())).withStyle(net.minecraft.ChatFormatting.BLUE,net.minecraft.ChatFormatting.ITALIC));}
    }
    private static final class EURenderer implements AEKeyRenderHandler<EUKey> {
        private static final ResourceLocation SI = EOTPCore.id("item/si_eu");
        private static final ResourceLocation MI = EOTPCore.id("item/mi_eu");

        private static TextureAtlasSprite sprite(Minecraft mc, EUKey key) {
            return mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(key == EUKey.MI ? MI : SI);
        }

        @Override
        public void drawInGui(Minecraft mc, GuiGraphics graphics, int x, int y, EUKey key) {
            Blitter.sprite(sprite(mc, key)).blending(false).dest(x, y, 16, 16).blit(graphics);
        }

        @Override
        public void drawOnBlockFace(PoseStack pose, MultiBufferSource buffers, EUKey key, float scale, int light, Level level) {
            var icon = sprite(Minecraft.getInstance(), key);
            float r = (scale - 0.05F) / 2;
            var out = buffers.getBuffer(RenderType.solid());
            var transform = pose.last().pose();
            vertex(out, transform, -r, -r, icon.getU0(), icon.getV1(), light);
            vertex(out, transform,  r, -r, icon.getU1(), icon.getV1(), light);
            vertex(out, transform,  r,  r, icon.getU1(), icon.getV0(), light);
            vertex(out, transform, -r,  r, icon.getU0(), icon.getV0(), light);
        }

        private static void vertex(VertexConsumer out, Matrix4f pose, float x, float y, float u, float v, int light) {
            out.addVertex(pose, x, y, 0.01F).setColor(0xFFFFFFFF).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        }

        @Override public Component getDisplayName(EUKey key) { return key.getDisplayName(); }
        @Override public List<Component> getTooltip(EUKey key) {
            var mod = key == EUKey.MI ? "Modern Industrialization" : "Singularity Iteration";
            return List.of(key.getDisplayName(), Component.literal(mod)
                    .withStyle(net.minecraft.ChatFormatting.BLUE, net.minecraft.ChatFormatting.ITALIC));
        }
    }
}
