package dev.eotp.core.integration.voidschool;

import com.mojang.logging.LogUtils;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import java.io.IOException;
import java.util.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class FuriosoClient {
    record Presentation(FuriosoModelRig models, ResourceLocation[] modelTextures, FuriosoStrokeLayer strokes) {
        static Presentation load(ResourceManager manager) throws IOException {
            try (var in = manager.open(EOTPCore.id("furioso/rien12.fsk.gz"))) {
                var rig = new FuriosoModelRig(in, FuriosoStages.FRAMES);
                var textures = new ResourceLocation[rig.materials.length];
                for (int i = 0; i < textures.length; i++) {
                    String name = rig.materials[i];
                    textures[i] = name.equals("@skin") ? FuriosoVisuals.SKIN : ResourceLocation.parse(name);
                }
                return new Presentation(rig, textures, FuriosoStrokeLayer.load(manager));
            }
        }
    }

    static Presentation visuals;
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(FuriosoContent.SEQUENCE.get(),FuriosoRenderer::new);
    }
    @SubscribeEvent public static void resources(RegisterClientReloadListenersEvent event){
        event.registerReloadListener(new SimplePreparableReloadListener<Optional<Presentation>>() {
            @Override protected Optional<Presentation> prepare(ResourceManager manager,ProfilerFiller profiler){
                try{return Optional.of(Presentation.load(manager));}
                catch(IOException|RuntimeException ex){
                    LogUtils.getLogger().error("Cannot load the Furioso visual performance",ex);
                    return Optional.empty();
                }
            }
            @Override protected void apply(Optional<Presentation> film,ResourceManager manager,ProfilerFiller profiler){
                visuals=film.orElse(null);
            }
        });
    }
    @EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
    public static final class Actors {
        private static final Set<FuriosoSequence> ACTIVE=Collections.newSetFromMap(new WeakHashMap<>());
        @SubscribeEvent public static void join(EntityJoinLevelEvent event){
            if(event.getLevel().isClientSide() && event.getEntity() instanceof FuriosoSequence s)ACTIVE.add(s);
        }
        @SubscribeEvent public static void leave(EntityLeaveLevelEvent event){
            if(event.getLevel().isClientSide() && event.getEntity() instanceof FuriosoSequence s)ACTIVE.remove(s);
        }
        private static boolean performing(Player player){
            if(player==null || visuals==null)return false;
            for(var seq:ACTIVE)if(seq.level()==player.level() && !seq.isRemoved() && seq.caster()==player)return true;
            return false;
        }
        @SubscribeEvent public static void player(RenderPlayerEvent.Pre event){
            if(performing(event.getEntity()))event.setCanceled(true);
        }
        @SubscribeEvent public static void hand(RenderHandEvent event){
            if(performing(Minecraft.getInstance().player))event.setCanceled(true);
        }
    }
}

