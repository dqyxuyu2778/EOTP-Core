package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import java.util.Collections;
import java.util.List;

public class BlockEggPlant extends dev.eotp.core.dimension.machine.BlockCommonPlant {
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 8, 16);
    public static final BooleanProperty DESTRUCTED = BooleanProperty.create("destructed");

    private static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> MOB_DAMAGE =
            net.minecraft.world.level.GameRules.register("betterend:egg_plant_mob_damage", net.minecraft.world.level.GameRules.Category.MOBS, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    private static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> PLAYER_DAMAGE =
            net.minecraft.world.level.GameRules.register("betterend:egg_plant_player_damage", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));

    public BlockEggPlant() {
        super(Properties.ofFullCopy(Blocks.NETHER_WART).mapColor(MapColor.TERRACOTTA_WHITE));
        this.registerDefaultState(getStateDefinition().any().setValue(DESTRUCTED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        super.createBlockStateDefinition(stateManager);
        stateManager.add(DESTRUCTED);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        var soil = world.getBlockState(pos.below());
        return NetherSeedlings.ground(soil) || soil.is(net.minecraft.tags.BlockTags.SAND);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return SHAPE;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        if (!state.getValue(DESTRUCTED))
            world.addParticle(
                    ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFFFFFFFF),
                    pos.getX() + random.nextDouble(),
                    pos.getY() + 0.4,
                    pos.getZ() + random.nextDouble(),
                    0.46, 0.28, 0.55
            );
    }

    @Override
    public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity) {
        if (!state.getValue(DESTRUCTED)) {
            if (!world.isClientSide && entity instanceof LivingEntity living && !living.hasEffect(MobEffects.POISON)
                    && world.getGameRules().getBoolean(entity instanceof Player ? PLAYER_DAMAGE : MOB_DAMAGE)) {
                living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 3));
            }

            double px = pos.getX() + 0.5;
            double py = pos.getY() + 0.125;
            double pz = pos.getZ() + 0.5;
            if (world.isClientSide) {
                world.playLocalSound(px, py, pz, SoundType.WART_BLOCK.getBreakSound(), SoundSource.BLOCKS, 1, 1, false);
                BlockParticleOption effect = new BlockParticleOption(ParticleTypes.BLOCK, state);
                RandomSource random = world.random;
                for (int i = 0; i < 24; i++)
                    world.addParticle(
                            effect,
                            px + random.nextGaussian() * 0.2,
                            py + random.nextGaussian() * 0.2,
                            pz + random.nextGaussian() * 0.2,
                            random.nextGaussian(),
                            random.nextGaussian(),
                            random.nextGaussian()
                    );
            }

            world.setBlockAndUpdate(pos, state.setValue(DESTRUCTED, true));
        }
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack tool = builder.getParameter(LootContextParams.TOOL);
        if (tool.isCorrectToolForDrops(state))
            return Collections.singletonList(new ItemStack(this.asItem()));
        else
            return super.getDrops(state, builder);
    }

    @Override
    public void performBonemeal(ServerLevel world, RandomSource random, BlockPos pos, BlockState state) {
        if (state.getValue(DESTRUCTED))
            world.setBlockAndUpdate(pos, this.defaultBlockState());
    }
}
