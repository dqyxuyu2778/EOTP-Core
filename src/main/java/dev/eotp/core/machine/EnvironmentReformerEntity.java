package dev.eotp.core.machine;
import dev.eotp.core.*;
import dev.eotp.core.storage.BiomeKey;
import appeng.api.config.Actionable;
import appeng.api.networking.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.util.AECableType;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import java.util.List;
public final class EnvironmentReformerEntity extends BlockEntity implements appeng.me.helpers.IGridConnectedBlockEntity,ConfigurableMachine {
    private IManagedGridNode node=createNode();
    private boolean destroyed;
    private CompoundTag nodeData=new CompoundTag();
    private BiomeKey target;
    private int radius=1,ticks;
    private long converted;
    private ReformerArea area;
    public EnvironmentReformerEntity(BlockPos p,BlockState s){super(MissionContent.REFORMER_ENTITY.get(),p,s);}
    private IManagedGridNode createNode(){return GridHelper.createManagedNode(this,(EnvironmentReformerEntity b,IGridNode n)->b.setChanged()).setInWorldNode(true).setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(4);}
    @Override public IManagedGridNode getMainNode(){return node;}
    @Override public IGridNode getGridNode(Direction side){return node.getNode();}
    @Override public IGridNode getActionableNode(){return node.getNode();}
    @Override public AECableType getCableConnectionType(Direction side){return AECableType.SMART;}
    @Override public void setOwner(Player p){node.setOwningPlayer(p);}
    @Override public void saveChanges(){setChanged();}
    @Override public void onLoad(){super.onLoad();if(destroyed){node=createNode();node.loadFromNBT(nodeData);destroyed=false;}GridHelper.onFirstTick(this,b->{if(!b.isRemoved()&&!b.node.isReady())b.node.create(b.level,b.worldPosition);});}
    private void destroy(){if(!destroyed){node.saveToNBT(nodeData);node.destroy();destroyed=true;}}
    @Override public void setRemoved(){destroy();super.setRemoved();}
    @Override public void onChunkUnloaded(){destroy();super.onChunkUnloaded();}
    @Override public AEKey markedKey(){return target;}
    @Override public boolean acceptsKey(AEKey k){return k instanceof BiomeKey b&&level!=null&&level.registryAccess().registryOrThrow(Registries.BIOME).containsKey(b.getId());}
    @Override public void mark(AEKey k){target=k instanceof BiomeKey b?b:null;setChanged();}
    @Override public int radius(){return radius;}
    @Override public void radius(int r){radius=Math.clamp(r,1,16);setChanged();}
    @Override public long storedAmount(){return converted;}
    @Override public String status(){return !node.isActive()?"offline":target==null?"no_mark":"reformer_ready";}
    public static void tick(Level l,BlockPos p,BlockState s,EnvironmentReformerEntity b){if(l instanceof ServerLevel sl&&++b.ticks>=100){b.ticks=0;b.convertOne(sl);}}
    public boolean convertOne(ServerLevel level) {
        if (target == null || !node.isActive()) return false;
        var grid = node.getGrid();
        if (grid == null) return false;
        var type = ResourceKey.create(Registries.BIOME, target.getId());
        var holder = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(type).orElse(null);
        if (holder == null) return false;

        var inventory = grid.getStorageService().getInventory();
        var action = IActionSource.ofMachine(this);
        if (inventory.extract(target, 1, Actionable.SIMULATE, action) != 1) return false;
        if (area == null || !area.matches(worldPosition, radius)) area = new ReformerArea(worldPosition, radius);

        var source = level.getChunkSource();
        var chunks = new LevelChunk[area.size()];
        int[] different = new int[chunks.length];
        int count = 0;
        for (int i = 0; i < chunks.length; i++) {
            if (area.mask(i) == 0 || !level.hasChunk(area.chunkX(i), area.chunkZ(i))) continue;
            var chunk = source.getChunkNow(area.chunkX(i), area.chunkZ(i));
            if (chunk == null) continue;
            chunks[i] = chunk;
            different[i] = ReformerArea.different(chunk.getSections(), area.mask(i), type);
            count += Integer.bitCount(different[i]);
        }
        if (count == 0) return false;

        var selected = area.select(different, level.random.nextInt(count));
        var chunk = chunks[selected.chunk()];
        if (inventory.extract(target, 1, Actionable.MODULATE, action) != 1) return false;
        var height = chunk.getHeightAccessorForGeneration();
        var sampler = source.randomState().sampler();
        for (int y = height.getMinSection(); y < height.getMaxSection(); y++) {
            ReformerArea.replace(chunk.getSection(chunk.getSectionIndexFromSectionY(y)), selected, type,
                holder, sampler, QuartPos.fromSection(chunk.getPos().x), QuartPos.fromSection(y),
                QuartPos.fromSection(chunk.getPos().z));
        }
        chunk.setUnsaved(true);
        source.chunkMap.resendBiomesForChunks(List.of(chunk));
        converted++;
        setChanged();
        return true;
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r){super.saveAdditional(tag,r);if(node.isReady())node.saveToNBT(nodeData);tag.put("ME",nodeData.copy());tag.putInt("Radius",radius);tag.putLong("Converted",converted);if(target!=null)tag.put("Target",target.toTagGeneric(r));}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r){super.loadAdditional(tag,r);nodeData=tag.getCompound("ME").copy();if(!destroyed)node.loadFromNBT(nodeData);radius=Math.clamp(tag.getInt("Radius"),1,16);converted=tag.getLong("Converted");var k=tag.contains("Target")?AEKey.fromTagGeneric(r,tag.getCompound("Target")):null;target=k instanceof BiomeKey b?b:null;}
}
