package dev.eotp.core.dimension.furniture;

import dev.eotp.core.dimension.ForkContent;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.*;

public final class WoodContainers {
    private static final List<DeferredBlock<? extends Block>> chests=new ArrayList<>(), signs=new ArrayList<>(), hangingSigns=new ArrayList<>();
    private static final ForkContent.RegistryGroup<BlockEntityType<?>> TYPES=ForkContent.create(Registries.BLOCK_ENTITY_TYPE);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<Chest>> CHEST=TYPES.register("port_wood_chest",()->BlockEntityType.Builder.of(Chest::new,blocks(chests)).build(null));
    private static Block[] blocks(List<DeferredBlock<? extends Block>> list){return list.stream().map(DeferredBlock::get).toArray(Block[]::new);}

    public static final class Chest extends ChestBlockEntity { public Chest(BlockPos p,BlockState s){super(CHEST.get(),p,s);} }
    private static final class WoodChestBlock extends ChestBlock {
        WoodChestBlock(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST),CHEST::get);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Chest(pos,state);}
    }
    static void chest(String id){
        var block=ForkContent.BLOCKS.register(id,WoodChestBlock::new);
        chests.add(block);
        ForkContent.ITEMS.registerSimpleBlockItem(block);
    }
    static void signs(String prefix){
        var wood=WoodType.register(new WoodType(ForkContent.id(prefix).toString(),BlockSetType.OAK));
        var standing=ForkContent.BLOCKS.register(prefix+"_sign",()->new StandingSignBlock(wood,BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SIGN)));
        var wall=ForkContent.BLOCKS.register(prefix+"_wall_sign",()->new WallSignBlock(wood,BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WALL_SIGN).lootFrom(standing)));
        signs.add(standing);
        signs.add(wall);
        ForkContent.ITEMS.register(prefix+"_sign",()->new SignItem(new Item.Properties().stacksTo(16),standing.get(),wall.get()));
        hangingPair(prefix, wood);
    }
    private static void hangingPair(String prefix, WoodType wood) {
        var hanging=ForkContent.BLOCKS.register(prefix+"_hanging_sign",()->new CeilingHangingSignBlock(wood,BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_HANGING_SIGN)));
        var wallHanging=ForkContent.BLOCKS.register(prefix+"_wall_hanging_sign",()->new WallHangingSignBlock(wood,BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WALL_HANGING_SIGN).lootFrom(hanging)));
        hangingSigns.add(hanging);
        hangingSigns.add(wallHanging);
        ForkContent.ITEMS.register(prefix+"_hanging_sign",()->new HangingSignItem(hanging.get(),wallHanging.get(),new Item.Properties().stacksTo(16)));
    }
    public static void register(IEventBus bus){
        ContainerFamilies.register();
        String mixedWood = "betterend/lucernia_jellyshroom";
        hangingPair(mixedWood, WoodType.register(new WoodType(ForkContent.id(mixedWood).toString(), BlockSetType.OAK)));
        TYPES.register(bus);
        bus.addListener((BlockEntityTypeAddBlocksEvent e)->{
            e.modify(BlockEntityType.SIGN,blocks(signs));
            e.modify(BlockEntityType.HANGING_SIGN,blocks(hangingSigns));
        });
    }
}
