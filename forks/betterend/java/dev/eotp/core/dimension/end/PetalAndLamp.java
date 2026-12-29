package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class PetalAndLamp {
    static final Map<DeferredBlock<Block>, Integer> TINTS = new LinkedHashMap<>();
    static final int AURORA = -2;

    static class Petal extends Block {
        Petal() { super(Properties.of().mapColor(MapColor.PODZOL).strength(1).sound(SoundType.WART_BLOCK)); }
        @Override public void fallOn(Level world, BlockState state, BlockPos pos, Entity entity, float distance) {
            // The original petal cushions the complete fall.
        }
    }

    static class Lamp extends EndLanternBlock {
        final VoxelShape floor, ceiling;
        Lamp(Block base, boolean bulb) {
            super(bulb ? Properties.ofFullCopy(Blocks.LANTERN).strength(1).lightLevel(s -> 15)
                       : Properties.ofFullCopy(base).lightLevel(s -> 15));
            floor = bulb ? box(4,0,4,12,12,12) : box(3,0,3,13,15,13);
            ceiling = bulb ? box(4,4,4,12,16,12) : box(3,1,3,13,16,13);
        }
        @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
            return state.getValue(IS_FLOOR) ? floor : ceiling;
        }
    }

    private static void add(String name, Supplier<Block> factory, int tint) {
        var block = ForkContent.BLOCKS.register("betterend/"+name, factory);
        ForkContent.ITEMS.registerSimpleBlockItem(block);
        if (tint != -1) TINTS.put(block, tint);
    }

    public static void register() {
        add("hydralux_petal_block", Petal::new, -1);
        for (String metal : new String[]{"iron","thallasium","terminite"})
            add(metal+"_bulb_lantern", () -> new Lamp(Blocks.IRON_BLOCK,true), -1);
        for (DyeColor dye : DyeColor.values()) {
            int color = dye.getMapColor().col;
            add("hydralux_petal_block_"+dye.getName(), Petal::new, color);
            int peak = Math.max(color >> 16, Math.max(color >> 8 & 255, color & 255));
            int low = Math.min(color >> 16, Math.min(color >> 8 & 255, color & 255));
            int light = peak > 0 && peak-low > .2F*peak ?
                    Math.round((color >> 16)*255F/peak)<<16 | Math.round((color >> 8 & 255)*255F/peak)<<8 | Math.round((color & 255)*255F/peak) : color;
            for (String metal : new String[]{"iron","thallasium","terminite"})
                add(metal+"_bulb_lantern_"+dye.getName(), () -> new Lamp(Blocks.IRON_BLOCK,true), light);
        }
        for (String stone : new String[]{"flavolite","violecite","azure_jadestone","sandy_jadestone","virid_jadestone","umbralith","sulphuric_rock"})
            add(stone+"_lantern", () -> new Lamp(Blocks.END_STONE,false), AURORA);
        Map.of("andesite",Blocks.ANDESITE,"diorite",Blocks.DIORITE,"granite",Blocks.GRANITE,
                "quartz",Blocks.QUARTZ_BLOCK,"purpur",Blocks.PURPUR_BLOCK,"end_stone",Blocks.END_STONE,
                "blackstone",Blocks.BLACKSTONE).forEach((name,base) -> add(name+"_lantern", () -> new Lamp(base,false), AURORA));
    }
}
