package dev.eotp.core.compat.largejar;

import dev.eotp.core.compat.aurora.*;
import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import dev.eotp.core.EOTPCore;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

// An unformed center gem carries its contents using Ars's normal jar item component.
// It exposes no storage capability until the 36-block structure is formed.
final class RetainedCore extends Block implements EntityBlock {
    static final DeferredBlock<RetainedCore> BLOCK = EOTPCore.BLOCKS.register("large_source_jar_core",RetainedCore::new);
    static final Supplier<BlockItem> ITEM = EOTPCore.ITEMS.register("large_source_jar_core",
            () -> new BlockItem(BLOCK.get(),new Item.Properties().stacksTo(1)));
    static final Supplier<BlockEntityType<Stored>> ENTITY = EOTPCore.ENTITIES.register("large_source_jar_core",
            () -> BlockEntityType.Builder.of(Stored::new,BLOCK.get()).build(null));
    static void register() { /* initialize the three deferred registrations */ }
    private RetainedCore() { super(Properties.of().requiresCorrectToolForDrops().strength(3).pushReaction(PushReaction.BLOCK)); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Stored(pos,state); }
    static ItemStack filledItem(SpecialSource kind,int amount) {
        var item=new ItemStack(ITEM.get());
        if(kind!=null) item.set(kind.amountComponent(),(long)amount);
        else item.set(DataComponentRegistry.BLOCK_FILL_CONTENTS.get(),new BlockFillContents(amount));
        return item;
    }
    static final class Stored extends BlockEntity {
        int amount;
        SpecialSource kind;
        Stored(BlockPos pos,BlockState state) { super(ENTITY.get(),pos,state); }
        void remember(SpecialSource type,int value) { kind=type; amount=Math.clamp(value,0,LargeJar.CAPACITY);setChanged(); }
        @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            super.saveAdditional(tag,lookup); tag.putInt("source",amount);
            if(kind!=null) tag.putString("sourceKind",kind.id.toString());
        }
        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            super.loadAdditional(tag,lookup); amount=Math.clamp(tag.getInt("source"),0,LargeJar.CAPACITY);
            kind=null;
            for(var type:SpecialSource.all()) if(type.id.toString().equals(tag.getString("sourceKind"))) kind=type;
        }
        @Override protected void collectImplicitComponents(DataComponentMap.Builder out) {
            super.collectImplicitComponents(out);
            if(kind!=null && amount>0) out.set(kind.amountComponent(),(long)amount);
            else if(amount>0) out.set(DataComponentRegistry.BLOCK_FILL_CONTENTS.get(),new BlockFillContents(amount));
        }
        @Override protected void applyImplicitComponents(DataComponentInput in) {
            super.applyImplicitComponents(in);
            var fill=in.get(DataComponentRegistry.BLOCK_FILL_CONTENTS.get());
            amount=fill==null?0:Math.clamp(fill.amount(),0,LargeJar.CAPACITY);
            kind=null;
            if(amount==0) for(var type:SpecialSource.all()) {
                long value=in.getOrDefault(type.amountComponent(),0L);
                if(value>0) { kind=type; amount=(int)Math.min(value,LargeJar.CAPACITY); break; }
            }
        }
    }
}
