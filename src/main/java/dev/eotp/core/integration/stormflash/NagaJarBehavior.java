package dev.eotp.core.integration.stormflash;

import com.hollingsworth.arsnouveau.api.mob_jar.JarBehavior;
import com.hollingsworth.arsnouveau.api.registry.JarBehaviorRegistry;
import com.hollingsworth.arsnouveau.common.block.tile.MobJarTile;
import com.hollingsworth.arsnouveau.common.lib.EntityTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import twilightforest.entity.boss.Naga;
import twilightforest.init.TFEntities;
import twilightforest.init.TFItems;

public final class NagaJarBehavior extends JarBehavior<Naga> {
    private static final String READY = "eotp_core:naga_next_shear";
    private static final long INTERVAL = 60L * 20L;

    public static void register(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> JarBehaviorRegistry.register(TFEntities.NAGA.get(), new NagaJarBehavior()));
    }

    static boolean ready(net.minecraft.nbt.CompoundTag data, long now) {
        return now >= data.getLong(READY);
    }

    static void markSheared(net.minecraft.nbt.CompoundTag data, long now) {
        data.putLong(READY, now + INTERVAL);
    }

    @Override
    public void use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                    BlockHitResult hit, MobJarTile jar) {
        var tool = player.getItemInHand(hand);
        if (!tool.canPerformAction(ItemAbilities.SHEARS_HARVEST)) {
            super.use(state, level, pos, player, hand, hit, jar);
            return;
        }
        if (!(level instanceof ServerLevel server) || player.isSpectator() || !player.mayBuild()
                || !(jar.getEntity() instanceof Naga naga) || naga.getType().is(EntityTags.INTERACT_JAR_BLACKLIST)) return;

        // Ars copies this compound into the jar component on pickup. Replacing the block must not reset the clock.
        long now = server.getGameTime();
        var data = jar.getExtraDataTag().copy();
        if (!ready(data, now)) return;
        if (!insertOrCreateItem(jar, new ItemStack(TFItems.NAGA_SCALE.get()))) return;
        markSheared(data, now);
        jar.setExtraDataTag(data);
        tool.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        server.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 0.9F);
        server.gameEvent(player, GameEvent.SHEAR, pos);
        syncClient(jar);
    }
}
