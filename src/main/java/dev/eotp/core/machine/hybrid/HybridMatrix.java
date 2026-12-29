package dev.eotp.core.machine.hybrid;

import com.leclowndu93150.thaumaturge.api.casters.IInteractWithCaster;
import com.leclowndu93150.thaumaturge.api.items.IGogglesReadout;
import com.leclowndu93150.thaumaturge.content.blockentity.AbstractSyncedBlockEntity;
import com.leclowndu93150.thaumaturge.content.infusion.*;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.eotp.core.progression.mixin.OriginalMatrixAccess;
import thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import thaumicenergistics_ce.integration.ae2.AEssentiaKeyType;
import static dev.eotp.core.machine.hybrid.HybridStationBlock.Role;

public final class HybridMatrix extends AbstractSyncedBlockEntity implements IInteractWithCaster, IGogglesReadout {
    private final EssentiaSources sources;
    private HybridJob job;
    private MatrixEnvironment environment;
    private List<BlockPos> providers = List.of();
    private long nextSurvey, nextProviders;
    private int delay;
    private float stability = 25;
    private boolean clientActive;
    private int waiting = -1;

    HybridMatrix(BlockPos pos, BlockState state) {
        super(HybridInfusion.MATRIX_ENTITY.get(),pos,state);
        sources = new EssentiaSources(pos);
    }

    private static Component message(String key, Object... args) {
        return Component.translatable("eotp_core.hybrid."+key,args);
    }

    @Override public Vec3 readoutAnchor() { return Vec3.atCenterOf(worldPosition); }

    @Override public List<Component> readout() {
        return job != null || clientActive ? List.of(message("running",stabilityText())) : List.of();
    }
    private String stabilityText() { return String.format(Locale.ROOT,"%.1f",stability); }

    @Override public boolean onCasterRightClick(Level level, ItemStack wand, Player player, BlockPos pos, Direction side, InteractionHand hand) {
        if (level instanceof ServerLevel server) interact(server,player);
        return true;
    }

    boolean claims(BlockPos pos) {
        return job != null && (worldPosition.below(2).equals(pos) || job.stations.contains(pos));
    }

    private boolean loaded(ServerLevel server) {
        return server.hasChunksAt(worldPosition.offset(-8,-7,-8), worldPosition.offset(8,3,8));
    }

    private HybridPedestal core(ServerLevel server) {
        // MatrixEnvironment.validLocation hardcodes the vanilla BlockPedestal (final).
        var base = worldPosition.below(2);
        if (!(server.getBlockEntity(base) instanceof HybridPedestal center) || center.role != Role.CORE) return null;
        for (int dx=-1;dx<=1;dx+=2)
            for (int dz=-1;dz<=1;dz+=2)
                if (!(server.getBlockState(base.offset(dx,0,dz)).getBlock() instanceof BlockPillar)) return null;
        return center;
    }

    /** Walk only block entities, including not-yet-unpacked chunk NBT, without acquiring chunk tickets. */
    private List<BlockPos> nearby(ServerLevel server, int range, boolean supplies) {
        List<BlockPos> found = new ArrayList<>();
        int x = worldPosition.getX(), z = worldPosition.getZ();
        for (int cx=(x-range)>>4;cx<=(x+range)>>4;cx++) {
            for (int cz=(z-range)>>4;cz<=(z+range)>>4;cz++) {
                var chunk = server.getChunkSource().getChunkNow(cx,cz);
                if (chunk==null) continue;
                for (BlockPos p : chunk.getBlockEntitiesPos()) {
                    if (supplies) {
                        if (Math.abs(p.getX()-x)>range || Math.abs(p.getZ()-z)>range || Math.abs(p.getY()-worldPosition.getY())>range) continue;
                        if (chunk.getBlockState(p).is(HybridInfusion.PROVIDER.get())) found.add(p.immutable());
                    } else if (HybridJob.inRange(worldPosition,p) && chunk.getBlockState(p).getBlock() instanceof HybridStationBlock
                            && server.getBlockEntity(p) instanceof HybridPedestal stand
                            && stand.role!=Role.CORE && stand.occupied()) {
                        found.add(p.immutable());
                    }
                }
            }
        }
        found.sort(Comparator.<BlockPos>comparingDouble(p -> p.distSqr(worldPosition)).thenComparing(BlockPos::compareTo));
        return found;
    }

