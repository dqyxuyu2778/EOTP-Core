package dev.eotp.core.integration.behemoth;

import dev.eotp.core.EOTPCore;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class HymnDungeonStone extends Item {
    static final DeferredBlock<Block> BRICKS = EOTPCore.BLOCKS.register("hymn_bricks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)));
    static final DeferredBlock<SlabBlock> SLAB = EOTPCore.BLOCKS.register("hymn_brick_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICK_SLAB)));
    static final DeferredItem<?> BRICK_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(BRICKS);
    static final DeferredItem<?> SLAB_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(SLAB);
    static final DeferredItem<HymnDungeonStone> STONE = EOTPCore.ITEMS.register("hymn_dungeon_stone",
            () -> new HymnDungeonStone(new Properties().stacksTo(16)));

    // Local coordinates in the surveyed silver temple, with its entrance facing east.
    private static final BlockPos ENTRY_EDGE = new BlockPos(111, 0, 40);
    private static final BlockPos ARENA = new BlockPos(40, 5, 40);

    static void bootstrap() {}

    private final SmallDungeon dungeon;

    HymnDungeonStone(Properties properties) {
        this(properties, null);
    }

    HymnDungeonStone(Properties properties, SmallDungeon dungeon) {
        super(properties);
        this.dungeon = dungeon;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (dungeon != null)
            lines.add(Component.translatable("message.eotp_core.small_dungeon.hint", dungeon.height())
                    .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || !player.mayBuild()) return InteractionResult.PASS;
        if (ctx.getClickedFace() != Direction.UP) return fail(player, "ground");
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return fail(player, "peaceful");

        boolean compact = dungeon != null;
        var template = level.getStructureManager().get(EOTPCore.id(compact ? dungeon.template() : "hymn_behemoth_dungeon"));
        if (template.isEmpty()) return fail(player, "missing");
        var clicked = ctx.getClickedPos();
        if (compact) {
            var size = template.get().getSize();
            if (size.getX() != 17 || size.getY() != dungeon.height() || size.getZ() != 17)
                return fail(player, "missing");
            if (!level.getBlockState(clicked).isFaceSturdy(level, clicked, Direction.UP))
                return fail(player, "ground");
            for (int i = 1; i <= 3; i++)
                if (!level.getBlockState(clicked.above(i)).isAir()) return fail(player, "ground");
        }
        Direction forward = ctx.getHorizontalDirection();
        DungeonSite site = compact ? dungeon.site(clicked, forward)
                : DungeonSite.orient(clicked, forward, Direction.WEST, ENTRY_EDGE, ARENA);
        var settings = new StructurePlaceSettings().setRotation(site.rotation()).setIgnoreEntities(true);
        BlockPos origin = site.origin();
        var bounds = template.get().getBoundingBox(settings, origin);
        BlockPos min = new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ());
        BlockPos max = new BlockPos(bounds.maxX(), bounds.maxY(), bounds.maxZ());
        if (level.isOutsideBuildHeight(min) || level.isOutsideBuildHeight(max)
                || !level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max))
            return fail(player, "bounds");
        if (!level.hasChunksAt(min, max)) return fail(player, "chunks");
        AABB area = AABB.encapsulatingFullBlocks(min, max);
        boolean occupied = compact ? !level.getEntities(null, area).isEmpty()
                : !level.getEntitiesOfClass(LivingEntity.class, area, e -> e.isAlive() && !e.isSpectator()).isEmpty();
        if (occupied) return fail(player, "occupied");
        for (var pos : BlockPos.betweenClosed(min, max)) {
            var state = level.getBlockState(pos);
            if (!level.mayInteract(player, pos)) return fail(player, compact ? "protected" : "space");
            if (!(compact ? state.isAir() : state.canBeReplaced())
                    || !state.getFluidState().isEmpty() || state.hasBlockEntity()) return fail(player, "space");
        }

        if (compact) {
            var footprint = dungeon.footprint(template.get().save(new CompoundTag()));
            if (footprint.isEmpty()) return fail(player, "missing");
            String error = SmallDungeonPlacement.place(level, player, forward, dungeon, site,
                    template.get(), settings.setBoundingBox(bounds), footprint);
            if (error != null) return fail(player, error);
            ctx.getItemInHand().consume(1, player);
            player.displayClientMessage(Component.translatable("message.eotp_core." + dungeon.template() + ".ready"), true);
            return InteractionResult.CONSUME;
        }

        var boss = HymnBehemoth.TYPE.get().create(level);
        if (boss == null) return fail(player, "boss");
        BlockPos spawn = site.spawn();
        boss.moveTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, forward.getOpposite().toYRot(), 0);
        boss.setPersistenceRequired();
        if (!level.addFreshEntity(boss)) return fail(player, "boss");
        if (!template.get().placeInWorld(level, origin, origin, settings, level.getRandom(), Block.UPDATE_CLIENTS)) {
            boss.discard();
            return fail(player, "missing");
        }
        ctx.getItemInHand().consume(1, player);
        player.displayClientMessage(Component.translatable("message.eotp_core.hymn_dungeon.ready"), true);
        return InteractionResult.CONSUME;
    }

    private InteractionResult fail(Player player, String key) {
        if (!player.level().isClientSide) {
            String prefix = dungeon == null ? "message.eotp_core.hymn_dungeon." : "message.eotp_core.small_dungeon.";
            Component text = dungeon != null && key.equals("space")
                    ? Component.translatable(prefix + key, dungeon.height()) : Component.translatable(prefix + key);
            player.displayClientMessage(text, true);
        }
        return InteractionResult.FAIL;
    }
}
