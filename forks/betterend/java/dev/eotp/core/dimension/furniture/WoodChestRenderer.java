package dev.eotp.core.dimension.furniture;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.ChestType;
import java.util.*;

public final class WoodChestRenderer extends ChestRenderer<WoodContainers.Chest> {
    private final Map<ResourceLocation,Material> materials=new HashMap<>();
    public WoodChestRenderer(BlockEntityRendererProvider.Context ctx){super(ctx);}
    @Override protected Material getMaterial(WoodContainers.Chest chest,ChestType shape){
        var id=BuiltInRegistries.BLOCK.getKey(chest.getBlockState().getBlock());
        String suffix=switch(shape){case SINGLE->"";case LEFT->"_left";case RIGHT->"_right";};
        var sprite=id.withPath(path->"entity/chest/"+path+suffix);
        return materials.computeIfAbsent(sprite,key->new Material(Sheets.CHEST_SHEET,key));
    }
}
