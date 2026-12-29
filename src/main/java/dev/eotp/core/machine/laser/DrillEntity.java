package dev.eotp.core.machine.laser;

import dev.eotp.core.machine.processing.WorkCycle;
import dev.eotp.core.machine.processing.MachineOutputs;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.Comparator;
import java.util.UUID;

final class DrillEntity extends BlockEntity {
    static final int CAPACITY=16000;
    static final int MAX_ENERGY=50_000, ENERGY_PER_TICK=500;
    private static final Comparator<RecipeHolder<LaserDrillRecipe>> RECIPE_ORDER =
            Comparator.<RecipeHolder<LaserDrillRecipe>, Boolean>comparing(r -> r.value().lens().isEmpty())
                    .thenComparing(RecipeHolder::id);
    private BlockCapabilityCache<IFluidHandler, Direction> tankCache;
    int turn;
    private boolean bound,changing;
    private UUID targetId;
    private ResourceLocation recipeId,rolledFluid;
    ResourceLocation selectedFluid() { return rolledFluid; }
    final WorkCycle cycle = new WorkCycle();
    int duration,status;
    final class Battery extends net.neoforged.neoforge.energy.EnergyStorage {
        Battery(){super(MAX_ENERGY,MAX_ENERGY,0);}
        @Override public int receiveEnergy(int amount,boolean simulate){
            if(!bound || amount<=0)return 0;
            int accepted=super.receiveEnergy(amount,simulate);
            if(accepted>0 && !simulate)setChanged();
            return accepted;
        }
        void spend(){energy-=ENERGY_PER_TICK;setChanged();}
        void load(int amount){energy=Math.clamp(amount,0,MAX_ENERGY);}
    }
    final Battery battery=new Battery();
    // Read pre-145 pillar buffers only for migration into the actual tank.
    private FluidStack legacyFluid=FluidStack.EMPTY;
    private IFluidHandler tank() {
        if (level == null || !bound) return null;
        if (!(level instanceof ServerLevel server)) {
            return level.getCapability(Capabilities.FluidHandler.BLOCK,
                    LaserDrillStructure.tankPos(worldPosition, turn), null);
        }
        if (tankCache == null) {
            tankCache = BlockCapabilityCache.create(Capabilities.FluidHandler.BLOCK, server,
                    LaserDrillStructure.tankPos(worldPosition, turn), null);
        }
        return tankCache.getCapability();
    }
    int fluidAmount(){var tank=tank();return tank==null?0:tank.getFluidInTank(0).getAmount();}
    boolean isBound(){return level!=null && level.isClientSide ? opticsFormed : bound;}
    private boolean assemble(ServerLevel world,int direction){
        tankCache=null;
        turn=direction;changing=true;
        var placed=new java.util.ArrayList<DrillPart.Member>();
        boolean complete=false;
        try{
            for(var part:LaserDrillStructure.parts()){
                var where=LaserDrillStructure.worldPos(worldPosition,part.offset(),turn);
                if(LaserDrillStructure.retained(part,where,worldPosition))continue;
                var original=world.getBlockState(where);
                var entity=world.getBlockEntity(where);
                var saved=entity==null?null:entity.saveWithFullMetadata(world.registryAccess());
                if(!world.setBlock(where,FluidLaserDrill.PART.get().defaultBlockState(),Block.UPDATE_CLIENTS))return false;
                if(!(world.getBlockEntity(where) instanceof DrillPart.Member member)){
                    world.setBlock(where,original,Block.UPDATE_CLIENTS);
                    if(saved!=null && world.getBlockEntity(where)!=null)world.getBlockEntity(where).loadWithComponents(saved,world.registryAccess());
                    return false;
                }
                member.bind(worldPosition,original,saved);
                world.sendBlockUpdated(where,original,member.getBlockState(),Block.UPDATE_CLIENTS);
                placed.add(member);
            }
            bound=true;complete=true;setChanged();
            return true;
        }finally{
            if(!complete)for(var member:placed)member.restore(world);
            changing=false;
            for(var member:placed)world.invalidateCapabilities(member.getBlockPos());
            world.invalidateCapabilities(worldPosition);
        }
    }
    void disassemble(ServerLevel world,BlockPos broken){
        if(!bound || changing)return;
        tankCache=null;
        changing=true;bound=false;
        try{
            for(var part:LaserDrillStructure.parts()){
                var where=LaserDrillStructure.worldPos(worldPosition,part.offset(),turn);
                if(!where.equals(broken) && world.getBlockEntity(where) instanceof DrillPart.Member member && member.belongsTo(worldPosition))
                    member.restore(world);
            }
            status=0;reset();syncOptics(world,false,-1,false);setChanged();world.invalidateCapabilities(worldPosition);
        }finally{changing=false;}
    }
    private Block lastLens;
    // Optical state sent only on change. Live targets move using their normal entity packets.
    // Only the anchor is retained as a pillar. All other formed parts are DrillPart members.
    static final ModelProperty<Boolean> FORMED_ANCHOR = new ModelProperty<>();
    static final ModelData FORMED_DATA = ModelData.builder().with(FORMED_ANCHOR, true).build();
    boolean opticsFormed;

