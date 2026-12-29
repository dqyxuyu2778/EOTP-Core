package dev.eotp.core.dimension.machine.mixin;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpikeConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpikeFeature.class)
abstract class EndSpikePortMixin {
    @Inject(method = "placeSpike", at = @At("HEAD"), cancellable = true)
    private void be_placeSpike(
            ServerLevelAccessor world,
            RandomSource random,
            SpikeConfiguration config,
            SpikeFeature.EndSpike spike,
            CallbackInfo info
    ) {
        int x = spike.getCenterX();
        int z = spike.getCenterZ();
        int radius = spike.getRadius();
        if (!dev.eotp.core.dimension.end.DragonArena.enabled(world) || radius < 2 || radius > 5) return;
        int minY=dev.eotp.core.dimension.end.DragonArena.spikeGround(world,x,z);
        int maxY=minY + spike.getHeight() - 64;
        {
            radius--;
            StructureTemplate base = dev.eotp.core.dimension.end.DragonArena.template(world,"pillars/pillar_base_"+radius);
            String path = "pillars/pillar_top_" + radius + (
                    spike
                            .isGuarded()
                            ? "_cage"
                            : "");
            StructureTemplate top = dev.eotp.core.dimension.end.DragonArena.template(world,path);
            Vec3i side = base.getSize();
            BlockPos pos1 = new BlockPos(x - (side.getX() >> 1), minY - 3, z - (side.getZ() >> 1));
            minY = pos1.getY() + side.getY();
            side = top.getSize();
            BlockPos pos2 = new BlockPos(x - (side.getX() >> 1), maxY, z - (side.getZ() >> 1));
            maxY = pos2.getY();

            StructurePlaceSettings data = new StructurePlaceSettings();
            base.placeInWorld(world, pos1, pos1, data, random, 2);
            top.placeInWorld(world, pos2, pos2, data, random, 2);

            int r2 = radius * radius + 1;
            MutableBlockPos mut = new MutableBlockPos();
            for (int px = -radius; px <= radius; px++) {
                mut.setX(x + px);
                int x2 = px * px;
                for (int pz = -radius; pz <= radius; pz++) {
                    mut.setZ(z + pz);
                    int z2 = pz * pz;
                    if (x2 + z2 <= r2) {
                        for (int py = minY; py < maxY; py++) {
                            mut.setY(py);
                            if (world.getBlockState(mut).canBeReplaced()) {
                                if ((px == radius || px == -radius || pz == radius || pz == -radius) && random.nextInt(
                                        24) == 0) {
                                    BlocksHelper.setWithoutUpdate(world, mut, Blocks.CRYING_OBSIDIAN);
                                } else {
                                    BlocksHelper.setWithoutUpdate(world, mut, Blocks.OBSIDIAN);
                                }
                            }
                        }
                    }
                }
            }
        }
        info.cancel();
    }

}
