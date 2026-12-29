package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;

public final class NetherGlass{
    private static final class Glass extends TransparentBlock {
        Glass(BlockBehaviour.Properties properties) { super(properties); }
    }
    private static final class Pane extends IronBarsBlock {
        Pane(Block block){super(Properties.ofFullCopy(block).strength(.3F,.3F).noOcclusion());}
        @Override public boolean skipRendering(BlockState state,BlockState other,Direction face){
            if(other.getBlock()==this&&!face.getAxis().isHorizontal())return false;
            return super.skipRendering(state,other,face);
        }
    }
    private static void add(String name,boolean pane,Block source){
        var block=ForkContent.BLOCKS.register("betternether/"+name,()->pane?new Pane(source):new Glass(BlockBehaviour.Properties.ofFullCopy(source).strength(.3F).noOcclusion()));
        ForkContent.ITEMS.registerSimpleBlockItem(block);
    }
    public static void register(){
        for(String base:java.util.List.of("quartz_glass","quartz_glass_framed","quartz_glass_pane","quartz_glass_framed_pane")){
            boolean pane=base.endsWith("pane");
            Block source=base.contains("framed")?Blocks.IRON_BLOCK:Blocks.GLASS;
            add(base,pane,source);
            for (int id=0; id<16; id++) {
                add(base+"_"+DyeColor.byId(id).getName(),pane,source);
            }
        }
        add("obsidian_glass_pane",true,Blocks.OBSIDIAN);
        add("blue_obsidian_glass_pane",true,Blocks.OBSIDIAN);
    }
}
