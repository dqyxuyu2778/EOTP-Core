package dev.eotp.core.botanical;

import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import velrondevs.botania.api.block_entity.GeneratingFlowerBlockEntity;
import velrondevs.botania.api.block_entity.RadiusDescriptor;
import velrondevs.botania.common.block.FloatingSpecialFlowerBlock;
import velrondevs.botania.common.block.SpecialFlowerBlock;
import velrondevs.botania.common.item.block.SpecialFlowerBlockItem;
import velrondevs.botania.registry.BotaniaBlocks;
import velrondevs.botania.registry.BotaniaFlowerBlocks;
import velrondevs.botania.registry.BotaniaSounds;

/** Registered by ManaDevices only when Botania is loaded. */
final class CreepEntropinnyum {
    private CreepEntropinnyum() {}
    private static final String NAME = "creep_entropinnyum";
    private static final DeferredBlock<SpecialFlowerBlock> GROUND = EOTPCore.BLOCKS.register(NAME, () ->
            new SpecialFlowerBlock(MobEffects.DAMAGE_RESISTANCE, 72,
                    BlockBehaviour.Properties.ofFullCopy(BotaniaFlowerBlocks.entropinnyum),
                    () -> CreepEntropinnyum.TYPE.get()));
    private static final DeferredBlock<FloatingSpecialFlowerBlock> FLOATING =
            EOTPCore.BLOCKS.register("floating_" + NAME, () -> new FloatingSpecialFlowerBlock(
                    BotaniaBlocks.FLOATING_PROPS, () -> CreepEntropinnyum.TYPE.get()));
    static final Supplier<BlockEntityType<Generator>> TYPE = EOTPCore.ENTITIES.register(NAME,
            () -> BlockEntityType.Builder.of(Generator::new, GROUND.get(), FLOATING.get()).build(null));
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, EOTPCore.MOD_ID);
    private static final Supplier<AttachmentType<CreepPairs<Generator, Entity>>> PENDING =
            ATTACHMENTS.register("creep_entropinnyum_pairs",
                    () -> AttachmentType.builder(() -> new CreepPairs<Generator, Entity>()).build());

    static void register(IEventBus bus) {
        for (DeferredBlock<? extends Block> block : List.of(GROUND, FLOATING))
            EOTPCore.ITEMS.register(block.getId().getPath(),
                    () -> new SpecialFlowerBlockItem(block.get(), new Item.Properties()));
        ATTACHMENTS.register(bus);
        NeoForge.EVENT_BUS.addListener(CreepEntropinnyum::finishTick);
        if (FMLEnvironment.dist == Dist.CLIENT) CreepEntropinnyumClient.register(bus);
    }

    static void display(CreativeModeTab.Output output) {
        output.accept(GROUND.get());
        output.accept(FLOATING.get());
    }

    private static void finishTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var batch = level.getExistingDataOrNull(PENDING);
        if (batch != null)
            batch.settle(level.getGameTime(), (flower, choice) -> flower.valid(level, choice),
                    pair -> pair.visit().flower().absorb(level, pair.first().entity(), pair.second().entity()));
    }

    static final class Generator extends GeneratingFlowerBlockEntity {
        Generator(BlockPos pos, BlockState state) { super(TYPE.get(), pos, state); }

        @Override public int getMaxMana() { return CreepPairs.CAPACITY; }
        @Override public int getColor() { return 0x97EE58; }
        @Override public RadiusDescriptor getRadius() {
            return RadiusDescriptor.Rectangle.square(getEffectivePos(), CreepFuses.RANGE);
        }

        @Override public void tickFlower() {
            // Includes native collector transfer. Do not start a fixed timer.
            super.tickFlower();
            if (!(getLevel() instanceof ServerLevel level) || !CreepFuses.accepting(getMana(), isRemoved())) return;
            BlockPos effective = getEffectivePos();
            var entities = level.getEntitiesOfClass(Entity.class, CreepFuses.area(effective),
                    entity -> CreepTnt.due(level, entity));
            if (entities.size() < 2) return;

            Vec3 center = Vec3.atCenterOf(effective);
            var choices = new ArrayList<CreepPairs.Charge<Entity>>(entities.size());
            for (Entity entity : entities)
                choices.add(new CreepPairs.Charge<>(entity, entity.getId(), CreepTnt.kind(entity).entityId,
                        entity.distanceToSqr(center)));
            level.getData(PENDING).offer(level.getGameTime(), this, getBlockPos().asLong(), choices);
        }

        private boolean valid(ServerLevel level, CreepPairs.Charge<Entity> choice) {
            Entity entity = choice.entity();
            return getLevel() == level && CreepFuses.accepting(getMana(), isRemoved())
                    && level.isLoaded(getBlockPos()) && level.getBlockEntity(getBlockPos()) == this
                    && level.getEntity(choice.id()) == entity && CreepTnt.due(level, entity)
                    && CreepFuses.area(getEffectivePos()).intersects(entity.getBoundingBox());
        }

        private void absorb(ServerLevel level, Entity first, Entity second) {
            int amount = CreepPairs.mana(CreepTnt.marked(first), CreepTnt.marked(second));
            boolean angry = amount == CreepPairs.MARKED;
            // Both entities have been reserved and revalidated on the server thread.
            // No explosion event is fired for a consumed TNT. Leave all other TNT alone.
            first.discard();
            second.discard();
            addMana(amount);
            sync();
            level.playSound(null, getBlockPos(), angry ? BotaniaSounds.entropinnyumAngry
                    : BotaniaSounds.entropinnyumHappy, SoundSource.BLOCKS, 1F, 0.7F);
            for (Entity entity : List.of(first, second)) {
                level.sendParticles(angry ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.EXPLOSION_EMITTER,
                        entity.getX(), entity.getY(0.5D), entity.getZ(), angry ? 12 : 1, 0.15, 0.15, 0.15, 0);
            }
        }
    }
}