    private record Setup(HybridPedestal core, List<HybridPedestal> stands, HybridRecipe.Input input) {
        void finish(HybridRecipe recipe, int[] drains) {
            int fluid = 0;
            for (HybridPedestal stand : stands) stand.consume(stand.role==Role.FLUID ? drains[fluid++] : 0);
            core.finish(recipe);
        }
    }

    private Setup setup(ServerLevel server, HybridPedestal core, List<BlockPos> positions, boolean starting) {
        if (core == null || core.hasOutput() || core.getItem().getCount()!=1
                || (starting ? core.reserved() : !core.heldBy(worldPosition))) return null;
        List<HybridPedestal> stands = new ArrayList<>();
        List<ItemStack> items = new ArrayList<>();
        List<FluidStack> fluids = new ArrayList<>();
        for (BlockPos pos : positions) {
            if (!(server.getBlockEntity(pos) instanceof HybridPedestal stand)
                    || (starting ? stand.reserved() : !stand.heldBy(worldPosition))) return null;
            if (stand.role == Role.ITEM && stand.getItem().getCount()==1) items.add(stand.getItem());
            else if (stand.role == Role.FLUID && !stand.liquid().isEmpty()) fluids.add(stand.liquid());
            else return null;
            stands.add(stand);
        }
        return new Setup(core,stands,new HybridRecipe.Input(core.getItem(),items,fluids));
    }

    void interact(ServerLevel server, Player player) {
        if (job != null && player.isShiftKeyDown()) {
            abort(server);
            player.displayClientMessage(message("stopped"),true);
        } else if (job != null) {
            if (job.ordinary != null) {
                var aspects = job.ordinary.work.essentia().entries();
                if (waiting>=0 && waiting<aspects.size()) {
                    var aspect = aspects.get(waiting);
                    var name = aspect.aspect().unwrapKey().map(k -> AEssentiaKey.of(k.location()).getDisplayName())
                            .orElse(Component.literal("?"));
                    player.displayClientMessage(message("waiting",name,aspect.amount(),stabilityText()),true);
                } else player.displayClientMessage(message("running",stabilityText()),true);
                return;
            }
            var recipe = current(server);
            if (recipe != null && waiting >= 0 && waiting < recipe.costs().size()) {
                var cost = recipe.costs().get(waiting);
                var key = cost.key();
                player.displayClientMessage(message("waiting",key==null ? cost.kind().getSerializedName() :
                        key.getDisplayName(),cost.displayDue(job.due(waiting)),stabilityText()),true);
            } else player.displayClientMessage(message("running",stabilityText()),true);
        } else player.displayClientMessage(start(server,player),true);
    }

    private Component start(ServerLevel server, Player player) {
        if (!loaded(server)) return message("structure");
        var center = core(server);
        if (center==null) return message("structure");
        if (center.hasOutput()) return message("ready");
        if (center.getItem().isEmpty()) return message("no_recipe");
        var positions = nearby(server,8,false);
        var setup = setup(server,center,positions,true);
        if (setup==null) return message("no_recipe");
        var holder = server.getRecipeManager().getRecipeFor(HybridRecipe.TYPE.get(),setup.input(),server).orElse(null);
        if (holder!=null) {
            var recipe = holder.value();
            for (var cost : recipe.costs()) {
                if (!HybridCost.permitted(cost.key()) || (cost.kind()==HybridCost.Kind.ASPECT &&
                        AEssentiaKeyType.aspectOf(server,cost.id().orElseThrow())==null))
                    return message("invalid",cost.id().map(Object::toString).orElse(cost.kind().getSerializedName()));
            }
            survey(server);
            job = HybridJob.start(holder.id(),recipe,positions,environment.costMult(),server.registryAccess());
        } else {
            var input = NativeInfusion.input(setup.input());
            if (input==null) return message("no_recipe");
            var match = InfusionRecipeMatcher.find(server,player,input);
            if (match==null) return message("no_recipe");
            if (match.locked()) return NativeInfusion.locked(server,match);
            survey(server);
            var work = OriginalMatrixAccess.eotp$makeJob(match.recipe(),input,environment,player,server);
            var ordinary = NativeInfusion.start(match.recipe(),work,input,server.registryAccess());
            if (ordinary==null) return message("no_recipe");
            job = HybridJob.ordinary(match.holder().id(),positions,ordinary);
        }
        center.claim(worldPosition);
        setup.stands().forEach(s -> s.claim(worldPosition));
        sources.invalidate();
        nextProviders = 0;
        waiting = -1;
        delay = 0;
        server.playSound(null,worldPosition,TTSounds.CRAFTSTART.get(),SoundSource.BLOCKS,.5f,1);
        setChangedAndSync();
        return message("start");
    }

