package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.registries.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public final class NetherProgress {
    private static final ForkContent.RegistryGroup<CriterionTrigger<?>> TRIGGERS = ForkContent.create(Registries.TRIGGER_TYPE);
    private static final ForkContent.RegistryGroup<SoundEvent> SOUNDS = ForkContent.create(Registries.SOUND_EVENT);
    public static final Supplier<PlayerTrigger> FORGE = trigger("used_forge");
    public static final Supplier<PlayerTrigger> BURN = trigger("burned_gloomsculk_crystal");
    static final Supplier<PlayerTrigger> DISTURBED = trigger("disturbed_wisp"), EXPERIENCE = trigger("wisp_shed_experience"), BLUE = trigger("brew_blue");
    static final Supplier<ConvertByLightningTrigger> LIGHTNING = TRIGGERS.register("betternether/convert_by_lightning",ConvertByLightningTrigger::new);
    static final Supplier<SoundEvent> CHIME = sound("gloomwisp_chime"), BOON = sound("gloomwisp_boon");
    static final GameRules.Key<GameRules.BooleanValue> SHED_EXPERIENCE = GameRules.register("betternether:gloomwisp_drops_experience",GameRules.Category.DROPS,GameRules.BooleanValue.create(true));
    private static Supplier<PlayerTrigger> trigger(String id){return TRIGGERS.register("betternether/"+id,PlayerTrigger::new);}
    private static Supplier<SoundEvent> sound(String id){return SOUNDS.register("betternether/"+id,()->SoundEvent.createVariableRangeEvent(ForkContent.id("betternether/"+id)));}
    private static Block block(String id){return BuiltInRegistries.BLOCK.getOptional(ForkContent.id("betternether/"+id)).orElseThrow();}
    public static void register(IEventBus bus){
        TRIGGERS.register(bus); SOUNDS.register(bus);
        NeoForge.EVENT_BUS.addListener(NetherProgress::liquidPlacement);
        NeoForge.EVENT_BUS.addListener(NetherProgress::rodPower);
    }
    private static void liquidPlacement(BlockEvent.FluidPlaceBlockEvent event){
        if(!(event.getLevel() instanceof ServerLevel level) || !event.getNewState().is(Blocks.OBSIDIAN))return;
        var pos=event.getPos(); var support=level.getBlockState(pos.below());
        if(support.is(Blocks.SOUL_SOIL) || support.is(Blocks.SOUL_SAND)){
            event.setNewState(block("blue_obsidian").defaultBlockState());
            level.getEntitiesOfClass(ServerPlayer.class,new AABB(pos.getX(),pos.getY()-4,pos.getZ(),pos.getX(),pos.getY(),pos.getZ()).inflate(10,5,10)).forEach(BLUE.get()::trigger);
        }
    }
    private static void rodPower(BlockEvent.NeighborNotifyEvent event){
        if(!(event.getLevel() instanceof ServerLevel level) || !event.getState().is(Blocks.LIGHTNING_ROD) || !event.getState().getValue(LightningRodBlock.POWERED))return;
        for(var direction:event.getNotifiedSides()){
            var pos=event.getPos().relative(direction);
            var original=level.getBlockState(pos);
            Block result;
            if(original.is(Blocks.OBSIDIAN))result=Blocks.CRYING_OBSIDIAN;
            else if(original.is(Blocks.CRYING_OBSIDIAN))result=block("weeping_obsidian");
            else if(original.is(block("blue_obsidian")))result=block("blue_crying_obsidian");
            else if(original.is(block("blue_crying_obsidian")))result=block("blue_weeping_obsidian");
            else continue;
            level.setBlock(pos,result.defaultBlockState(),2);
            for(var player:level.getEntitiesOfClass(ServerPlayer.class,new AABB(pos.getX(),pos.getY()-4,pos.getZ(),pos.getX(),pos.getY(),pos.getZ()).inflate(10,5,10)))
                LIGHTNING.get().trigger(player,result);
        }
    }
}
