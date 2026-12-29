package dev.eotp.core.dimension.machine;

import net.minecraft.core.*;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;

public class EndPedestalEntity extends BlockEntity {
    // Clockwise from north, as in the upstream InfusionRitual.
    static final int[][] SOCKETS = {{0,-3},{2,-2},{3,0},{2,2},{0,3},{-2,2},{-3,0},{-2,-2}};
    private ItemStack item = ItemStack.EMPTY;
    private ResourceLocation active;
    private int progress;
    private final RecipeManager.CachedCheck<EndInfusionRecipe.Input,EndInfusionRecipe> lookup =
            RecipeManager.createCheck(EndPedestals.RECIPES.get());

    public EndPedestalEntity(BlockPos pos, BlockState state) { this(EndPedestals.ENTITY.get(),pos,state); }
    protected EndPedestalEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    public ItemStack item() { return item; }

    void store(ItemStack stack) {
        item = stack;
        reset();
        setChanged();
        if (level instanceof ServerLevel server) {
            BlockState state = getBlockState();
            server.sendBlockUpdated(worldPosition,state,state,2);
            server.updateNeighbourForOutputSignal(worldPosition,state.getBlock());
        }
    }

    private void reset() {
        if (active != null || progress != 0) {
            active = null;
            progress = 0;
            setChanged();
        }
    }

    void tickRitual() {
        if (!(level instanceof ServerLevel world) || item.isEmpty() || !EndPedestal.open(getBlockState())) {
            reset();
            return;
        }
        List<EndPedestalEntity> sockets = new ArrayList<>(8);
        List<ItemStack> stacks = new ArrayList<>(9);
        stacks.add(item);
        for (int[] offset : SOCKETS) {
            BlockPos pos = worldPosition.offset(offset[0], 0, offset[1]);
            if (!world.hasChunkAt(pos)) return;
            if (!(world.getBlockEntity(pos) instanceof EndPedestalEntity socket) || !EndPedestal.open(socket.getBlockState())) {
                reset();
                return;
            }
            sockets.add(socket);
            stacks.add(socket.item);
        }
        var input = new EndInfusionRecipe.Input(stacks);
        RecipeHolder<EndInfusionRecipe> recipe = lookup.getRecipeFor(input,world).orElse(null);
        if (recipe == null) { reset(); return; }
        if (!recipe.id().equals(active)) {
            progress = 0;
            active = recipe.id();
        }
        if (++progress >= recipe.value().time()) {
            ItemStack result = recipe.value().assemble(input,world.registryAccess());
            for (EndPedestalEntity socket : sockets) if (!socket.item.isEmpty()) socket.store(ItemStack.EMPTY);
            store(result);
            world.getPlayers(player -> player.position().distanceToSqr(net.minecraft.world.phys.Vec3.atLowerCornerOf(worldPosition)) < 256)
                    .forEach(EternalPortals.INFUSION.get()::trigger);
        } else {
            setChanged();
            for (EndPedestalEntity socket : sockets) {
                if (socket.item.isEmpty()) continue;
                BlockPos from = socket.getBlockPos();
                world.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, socket.item), from.getX()+0.5, from.getY()+1.25, from.getZ()+0.5,
                        0, worldPosition.getX()-from.getX(), 0.25, worldPosition.getZ()-from.getZ(), 0.12);
            }
        }
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider regs) {
        super.saveAdditional(tag,regs);
        if (!item.isEmpty()) tag.put("Item",item.save(regs));
        if (active != null) {
            tag.putString("Recipe",active.toString());
            tag.putInt("Progress",progress);
        }
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider regs) {
        super.loadAdditional(tag,regs);
        item = ItemStack.parseOptional(regs,tag.getCompound("Item"));
        active = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
        progress = Math.max(0,tag.getInt("Progress"));
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider regs) {
        CompoundTag tag = new CompoundTag();
        if (!item.isEmpty()) tag.put("Item",item.save(regs));
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