    private HybridRecipe current(ServerLevel server) {
        var holder = server.getRecipeManager().byKey(job.id).orElse(null);
        if (holder==null || !(holder.value() instanceof HybridRecipe recipe) || !job.matches(recipe,server.registryAccess())) return null;
        return recipe;
    }

    private void survey(ServerLevel server) {
        environment = MatrixEnvironment.survey(server,worldPosition);
        nextSurvey = server.getGameTime()+100;
    }

    private long supply(ServerLevel server, HybridCost cost, long due, int interval) {
        if (nextProviders <= server.getGameTime()) {
            providers = nearby(server,12,true);
            nextProviders = server.getGameTime()+40;
        }
        for (BlockPos pos : providers) {
            if (!server.hasChunkAt(pos) || !(server.getBlockEntity(pos) instanceof HybridProvider provider)) continue;
            long paid = provider.supply(cost,due);
            if (paid>0) {
                HybridStreams.transfer(server,provider,worldPosition,cost,paid,due,interval);
                return paid;
            }
        }
        return 0;
    }

    private long pay(ServerLevel server, HybridCost cost, int index, int interval) {
        if (cost.kind()!=HybridCost.Kind.ASPECT) return supply(server,cost,job.due(index),interval);
        // The native resolver chooses between jars, Thaumic Energistics and our own IAspectSource.
        var aspect = AEssentiaKeyType.aspectOf(server,cost.id().orElseThrow());
        if (aspect!=null && sources.drain(server,aspect,job.due(index)>1 ? interval : 0)) return 1;
        stability = Math.max(-100,stability-.25f);
        return 0;
    }

    // A native matrix tries the next aspect if the first source is dry.
    private boolean drawOrdinary(ServerLevel server, int interval) {
        var work = job.ordinary.work;
        var entries = work.essentia().entries();
        waiting = -1;
        for (int i=0;i<entries.size();i++) {
            var aspect = entries.get(i);
            if (aspect.amount()<=0) continue;
            if (sources.drain(server,aspect.aspect(),aspect.amount()>1 ? interval : 0)) {
                work.setEssentia(work.essentia().reduce(aspect.aspect(),1));
                waiting = -1;
                return true;
            }
            if (waiting<0) waiting=i;
            stability = Math.max(-100,stability-.25f);
        }
        return waiting>=0;
    }

    private void stream(ServerLevel server, BlockPos from) {
        var end = worldPosition.getCenter().add(0,-.85,0);
        var delta = from.getCenter().add(0,.55,0).subtract(end);
        server.sendParticles(ParticleTypes.ENCHANT,end.x,end.y,end.z,0,delta.x,delta.y,delta.z,1);
    }

    static float loss(float stability, int instability) {
        return instability/(stability>12.5f ? 5f : stability>=0 ? 6f : stability>-25f ? 7f : 8f);
    }

