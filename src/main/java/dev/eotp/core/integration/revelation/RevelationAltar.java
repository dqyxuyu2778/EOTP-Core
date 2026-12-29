package dev.eotp.core.integration.revelation;

import dev.eotp.core.integration.revelation.RitualLogic.Phase;
import dev.eotp.core.EOTPCore;
import dev.latvian.mods.kubejs.block.entity.KubeBlockEntity;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.IItemHandler;

@EventBusSubscriber(modid=EOTPCore.MOD_ID)
public final class RevelationAltar {
    static final String[] METALS=RitualLogic.METALS.toArray(String[]::new);
    static final int[] FRAMES=RitualLogic.FRAMES;
    static final int[][] RING={{0,-3},{2,-2},{3,0},{2,2},{0,3},{-2,2},{-3,0},{-2,-2}};
    static final String ACTIVE="altar_ritual", DISPLAY="altar_display";
    static final ResourceLocation ALTAR=ResourceLocation.parse("kubejs:holystone_ritual_altar"),PEDESTAL=ResourceLocation.parse("kubejs:holystone_ritual_pedestal");
    private static final String LOCK="eotp_core:revelation_until";

    private static final Map<KubeBlockEntity,ItemStack> displays=new WeakHashMap<>();
    private static void feedback(ServerPlayer p,String key){if(p!=null)p.displayClientMessage(Component.translatable("ritual.eotp_core."+key),true);}
    static IItemHandler slot(Level level,BlockPos pos){return level.getCapability(Capabilities.ItemHandler.BLOCK,pos,Direction.UP);}
    private static void syncDisplay(KubeBlockEntity be,IItemHandler inv){
        var stack=inv.getStackInSlot(0);var old=displays.get(be);
        if(old!=null && ItemStack.matches(old,stack))return;
        displays.put(be,stack.copy());
        if(stack.isEmpty())be.data.remove(DISPLAY);else be.data.put(DISPLAY,stack.save(be.getLevel().registryAccess()));
        be.sync();
    }
    private static void syncConsumedOffering(ServerLevel world,BlockPos pos,IItemHandler slot){
        if(world.getBlockEntity(pos) instanceof KubeBlockEntity be){
            be.setChanged();
            syncDisplay(be,slot);
        }
    }
    private static void withdraw(ServerPlayer p,IItemHandler inv){
        var stack=inv.extractItem(0,1,false);
        if(!stack.isEmpty() && !p.getInventory().add(stack))p.drop(stack,false);
    }
    private record Inputs(List<IItemHandler> slots) implements RecipeInput {
        public int size(){return slots.size();}
        public ItemStack getItem(int i){return slots.get(i).getStackInSlot(0);}
        void consume(){for(var slot:slots)if(!slot.getStackInSlot(0).isEmpty())slot.extractItem(0,1,false);}
    }
    private static Inputs inputs(ServerLevel level,BlockPos pos){
        var all=new ArrayList<IItemHandler>();all.add(slot(level,pos));
        for(var offset:RING){
            var p=pos.offset(offset[0],0,offset[1]);
            if(!level.isLoaded(p)||!level.getBlockState(p).is(BuiltInRegistries.BLOCK.get(PEDESTAL)))return null;
            all.add(slot(level,p));
        }
        if(all.stream().anyMatch(s->s==null||s.getSlots()!=1))return null;
        return new Inputs(all);
    }
    static final String COMPARATOR="altar_comparator";
    static final String FILM="altar_revelation";
    private static final String FINISHED="altar_finished";
    private static final Set<KubeBlockEntity> MUTATING=Collections.newSetFromMap(new IdentityHashMap<>());
    static BlockPos member(BlockPos anchor,int i) {
        return i==0 ? anchor : anchor.offset(RING[i-1][0],0,RING[i-1][1]);
    }
    static boolean busy(KubeBlockEntity be) { return be.data.contains(ACTIVE)||be.data.contains(FILM); }

