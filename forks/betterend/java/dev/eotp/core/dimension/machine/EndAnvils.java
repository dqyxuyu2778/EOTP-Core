package dev.eotp.core.dimension.machine;

import dev.eotp.core.dimension.ForkContent;
import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class EndAnvils {
    static final ForkContent.RegistryGroup<RecipeType<?>> TYPES=ForkContent.create(Registries.RECIPE_TYPE);
    static final ForkContent.RegistryGroup<RecipeSerializer<?>> SERIALIZERS=ForkContent.create(Registries.RECIPE_SERIALIZER);
    public static final DeferredHolder<RecipeType<?>,RecipeType<HammerRecipe>> TYPE=TYPES.register("betterend/hammering",()->RecipeType.simple(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/hammering")));
    public static final DeferredHolder<RecipeSerializer<?>,HammerRecipe.Serializer> SERIALIZER=SERIALIZERS.register("betterend/hammering",HammerRecipe.Serializer::new);
    public static class Anvil extends AnvilBlock implements BlockUIMenuType.BlockUI {
        static final IntegerProperty DESTRUCTION=IntegerProperty.create("destruction",0,2);
        static final IntegerProperty DURABILITY=IntegerProperty.create("durability",0,5);
        final int level;
        public int craftingLevel(){return level;}
        Anvil(int level){super(Properties.ofFullCopy(Blocks.ANVIL));this.level=level;registerDefaultState(defaultBlockState().setValue(DESTRUCTION,0).setValue(wearProperty(),0));}
        IntegerProperty wearProperty(){return DURABILITY;}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(DESTRUCTION,wearProperty());}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level world,BlockPos pos,Player p,BlockHitResult hit){
            if(p instanceof ServerPlayer sp)BlockUIMenuType.openUI(sp,pos);
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
        public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder){return EndAnvilUI.open(holder,this);}
        void used(Level world,BlockPos pos,Player player){
            BlockState state=world.getBlockState(pos);
            if(state.getBlock()!=this)return;
            if(!player.getAbilities().instabuild && player.getRandom().nextFloat()<0.1F){
                int wear=state.getValue(wearProperty()),stage=state.getValue(DESTRUCTION);
                if(wear==(level==5?12:5) && stage==2){world.removeBlock(pos,false);world.levelEvent(1029,pos,0);return;}
                state=wear==(level==5?12:5)?state.setValue(wearProperty(),0).setValue(DESTRUCTION,stage+1):state.setValue(wearProperty(),wear+1);
                world.setBlock(pos,state,3);
            }
            world.levelEvent(1030,pos,0);
        }
    }
    static final class Aeternium extends Anvil{
        static final IntegerProperty DURABLE=IntegerProperty.create("durability",0,12);
        Aeternium(){super(5);}
        @Override IntegerProperty wearProperty(){return DURABLE;}
    }
    public static void register(IEventBus bus){
        TYPES.register(bus);SERIALIZERS.register(bus);
        for(var id:java.util.List.of("thallasium","terminite","aeternium")){
            var block=ForkContent.BLOCKS.register("betterend/"+id+"_anvil",()->id.equals("aeternium")?new Aeternium():new Anvil(id.equals("terminite")?3:2));
            ForkContent.ITEMS.register("betterend/"+id+"_anvil",()->new BlockItem(block.get(),id.equals("aeternium")?new Item.Properties().fireResistant():new Item.Properties()));
        }
        EndAnvilUI.register();
    }
}
