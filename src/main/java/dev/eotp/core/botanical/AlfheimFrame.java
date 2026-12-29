package dev.eotp.core.botanical;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import velrondevs.botania.api.state.enums.AlfheimPortalState;
import velrondevs.botania.common.block.block_entity.AlfheimPortalBlockEntity;

/** The bottom centre is always Botania's existing portal core. The four corners may be empty. */
public final class AlfheimFrame {
    public static final ResourceLocation SOLAR_BLOCK = ResourceLocation.parse("eternal_starlight:blazing_starcore_block");
    static final ResourceLocation CRATAEGIUM_BLOCK = ResourceLocation.parse("kubejs:crataegium_block");

    public interface Access {
        AlfheimFrame eotp$currentFrame();
    }
    public record Part(int x, int y, boolean lit) {}
    public static final List<Part> PARTS = List.of(
            new Part(-1,0,false), new Part(1,0,false),
            new Part(-2,1,false), new Part(2,1,false),
            new Part(-2,2,true),  new Part(2,2,true),
            new Part(-2,3,false), new Part(2,3,false),
            new Part(-1,4,false), new Part(0,4,true), new Part(1,4,false));
    private final AlfheimPortalState axis;
    private final List<AlfheimTrade> trades;
    private final ResourceLocation id;
    private final List<BlockPos> parts;
    private final List<BlockPos> offsets;
    private final BlockPos center;

    private AlfheimFrame(BlockPos origin, AlfheimPortalState axis, RecipeHolder<AlfheimTrade> first,
                          List<RecipeHolder<AlfheimTrade>> all) {
        this.axis = axis;
        this.center = origin;
        this.id = first.id();
        this.trades = all.stream().map(RecipeHolder::value).filter(t -> t.gate().equals(first.value().gate())).toList();
        this.parts = PARTS.stream().map(p -> offset(origin, axis, p.x, p.y, 0)).toList();
        this.offsets = gate().positions().stream().map(p -> offset(origin, axis,p.getX(),p.getY(),p.getZ())).toList();
    }
    public static BlockPos offset(BlockPos center, AlfheimPortalState axis, int x, int y, int z) {
        return axis == AlfheimPortalState.ON_X ? center.offset(-z,y,x) : center.offset(x,y,z);
    }
    public ResourceLocation id() { return id; }
    public AlfheimTrade.Gate gate() { return trades.getFirst().gate(); }
    public List<AlfheimTrade> trades() { return trades; }
    public AlfheimPortalState axis() { return axis; }
    public List<BlockPos> offsets() { return offsets; }

    public static AlfheimFrame find(AlfheimPortalBlockEntity core, AlfheimPortalState old) {
        var level = core.getLevel();
        if (level == null) return null;
        var holders = level.getRecipeManager().getAllRecipesFor(BotanicalContent.ALFHEIM_TYPE.get());
        for (var h : holders) {
            for (var axis : AXES) {
                if (old != AlfheimPortalState.OFF && old != axis) continue;
                var origin = core.getBlockPos();
                var first = offset(origin, axis,-1,0,0);
                if (!level.hasChunkAt(first) || !h.value().gate().frame().plain().test(level.getBlockState(first))) continue;
                var candidate = new AlfheimFrame(origin,axis,h,holders);
                if (candidate.valid(level)) return candidate;
            }
        }
        return null;
    }
    private static final AlfheimPortalState[] AXES = {AlfheimPortalState.ON_Z,AlfheimPortalState.ON_X};
    public boolean valid(Level level) {
        for (int i = 0; i < PARTS.size(); ++i) {
            var pos = parts.get(i);
            if (!level.hasChunkAt(pos) || !gate().frame().support(PARTS.get(i).lit).test(level.getBlockState(pos))) return false;
        }
        for (int x=-1; x<=1; ++x) for (int y=1; y<=3; ++y) {
            var pos = offset(center,axis,x,y,0);
            if (!level.hasChunkAt(pos) || !level.isEmptyBlock(pos)) return false;
        }
        return true;
    }

    public record Swap(BlockPos pos, BlockState from, BlockState to) {}
    public Optional<List<Swap>> plan(Level level, AlfheimTrade trade) {
        if (trade.change().isEmpty()) return Optional.of(List.of());
        var swaps = new ArrayList<Swap>();
        for (int i=0; i<PARTS.size(); ++i) {
            var to = trade.change().get().at(PARTS.get(i).lit);
            if (to.isEmpty()) continue;
            var pos = parts.get(i);
            if (!level.hasChunkAt(pos) || level.getBlockEntity(pos) != null) return Optional.empty();
            var current = level.getBlockState(pos);
            if (current != to.get()) swaps.add(new Swap(pos, current, to.get()));
        }
        return Optional.of(swaps);
    }
    /** No neighbour callbacks until the complete set has been accepted. */
    public static boolean replace(Level level, List<Swap> changes) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;
        int updated = 0;
        for (Swap swap : changes) {
            if (level.getBlockState(swap.pos) != swap.from || !level.setBlock(swap.pos, swap.to, flags)) {
                while (updated > 0) {
                    Swap undo = changes.get(--updated);
                    level.setBlock(undo.pos, undo.from, flags);
                }
                return false;
            }
            ++updated;
        }
        return true;
    }
}