    static boolean occupiedByAltar(ServerLevel world,BlockPos pedestal){
        for(var d : RING){
            var at=pedestal.offset(-d[0],0,-d[1]);
            if(world.isLoaded(at) && world.getBlockState(at).getBlock() instanceof RitualAltarBlock
                    && world.getBlockEntity(at) instanceof KubeBlockEntity owner && busy(owner))return true;
        }
        return false;
    }

    @SubscribeEvent public static void activate(PlayerInteractEvent.RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND)return;
        var level=e.getLevel();var pos=e.getPos();var block=BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        if(!block.equals(ALTAR)&&!block.equals(PEDESTAL))return;
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));e.setCanceled(true);
        if(!(level instanceof ServerLevel world)||!(e.getEntity() instanceof ServerPlayer p)
                ||p.isSpectator()||!(world.getBlockEntity(pos) instanceof KubeBlockEntity be))return;
        var held=p.getMainHandItem();
        if(block.equals(ALTAR) && !p.isShiftKeyDown() && (held.isEmpty()||busy(be))){
            com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.openUI(p,pos);
            return;
        }
        var inv=slot(world,pos);if(inv==null)return;
        if(busy(be)||(block.equals(PEDESTAL)&&occupiedByAltar(world,pos))){feedback(p,"busy");return;}
        if(held.isEmpty() && block.equals(ALTAR) && RitualOutput.buffered(completed(be)))withdraw(p,output(be,world));
        else if(held.isEmpty())withdraw(p,inv);
        else if(inv.insertItem(0,held.copyWithCount(1),false).isEmpty() && !p.getAbilities().instabuild)held.shrink(1);
        syncDisplay(be,inv);
    }
    static RecipeHolder<AltarRecipe> find(Level world,String id){
        var key=ResourceLocation.tryParse(id);
        if(key==null)return null;
        var h=world.getRecipeManager().byKey(key).orElse(null);
        return h!=null && h.value() instanceof AltarRecipe recipe ? new RecipeHolder<>(key,recipe) : null;
    }
    private record Reading(Phase phase,String status,RevelationStructure.Form form,RecipeHolder<AltarRecipe> recipe,
                           Inputs inv,int mask,long start) {
        RitualLogic.Page page() {return recipe==null?RitualLogic.Page.CRAFT:recipe.value().page();}
        String id(){return recipe==null?"":recipe.id().toString();}
        int output(){return RitualLogic.comparator(phase,page());}
    }
    private static Reading read(ServerLevel world, KubeBlockEntity be, ServerPlayer viewer){
        var origin=be.getBlockPos();
        var form=RevelationStructure.match(world,origin);
        int mask=1;
        for(int i=1;i<=8;++i){
            var part=member(origin,i);
            if(world.isLoaded(part) && world.getBlockState(part).is(BuiltInRegistries.BLOCK.get(PEDESTAL)))mask|=1<<i;
        }
        if(busy(be)||be.data.contains(FINISHED)){
            var tag=be.data.getCompound(be.data.contains(ACTIVE)?ACTIVE:be.data.contains(FILM)?FILM:FINISHED);
            var h=find(world,tag.getString("recipe"));
            var phase=busy(be)?RitualLogic.running(world.getGameTime(),tag.getLong("start")):Phase.DONE;
            return new Reading(phase,phase.name().toLowerCase(Locale.ROOT),form,h,null,mask,tag.getLong("start"));
        }
        if(mask!=511)return new Reading(Phase.IDLE,"pedestals",form,null,null,mask,0);
        var inv=inputs(world,origin);
        if(inv==null)return new Reading(Phase.IDLE,"pedestals",form,null,null,mask,0);
        if(inv.getItem(0).isEmpty())return new Reading(Phase.IDLE,"center",form,null,inv,mask,0);
        // Match a multiset once, including repeated ingredients. A lower-tier valid match wins first.
        var holder=world.getRecipeManager().getAllRecipesFor(AltarRecipe.TYPE.get()).stream()
                .filter(h->h.value().matches(inv,world))
                .min(Comparator.<RecipeHolder<AltarRecipe>>comparingInt(h->h.value().tier())
                        .thenComparing(h->h.id().toString())).orElse(null);
        if(holder==null)return new Reading(Phase.IDLE,"offerings",form,null,inv,mask,0);
        var r=holder.value();
        String error=form.tier()<r.tier()?"tier":problem(world,origin,r,viewer);
        return new Reading(error==null?Phase.READY:Phase.IDLE,error==null?"ready":error,form,holder,inv,mask,0);
    }
    private static String problem(ServerLevel world,BlockPos pos,AltarRecipe r,ServerPlayer viewer){
        if(r.page()==RitualLogic.Page.REVEAL){
            if(viewer==null)return "manual";
            if(viewer.getPersistentData().getLong(LOCK)>world.getGameTime())return "locked";
            var adv=world.getServer().getAdvancements().get(r.result());
            if(adv==null)return "missing";
            return viewer.getAdvancements().getOrStartProgress(adv).isDone()?"known":null;
        }
        if(r.action().equals("summon") && world.getDifficulty()==Difficulty.PEACEFUL)return "peaceful";
        if(r.action().equals("block") && !world.isEmptyBlock(pos.above(2)))return "space";
        return available(world,pos,r,null)?null:"unavailable";
    }
    static String view(ServerPlayer player,KubeBlockEntity be) {
        if(be.isRemoved()||!(be.getLevel() instanceof ServerLevel world))return "";
        var r=read(world,be,player);
        var job=completed(be);
        int accessible=job!=null && RitualOutput.inCenter(job,slot(world,be.getBlockPos())) ? r.mask & ~1 : r.mask;
        return String.join("|",r.id(),r.status(),""+r.form.tier(),""+accessible,""+r.start);
    }
    private static void compare(ServerLevel world,KubeBlockEntity be,int value){
        if(be.data.getInt(COMPARATOR)==value)return;
        be.data.putInt(COMPARATOR,value);
        be.setChanged();
        world.updateNeighbourForOutputSignal(be.getBlockPos(),be.getBlockState().getBlock());
    }
    static void signal(ServerLevel world,BlockPos pos){
        if(world.getBlockEntity(pos) instanceof KubeBlockEntity be)start(world,be,null,null);
    }
    static void button(ServerPlayer player,KubeBlockEntity be,String expectedId){
        if(player.isSpectator()||expectedId==null||expectedId.isEmpty()||!(be.getLevel() instanceof ServerLevel world)
                ||world!=player.level()||world.getBlockEntity(be.getBlockPos())!=be)return;
        start(world,be,player,expectedId);
    }
    private static void start(ServerLevel world,KubeBlockEntity be,ServerPlayer player,String expectedId){
        if(busy(be)||be.data.contains(FINISHED)||be.isRemoved()||!MUTATING.add(be))return;
        try {
            var pos=be.getBlockPos();
            var state=read(world,be,player);
            if(!RitualLogic.canStart(state.phase,state.page(),player!=null,world.hasNeighborSignal(pos))
                    || (player!=null&&!state.id().equals(expectedId)))return;
            var r=state.recipe.value();
            var job=new CompoundTag();
            job.putString("recipe",state.id());job.putString("sigil",r.sigil());
            job.putString("result",r.result().toString());job.putString("action",r.action());
            job.putInt("formed",state.form.tier());job.putInt("turn",state.form.rotation().ordinal());
            job.putLong("start",world.getGameTime()+RevelationStructure.RAY_TICKS);
            job.putInt("duration",r.duration());
            if(r.sigil().equals("stormflash") || r.sigil().equals("festive")){
                int lit=0;
                for (int i=0;i<RING.length;i++) if(!state.inv.getItem(i+1).isEmpty())lit|=1<<i;
                job.putInt("offering_mask",lit);
            }
            if(player!=null)job.putUUID("owner",player.getUUID());
            if(r.page()==RitualLogic.Page.REVEAL){
                if(player==null)return;
                int i=RitualLogic.cinematic(r.sigil());
                var adv=world.getServer().getAdvancements().get(r.result());
                if(i<0||adv==null||!player.getAdvancements().award(adv,"quest_completed"))return;
                // Never set ACTIVE for these: the original player cinematic owns its rays and seal.
                be.data.put(FILM,job);
                consume(world,pos,state.inv);
                player.getPersistentData().putLong(LOCK,job.getLong("start")+r.duration());
                player.closeContainer();
                for(var viewer:world.players())
                    if(viewer==player||viewer.distanceToSqr(Vec3.atCenterOf(pos))<=48*48)
                        RitualStart.send(viewer,pos,i,viewer==player,state.form);
            }else{
                var aim=player==null ? world.getNearestPlayer(pos.getX()+.5,pos.getY(),pos.getZ()+.5,48,true):player;
                job.putFloat("bearing",aim==null?0:(float)Math.atan2(aim.getX()-pos.getX()-.5,aim.getZ()-pos.getZ()-.5));
                be.data.put(ACTIVE,job);
            }
            compare(world,be,RitualLogic.comparator(Phase.RAYS,state.page()));
            be.setChanged();be.sync();
        } finally { MUTATING.remove(be); }
    }
    private static void consume(ServerLevel world,BlockPos pos,Inputs inv){
        inv.consume();
        for(int i=0;i<=8;i++)syncConsumedOffering(world,member(pos,i),inv.slots.get(i));
    }
    private static boolean available(ServerLevel level,BlockPos pos,AltarRecipe r,ServerPlayer player){
        boolean ok=switch(r.action()){
            case "block" -> level.isInWorldBounds(pos.above(2)) && level.getWorldBorder().isWithinBounds(pos.above(2)) && level.isEmptyBlock(pos.above(2))
                && BuiltInRegistries.BLOCK.getOptional(r.result()).filter(b->!b.defaultBlockState().isAir()).isPresent();
            case "item" -> !new ItemStack(AltarRecipe.item(r.result())).isEmpty();
            case "summon" -> level.getDifficulty()!=Difficulty.PEACEFUL && BuiltInRegistries.ENTITY_TYPE.getOptional(r.result()).isPresent();
            default -> false;
        };
        if(!ok)feedback(player,"output_unavailable");return ok;
    }
    static CompoundTag completed(KubeBlockEntity be) {
        return be!=null && !be.isRemoved() && !busy(be) && be.data.contains(FINISHED)
                ? be.data.getCompound(FINISHED) : null;
    }

    static RitualOutput output(KubeBlockEntity be, ServerLevel world) {
        var pos=be.getBlockPos();
        return new RitualOutput(() -> completed(be), () -> slot(world,pos), world.registryAccess(), () -> {
            be.data.remove(FINISHED);
            be.setChanged();
            var inv=slot(world,pos);
            if(inv!=null)syncDisplay(be,inv);
            compare(world,be,0);
            be.sync();
        });
    }

    private static boolean held(ServerLevel world,BlockPos pos,CompoundTag output) {
        if(RitualOutput.buffered(output))return true;
        var result=ResourceLocation.tryParse(output.getString("result"));
        if(result==null)return false;
        if(output.getBoolean("in_slot"))return RitualOutput.inCenter(output,slot(world,pos));
        if(output.getString("action").equals("block"))return world.getBlockState(pos.above(2)).is(BuiltInRegistries.BLOCK.get(result));
        return world.getGameTime()<output.getLong("until");
    }
    public static void tick(Level level,BlockPos pos){
        if(!(level instanceof ServerLevel world)||!(world.getBlockEntity(pos) instanceof KubeBlockEntity be))return;
        long now=world.getGameTime();
        boolean refresh=(now+pos.asLong())%4==0;
        if(refresh){var inv=slot(world,pos);if(inv!=null)syncDisplay(be,inv);}
        if(!(be.getBlockState().getBlock() instanceof RitualAltarBlock)||MUTATING.contains(be))return;
        if(be.data.contains(FINISHED)){
            if(held(world,pos,be.data.getCompound(FINISHED)))return;
            be.data.remove(FINISHED);be.setChanged();be.sync();
            refresh=true;
        }
        if(!busy(be)){
            if(refresh){
                // Passive comparator refresh only. A held line never enqueues another craft.
                var inv=slot(world,pos);
                int signal=inv==null||inv.getStackInSlot(0).isEmpty()?0:read(world,be,null).output();
                compare(world,be,signal);
            }
            return;
        }
        boolean movie=be.data.contains(FILM);
        var job=be.data.getCompound(movie?FILM:ACTIVE);
        long start=job.getLong("start");
        if(!RitualLogic.elapsed(now,start,job.getInt("duration"))){
            compare(world,be,RitualLogic.comparator(RitualLogic.running(now,start),RitualLogic.page(job.getString("action"))));
            return;
        }
        if(!movie)for(int x:new int[]{-5,5})for(int z:new int[]{-5,5})if(!world.isLoaded(pos.offset(x,0,z)))return;
        if(!MUTATING.add(be))return;
        boolean done=false;
        try{
            done=movie||finish(world,pos,job);
        }finally{
            be.data.remove(movie?FILM:ACTIVE);
            if(done){
                job.putLong("until",now+RitualLogic.SUCCESS_TICKS);
                be.data.put(FINISHED,job);
            }
            compare(world,be,done?15:0);
            be.setChanged();be.sync();
            MUTATING.remove(be);
        }
    }
    private static boolean finish(ServerLevel world,BlockPos pos,CompoundTag job){
        var player=job.hasUUID("owner") && world.getPlayerByUUID(job.getUUID("owner")) instanceof ServerPlayer p?p:null;
        var h=find(world,job.getString("recipe"));
        var inputs=inputs(world,pos);
        if(h==null||inputs==null){feedback(player,"offerings");return false;}
        var r=h.value();
        if(!r.matches(inputs,world) || !job.getString("result").equals(r.result().toString())
                || !job.getString("action").equals(r.action()) || !job.getString("sigil").equals(r.sigil())
                || RevelationStructure.match(world,pos).tier()<r.tier()){feedback(player,"offerings");return false;}
        if(!available(world,pos,r,player))return false;
        if(r.action().equals("block")&&!world.setBlockAndUpdate(pos.above(2),BuiltInRegistries.BLOCK.get(r.result()).defaultBlockState()))return false;
        if(r.action().equals("summon")&&!summon(world,pos,r,player,job.getFloat("bearing")))return false;
        // Creative affects hand placement only. Every successful ritual consumes the altar's offerings.
        consume(world,pos,inputs);
        if(r.action().equals("item")){
            var center=inputs.slots().getFirst();
            RitualOutput.store(job,center,new ItemStack(AltarRecipe.item(r.result())),world.registryAccess());
            syncConsumedOffering(world,pos,center);
        }
        return true;
    }
    private static boolean summon(ServerLevel level,BlockPos pos,AltarRecipe r,ServerPlayer player,float bearing){
        boolean storm=r.sigil().equals("eots");
        var at=storm?pos.offset((int)Math.round(17*Math.sin(bearing)),12,(int)Math.round(17*Math.cos(bearing))):pos.above(2);
        var type=BuiltInRegistries.ENTITY_TYPE.get(r.result());
        var entity=type.spawn(level,at,MobSpawnType.TRIGGERED);
        if(!(entity instanceof Mob mob))return entity!=null;
        mob.setPersistenceRequired();
        try{
            if(storm){var start=mob.getClass().getDeclaredMethod("start");start.setAccessible(true);start.invoke(mob);}
            else if(r.result().getNamespace().equals("aether")){
                mob.getClass().getMethod("setBossFight",boolean.class).invoke(mob,true);
                if(r.sigil().equals("slider"))mob.getClass().getMethod("setAwake",boolean.class).invoke(mob,true);
            }
        }catch(ReflectiveOperationException ex){mob.discard();com.mojang.logging.LogUtils.getLogger().error("Cannot start ritual boss "+r.result(),ex);return false;}
        DungeonLootBag.markSummoned(mob);
        if(player!=null)mob.setTarget(player);
        return true;
    }
}