    void tick(ServerLevel server) {
        if (job == null && stability >= 25) return;
        if (delay > 0) { delay--; return; }
        if (!loaded(server)) { delay=19; return; }
        if (environment == null || nextSurvey <= server.getGameTime()) survey(server);
        int interval = Math.max(1,environment.cycleTime()/2);
        if (job == null) {
            delay = Math.max(5,interval)-1;
            if (core(server)!=null) {
                stability = Math.min(25,stability+Math.max(.1f,environment.stabilityReplenish()));
                setChanged();
            } else delay=99;
            return;
        }
        delay=interval-1;
        var center = core(server);
        if (center==null) { abort(server); return; }
        var setup = setup(server,center,job.stations,false);
        NativeInfusion ordinary = job.ordinary;
        HybridRecipe recipe = null;
        int[] drains;
        int instability;
        boolean wrongCatalyst;
        if (ordinary==null) {
            recipe = current(server);
            if (recipe==null) { abort(server); return; }
            drains = setup == null ? null : recipe.plan(setup.input());
            instability = recipe.instability();
            wrongCatalyst = !recipe.catalyst().test(center.getItem());
        } else {
            var actual = server.getRecipeManager().byKey(job.id).orElse(null);
            if (actual==null || setup==null || !ordinary.matches(actual.value(),setup.input(),server)) {
                abort(server);
                return;
            }
            drains = new int[0];
            instability = ordinary.work.instability();
            wrongCatalyst = false;
        }
        var rng = server.getRandom();
        stability = Mth.clamp(stability - rng.nextFloat()*loss(stability,instability)
                + environment.stabilityReplenish(),-100f,25f);
        if (wrongCatalyst || (stability<0 && rng.nextInt(1500)<=-stability)) {
            InstabilityEvents.trigger(server,worldPosition,new ArrayList<>(job.stations),stability);
            stability = Math.min(25,stability + 5 + rng.nextFloat()*5);
            if (drains==null || job==null) abort(server);
            else setChangedAndSync();
            return;
        }
        if (drains==null) { abort(server); return; }
        if (ordinary!=null && drawOrdinary(server,interval)) {
            setChangedAndSync();
            return;
        }
        int index = job.next();
        if (index >= 0) {
            var cost = recipe.costs().get(index);
            long debited = pay(server,cost,index,interval);
            if (debited>0) job.paid(index,debited);
            waiting = job.due(index)==0 ? -1 : index;
        } else if (job.hasNextStand()) {
            var p = job.nextStand();
            stream(server,p);
            InfusionFx.pedestalBamf(server,p);
        } else {
            // Resolve the entire physical recipe again before committing both outputs on this server tick.
            if (ordinary!=null) ordinary.finish(server,worldPosition,center,setup.stands());
            else setup.finish(recipe,drains);
            InfusionFx.pedestalBamf(server,center.getBlockPos());
            server.playSound(null,worldPosition,TTSounds.WAND.get(),SoundSource.BLOCKS,.5f,1);
            release(server);
        }
        setChangedAndSync();
    }

    void abort(ServerLevel server) {
        if (job==null) return;
        release(server);
        server.playSound(null,worldPosition,TTSounds.CRAFTFAIL.get(),SoundSource.BLOCKS,.5f,1);
        setChangedAndSync();
    }
    private void release(ServerLevel server) {
        List<BlockPos> positions = new ArrayList<>(job.stations);
        positions.add(worldPosition.below(2));
        job = null;
        providers = List.of();
        waiting = -1;
        sources.invalidate();
        for (var pos : positions) {
            if (server.hasChunkAt(pos) && server.getBlockEntity(pos) instanceof HybridPedestal stand) stand.release(worldPosition);
        }
    }

    @Override protected void writeClientData(CompoundTag tag, HolderLookup.Provider regs) {
        tag.putFloat("Stability",stability);
        tag.putBoolean("Active",job!=null);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider regs) {
        super.saveAdditional(tag,regs);
        tag.putFloat("Stability",stability);
        if (job!=null) tag.put("HybridJob",job.save(regs));
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider regs) {
        super.loadAdditional(tag,regs);
        stability = tag.contains("Stability") ? Mth.clamp(tag.getFloat("Stability"),-100,25) : 25;
        clientActive = tag.getBoolean("Active");
        job = tag.contains("HybridJob") ? HybridJob.load(tag.getCompound("HybridJob"),worldPosition,regs) : null;
        environment = null;
        nextProviders = 0;
        waiting = -1;
    }
}