    @Override public ModelData getModelData() {
        return opticsFormed ? FORMED_DATA : ModelData.EMPTY;
    }
    int opticsTarget=-1;
    boolean opticsJar;
    private void syncOptics(ServerLevel world,boolean assembled,int entityId,boolean jar){
        if(opticsFormed==assembled && opticsTarget==entityId && opticsJar==jar)return;
        boolean changed = opticsFormed != assembled;
        opticsFormed=assembled;opticsTarget=entityId;opticsJar=jar;
        if(changed) invalidatePillars(world);
        world.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){
        CompoundTag tag=new CompoundTag();tag.putBoolean("Formed",opticsFormed);tag.putInt("Energy",battery.getEnergyStored());tag.putInt("TargetEntity",opticsTarget);
        tag.putBoolean("Jar",opticsJar);tag.putInt("Turn",turn);return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag,HolderLookup.Provider registries){
        boolean wasFormed = opticsFormed;
        opticsFormed=tag.getBoolean("Formed");battery.load(tag.getInt("Energy"));opticsTarget=tag.getInt("TargetEntity");opticsJar=tag.getBoolean("Jar");turn=tag.getInt("Turn")&3;
        if (wasFormed != opticsFormed && level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
    @Override public void onDataPacket(net.minecraft.network.Connection connection,ClientboundBlockEntityDataPacket packet,HolderLookup.Provider registries){
        handleUpdateTag(packet.getTag(),registries);
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    DrillEntity(BlockPos pos,BlockState state){super(FluidLaserDrill.ENTITY.get(),pos,state);}
    private void invalidatePillars(ServerLevel world) {
        for (int x=0;x<=4;x+=4) for (int z=0;z<=4;z+=4) for (int y=0;y<5;y++)
            world.invalidateCapabilities(worldPosition.offset(x,y,z));
    }
    @Override public void setRemoved() {
        tankCache=null;
        super.setRemoved();
        if(level instanceof ServerLevel server && opticsFormed) invalidatePillars(server);
    }
    void work(ServerLevel world,BlockPos pos) {
        boolean scan=(world.getGameTime()+pos.asLong())%10==0;
        if(!bound){
            if(!scan || !LaserDrillStructure.possibleOwner(world,pos))return;
            for(int direction=0;direction<4;direction++){
                if(LaserDrillStructure.formed(world,pos,direction,false) && assemble(world,direction))break;
            }
            if(!bound)return;
        }
        if(!world.hasChunksAt(pos,pos.offset(4,0,4)))return;
        if(scan && !LaserDrillStructure.formed(world,pos,turn,true)){disassemble(world,null);return;}
        var storage=tank();
        if(storage==null){disassemble(world,null);return;}
        if(!legacyFluid.isEmpty()){
            int moved=storage.fill(legacyFluid,FluidAction.EXECUTE);
            if(moved>0){legacyFluid.shrink(moved);setChanged();}
            if(!legacyFluid.isEmpty()){status=5;syncOptics(world,true,-1,false);return;}
        }
        var glass=LaserDrillStructure.lensState(world,pos);
        if(!glass.is(LaserDrillStructure.GLASS)){status=0;reset();syncOptics(world,false,-1,false);return;}
        boolean changedGlass=lastLens!=glass.getBlock();
        lastLens=glass.getBlock();
        if(!scan && !changedGlass && status!=3 && status!=4 && status!=8 && status!=5)return;
        var seat=LaserDrillStructure.target(pos);
        var target=LaserDrillStructure.findTarget(world,seat);
        if(target==null){status=1;reset();syncOptics(world,true,-1,false);return;}
        var recipes=world.getRecipeManager();
        RecipeHolder<?> holder=recipeId==null?null:recipes.byKey(recipeId).orElse(null);
        if(scan || changedGlass || holder==null || !(holder.value() instanceof LaserDrillRecipe last) || !last.accepts(target) || !last.acceptsLens(glass)){
            boolean supportsTarget = false;
            RecipeHolder<LaserDrillRecipe> best = null;
            for (var candidate : recipes.getAllRecipesFor(LaserDrillRecipe.TYPE.get())) {
                if (!candidate.value().accepts(target)) continue;
                supportsTarget = true;
                if (candidate.value().acceptsLens(glass)
                        && (best == null || RECIPE_ORDER.compare(candidate, best) < 0)) best = candidate;
            }
            holder = best;
            if (holder == null) {
                status = supportsTarget ? 7 : (target.jar() ? 6 : 2);
                reset();syncOptics(world,true,-1,false);return;
            }
        }
        var recipe=(LaserDrillRecipe)holder.value();
        if(!holder.id().equals(recipeId) || !target.entity().getUUID().equals(targetId)){
            cycle.clear();rolledFluid=null;targetId=target.entity().getUUID();recipeId=holder.id();setChanged();
        }
        duration=recipe.ticks();
        if(battery.getEnergyStored()<ENERGY_PER_TICK){status=8;syncOptics(world,true,-1,false);return;}
        status=target.jar()?4:3;
        if(!scan && cycle.ticks()+1>=duration && !LaserDrillStructure.formed(world,pos,turn,true)){disassemble(world,null);return;}
        {
            if(rolledFluid==null){
                var fluids=recipe.fluids();
                rolledFluid=BuiltInRegistries.FLUID.getKey(fluids.get(world.random.nextInt(fluids.size())));
                setChanged();
            }
            var chosen=BuiltInRegistries.FLUID.getOptional(rolledFluid);
            if(chosen.isEmpty() || !recipe.fluids().contains(chosen.get())){reset();syncOptics(world,true,-1,false);return;}
            var batch=new FluidStack(chosen.get(),recipe.amount());
            if(!MachineOutputs.fits(storage,batch)){status=5;syncOptics(world,true,-1,false);return;}
            if(cycle.advance(duration,1)){
                storage.fill(batch,FluidAction.EXECUTE);
                cycle.clear();rolledFluid=null;
            }
        }
        battery.spend(); // Persists both the spent FE and this tick’s progress.
        syncOptics(world,true,target.jar()?-1:target.entity().getId(),target.jar());
    }
    private void reset(){
        if(recipeId!=null || cycle.ticks()!=0){targetId=null;recipeId=null;rolledFluid=null;cycle.clear();duration=0;setChanged();}
    }
    protected void saveAdditional(CompoundTag n,HolderLookup.Provider r){
        super.saveAdditional(n,r);n.putBoolean("Bound",bound);n.putInt("Turn",turn);n.putInt("Energy",battery.getEnergyStored());
        if(!legacyFluid.isEmpty())n.put("LegacyFluid",legacyFluid.save(r));
        if(targetId!=null)n.putUUID("Target",targetId);
        if(recipeId!=null)n.putString("Recipe",recipeId.toString());
        if(rolledFluid!=null)n.putString("RolledFluid",rolledFluid.toString());
        n.putInt("Elapsed",cycle.ticks());
    }
    protected void loadAdditional(CompoundTag n,HolderLookup.Provider r){
        tankCache=null;
        super.loadAdditional(n,r);bound=n.getBoolean("Bound");turn=n.getInt("Turn")&3;battery.load(n.getInt("Energy"));
        if(n.contains("Output")){
            var old=new FluidTank(CAPACITY);old.readFromNBT(r,n.getCompound("Output"));legacyFluid=old.getFluid();
        }else legacyFluid=FluidStack.parseOptional(r,n.getCompound("LegacyFluid"));
        targetId=n.hasUUID("Target")?n.getUUID("Target"):null;recipeId=n.contains("Recipe")?ResourceLocation.tryParse(n.getString("Recipe")):null;
        rolledFluid=n.contains("RolledFluid")?ResourceLocation.tryParse(n.getString("RolledFluid")):null;
        cycle.restore(n.getInt("Elapsed"));
    }
}
