package dev.eotp.core.botanical;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import velrondevs.botania.common.block.flower.functional.OrechidBlockEntity;

/** Native pool binding, redstone, GoG timing, costs, storage and wand radius. Only the substrate changes. */
public final class JellyFlowerEntity extends OrechidBlockEntity {
    public JellyFlowerEntity(BlockPos pos, BlockState state) {
        super(BotanicalContent.FLOWER_ENTITY.get(), pos, state);
    }

    // Gate Orechid's block scanner. Its super.tickFlower() still runs the full functional flower tick.
    @Override public boolean canOperate() { return false; }
    @Override public int getColor() { return 0xff87ae; }

    @Override public void tickFlower() {
        super.tickFlower();
        if (!(level instanceof ServerLevel world) || redstoneSignal > 0 || ticksExisted % getDelay() != 0) return;
        int cost = getCost();
        if (getMana() < cost) return;
        AABB area = new AABB(getEffectivePos()).inflate(getRange(), getRangeY(), getRange());
        List<ItemEntity> candidates = world.getEntitiesOfClass(ItemEntity.class, area,
                item -> item.isAlive() && !item.getItem().isEmpty());
        if (candidates.isEmpty()) return;
        int start = world.random.nextInt(candidates.size());
        var recipes = world.getRecipeManager();
        for (int i = 0; i < candidates.size(); i++) {
            ItemEntity target = candidates.get((start + i) % candidates.size());
            var stack = target.getItem();
            var input = new SingleRecipeInput(stack);
            var found = recipes.getRecipeFor(BotanicalContent.JELLY_TYPE.get(), input, world);
            if (found.isEmpty()) continue;
            ItemStack result = found.get().value().assemble(input, world.registryAccess());
            if (result.isEmpty()) continue;
            if (stack.getCount() == 1) {
                target.setItem(result);
            } else {
                // Commit the split only after the spawn is accepted. Keep the remaining stack, pickup and ownership.
                ItemEntity product = target.copy();
                product.setItem(result);
                product.setTarget(target.getTarget());
                if (target.hasPickUpDelay()) product.setDefaultPickUpDelay();
                if (target.getOwner() != null) product.setThrower(target.getOwner());
                if (!world.addFreshEntity(product)) return;
                target.setItem(stack.copyWithCount(stack.getCount() - 1));
            }
            addMana(-cost);
            setChanged();
            sync();
            playSound(target.blockPosition());
            world.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY()+0.15, target.getZ(), 6, .12, .10, .12, 0);
            return;
        }
    }
}

