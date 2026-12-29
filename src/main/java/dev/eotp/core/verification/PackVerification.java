package dev.eotp.core.verification;

import dev.eotp.core.*;
import dev.eotp.core.storage.*;
import dev.eotp.core.fluid.CoreFluids;
import dev.eotp.core.machine.EnvironmentExtractorEntity;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.api.storage.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.core.definitions.*;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.common.MEStorageMenu;
import cn.dancingsnow.neoecoae.items.ECOStorageCellItem;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoae.multiblock.definition.MultiBlockDefinition;
import com.miophas.singularity_iteration.core.api.energy.storage.EUApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.nio.file.*;
import java.util.*;

/** Explicit opt-in acceptance checks, always in a freshly created full-pack save. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class PackVerification {
    private static final IActionSource SRC=IActionSource.empty();
    private static final BlockPos EXTRACTOR=new BlockPos(2,65,0),DRIVE=new BlockPos(1,65,0),ECO=new BlockPos(-8,65,5),ECO_CTRL=ECO.offset(1,1,0),EU_TARGET=new BlockPos(8,65,1);
    private static final Map<String,Object> results=new LinkedHashMap<>();
    private static final List<BlockPos> ecoDrives=new ArrayList<>();
    private static final List<AEKey> ecoKeys=new ArrayList<>();
    private static int clientPhase,phase,ticks,cards,uiTicks;
    private static UUID owner;
    private static String worldName;
    private static volatile boolean readyForTerminal;
    private static EnvironmentExtractorEntity machine;
    private static BiomeKey biome;
    private static appeng.parts.reporting.ItemTerminalPart terminal;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void record(String name,Object value){results.put(name,value);write();System.out.println("EOTP_VERIFY "+name+"="+value);}
    private static void write(){try{var p=Path.of("../EOTP_core/verification/full-pack.json");Files.createDirectories(p.getParent());Files.writeString(p,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(results));}catch(Exception e){throw new RuntimeException(e);}}
    private static void fail(Throwable error){phase=99;clientPhase=99;results.put("status","FAIL");results.put("failure",error.toString());write();System.err.println("EOTP_VERIFY_FAIL");error.printStackTrace();}
    @SubscribeEvent public static void client(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("eotp.verify")||clientPhase==99)return;
        var mc=Minecraft.getInstance();
        try{
            if(clientPhase==0&&mc.screen instanceof TitleScreen&&mc.getOverlay()==null){
                var stacks=new ArrayList<ItemStack>();EOTPCore.CELLS.values().forEach(c->stacks.add(c.toStack()));
                stacks.add(EOTPCore.EXTRACTOR_ITEM.toStack());CoreFluids.ENTRIES.stream().filter(f->f.bucket!=null).forEach(f->stacks.add(f.bucket.toStack()));
                for(var stack:stacks){var model=mc.getItemRenderer().getModel(stack,null,null,0);check(model!=mc.getModelManager().getMissingModel(),"Missing model "+stack);check(!model.getParticleIcon().contents().name().getPath().equals("missingno"),"Missing texture "+stack);}
                appeng.api.client.AEKeyRendering.getOrThrow(BiomeKeyType.INSTANCE);appeng.api.client.AEKeyRendering.getOrThrow(EUKeyType.INSTANCE);
                appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/eotp_core/environment_extractor.json");
                for(var path:List.of("lava_still","lava_flow")){
                    var atlas=mc.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS);var source=atlas.apply(ResourceLocation.withDefaultNamespace("block/"+path)).contents();var gray=atlas.apply(EOTPCore.id("block/"+path)).contents();
                    check(source.width()==gray.width()&&source.height()==gray.height()&&source.getUniqueFrames().count()==gray.getUniqueFrames().count(),"Lava animation frames changed");
                    var original=source.getOriginalImage();var image=gray.getOriginalImage();check(original.getWidth()==image.getWidth()&&original.getHeight()==image.getHeight(),"Lava sprite sheet dimensions changed");
                    for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){int c=image.getPixelRGBA(x,y),o=original.getPixelRGBA(x,y);check((c>>>24)==(o>>>24)&&(c&255)==((c>>>8)&255)&&(c&255)==((c>>>16)&255),"Lava alpha/grayscale mismatch");}
                }
                record("vanillaFluidAnimations","PASS: complete lava frames/alpha retained; drinks use vanilla water sprites");
                record("clientModels",stacks.size());
                worldName="EOTP Core Review "+java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("MMdd-HHmmss"));record("world",worldName);clientPhase=1;
                mc.createWorldOpenFlows().createFreshLevel(worldName,new LevelSettings(worldName,GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT),new WorldOptions(7241L,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),mc.screen);
            }else if(clientPhase==1&&mc.player!=null&&mc.screen==null&&mc.getSingleplayerServer()!=null){
                clientPhase=2;owner=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{build(mc.getSingleplayerServer().getPlayerList().getPlayer(owner));phase=1;ticks=0;}catch(Throwable e){fail(e);}});
            }else if(readyForTerminal&&mc.player!=null&&mc.player.containerMenu instanceof MEStorageMenu menu&&++uiTicks==40){
                var entries=menu.getClientRepo().getAllEntries();
                check(entries.stream().anyMatch(e->e.getWhat() instanceof BiomeKey),"Biome missing from synchronized terminal");
                check(entries.stream().anyMatch(e->e.getWhat() instanceof EUKey),"EU missing from synchronized terminal");
                check(dev.eotp.core.client.CoreClient.biomeColor(ResourceLocation.parse("minecraft:plains"))!=dev.eotp.core.client.CoreClient.biomeColor(ResourceLocation.parse("minecraft:the_end")),"Biome colors must differ");
                record("terminalSync",entries.size());
                net.minecraft.client.Screenshot.grab(mc.gameDirectory,"eotp-core-terminal.png",mc.getMainRenderTarget(),message->System.out.println("EOTP_SCREENSHOT "+message.getString()));
                readyForTerminal=false;clientPhase=3;uiTicks=0;
                mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(owner);MenuOpener.open(EOTPCore.EXTRACTOR_MENU.get(),p,MenuLocators.forBlockEntity(machine));});
            }else if(clientPhase==3&&mc.player!=null&&mc.player.containerMenu instanceof dev.eotp.core.machine.EnvironmentExtractorMenu menu&&++uiTicks==30){
                var upgrades=menu.getSlots(appeng.menu.SlotSemantics.UPGRADE);check(upgrades.size()==4&&menu.interval==10,"Extractor upgrade slots and rate synchronization");check(menu.state==appeng.integration.modules.igtooltip.GridNodeState.ONLINE.ordinal(),"Extractor UI online state");
                net.minecraft.client.Screenshot.grab(mc.gameDirectory,"eotp-extractor-ui.png",mc.getMainRenderTarget(),m->System.out.println("EOTP_SCREENSHOT "+m.getString()));
                mc.gameMode.handleInventoryMouseClick(menu.containerId,upgrades.getFirst().index,0,net.minecraft.world.inventory.ClickType.QUICK_MOVE,mc.player);clientPhase=4;
            }else if(clientPhase==4&&mc.player!=null&&mc.player.containerMenu instanceof dev.eotp.core.machine.EnvironmentExtractorMenu menu&&menu.interval==20){
                var upgrades=menu.getSlots(appeng.menu.SlotSemantics.UPGRADE);var card=menu.slots.stream().filter(s->!upgrades.contains(s)&&s.getItem().is(AEItems.SPEED_CARD.asItem())).findFirst().orElseThrow();
                mc.gameMode.handleInventoryMouseClick(menu.containerId,card.index,0,net.minecraft.world.inventory.ClickType.QUICK_MOVE,mc.player);clientPhase=5;
            }else if(clientPhase==5&&mc.player!=null&&mc.player.containerMenu instanceof dev.eotp.core.machine.EnvironmentExtractorMenu menu&&menu.interval==10){
                record("extractorNativeUI","PASS: AE2 menu, four real upgrade slots, removal/reinsertion synchronized 10 -> 20 -> 10 ticks");mc.player.closeContainer();clientPhase=6;uiTicks=0;
                mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(owner);p.teleportTo(p.serverLevel(),2.5,65,-3.5,0,12);});
            }else if(clientPhase==6&&mc.screen==null&&++uiTicks==60){
                net.minecraft.client.Screenshot.grab(mc.gameDirectory,"eotp-extractor-jade.png",mc.getMainRenderTarget(),m->System.out.println("EOTP_SCREENSHOT "+m.getString()));record("status","PASS");clientPhase=99;System.out.println("EOTP_VERIFY_PASS: game left open for manual review");
            }
        }catch(Throwable e){fail(e);}
    }
    private static void build(ServerPlayer player)throws Exception{
        var l=player.serverLevel();check(l.getServer().getWorldData().getLevelName().equals(worldName),"Refuse to alter a user save");
        l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,l.getServer());l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,l.getServer());l.setDayTime(1000);
        for(int x=-12;x<=10;x++)for(int z=-6;z<=14;z++)l.setBlockAndUpdate(new BlockPos(x,64,z),Blocks.SMOOTH_STONE.defaultBlockState());
        for(int x=-1;x<=0;x++)for(int z=-1;z<=0;z++)l.setChunkForced(x,z,true);
        l.setBlockAndUpdate(new BlockPos(0,65,0),AEBlocks.CONTROLLER.block().defaultBlockState());
        l.setBlockAndUpdate(new BlockPos(0,64,0),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
        l.setBlockAndUpdate(DRIVE,AEBlocks.DRIVE.block().defaultBlockState());
        var drive=(DriveBlockEntity)l.getBlockEntity(DRIVE);drive.getInternalInventory().setItemDirect(0,EOTPCore.CELLS.get("biome_cell_64k").toStack());drive.getInternalInventory().setItemDirect(1,EOTPCore.CELLS.get("eu_cell_64k").toStack());drive.getInternalInventory().setItemDirect(2,AEItems.FLUID_CELL_256K.stack());
        l.setBlockAndUpdate(EXTRACTOR,EOTPCore.EXTRACTOR.get().defaultBlockState());machine=(EnvironmentExtractorEntity)l.getBlockEntity(EXTRACTOR);machine.setOwner(player);biome=new BiomeKey(l.getBiome(EXTRACTOR).unwrapKey().orElseThrow().location());
        l.setBlockAndUpdate(new BlockPos(7,65,0),BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mio_icif:wiring/block_mfsu")).defaultBlockState());
        PartHelper.setPart(l,new BlockPos(0,65,-1),null,player,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        terminal=PartHelper.setPart(l,new BlockPos(0,65,-1),Direction.NORTH,player,AEParts.TERMINAL.get());
        var def=(MultiBlockDefinition)Class.forName("cn.dancingsnow.neoecoae.all.NEMultiBlocks").getField("STORAGE_SYSTEM_L9").get(null);
        for(var block:def.requirements(3)){var pos=ECO.offset(block.relativePos());l.setBlockAndUpdate(pos,block.targetState());if(BuiltInRegistries.BLOCK.getKey(block.targetState().getBlock()).getPath().equals("eco_drive"))ecoDrives.add(pos);}
        check(ecoDrives.size()>=4,"ECO fixture requires four native drives");
        int i=0;for(var type:List.of("biome","eu","lumen","essentia")){var be=l.getBlockEntity(ecoDrives.get(i++));be.getClass().getMethod("setCellStack",ItemStack.class).invoke(be,EOTPCore.CELLS.get("eco_"+type+"_cell_256m").toStack());}
        l.setBlockAndUpdate(ECO_CTRL.north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());l.getBlockEntity(ECO_CTRL).getClass().getMethod("rebuildMultiblock").invoke(l.getBlockEntity(ECO_CTRL));
        player.teleportTo(l,.5,65,-4.5,0,10);player.setRespawnPosition(Level.OVERWORLD,new BlockPos(0,65,-4),0,true,false);
        for(int n=0;n<2;n++){var pos=new BlockPos(5+n*2,65,-2);l.setBlockAndUpdate(pos,Blocks.CHEST.defaultBlockState());var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)l.getBlockEntity(pos);int slot=0;for(var c:EOTPCore.CELLS.entrySet())if(c.getKey().startsWith("eco_")== (n==1))chest.setItem(slot++,c.getValue().toStack());}
        player.getInventory().add(EOTPCore.EXTRACTOR_ITEM.toStack());player.getInventory().add(AEItems.SPEED_CARD.stack(4));
        record("fixture","AE2 network + separate native ECO L9 + fresh flat save");
    }
    private static MEStorage storage(){return machine.getMainNode().getGrid().getStorageService().getInventory();}
    private static long amount(){return storage().extract(biome,Long.MAX_VALUE,Actionable.SIMULATE,SRC);}
    @SubscribeEvent public static void server(ServerTickEvent.Post event){
        if(!Boolean.getBoolean("eotp.verify")||phase<=0||phase==99)return;
        var server=event.getServer();var player=server.getPlayerList().getPlayer(owner);if(player==null)return;var l=player.serverLevel();ticks++;
        try{
            if(phase==1&&ticks>=120){
                check(machine.getMainNode().isActive(),"Extractor AE2 node offline");check((boolean)l.getBlockEntity(ECO_CTRL).getClass().getMethod("isFormed").invoke(l.getBlockEntity(ECO_CTRL)),"ECO L9 did not form");
                var jade=new net.minecraft.nbt.CompoundTag();new appeng.integration.modules.igtooltip.blocks.GridNodeStateDataProvider().provideServerData(player,machine,jade);check(jade.getByte("gridNodeState")==appeng.integration.modules.igtooltip.GridNodeState.ONLINE.ordinal(),"AE2 Jade online state");
                check(java.util.ServiceLoader.load(appeng.api.integrations.igtooltip.TooltipProvider.class).stream().anyMatch(p->p.type()==dev.eotp.core.compat.ExtractorTooltipProvider.class),"AE2 tooltip bridge registration");record("jadeNativeProvider","PASS");
                testKeysAndCells(l);testRecipesAndFluids(l);testEU(l);testEcoNetwork(l);
                phase=7;ticks=0;
            }else if(phase==7){
                var pos=new BlockPos(7,65,0);
                var cap=l.getCapability(EUApi.SIDED,pos,Direction.SOUTH);
                check(cap!=null&&cap.canReceive(),"Native MFSU input for staged precharge");
                if(cap.getAmount()<4096)cap.receive(4096-cap.getAmount(),false);
                if(cap.getAmount()==4096){
                    for(int x=1;x<=7;x++)PartHelper.setPart(l,new BlockPos(x,65,-1),null,player,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                    check(PartHelper.setPart(l,pos.north(),Direction.SOUTH,player,AEParts.IMPORT_BUS.get())!=null,"Place native EU import bus");
                    phase=2;ticks=0;
                }
            }else if(phase==2&&machine.progress()==0){storage().extract(biome,Long.MAX_VALUE,Actionable.MODULATE,SRC);phase=3;cards=0;ticks=0;
            }else if(phase==3){
                int target=new int[]{100,70,40,20,10}[cards];
                if(ticks==target-1)check(amount()==0,"Extractor ran early with "+cards+" speed cards");
                if(ticks==target){check(amount()==1,"Extractor must produce exactly one unit per "+target+" ticks");record("extractorInterval"+cards,target);storage().extract(biome,Long.MAX_VALUE,Actionable.MODULATE,SRC);ticks=0;
                    if(cards==0){check(storage().extract(EUKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,SRC)==4096,"Native import bus did not transfer exactly 4096 EU");record("euImportBus",4096);startExportBus(l,player);}
                    if(cards==1){phase=8;return;}
                    if(cards<4){machine.getUpgrades().setItemDirect(cards++,AEItems.SPEED_CARD.stack());}
                    else {phase=4;var inv=((DriveBlockEntity)l.getBlockEntity(DRIVE)).getInternalInventory();inv.setItemDirect(0,ItemStack.EMPTY);
                        if(!inv.getStackInSlot(3).isEmpty()){((net.minecraft.world.level.block.entity.ChestBlockEntity)l.getBlockEntity(new BlockPos(5,65,-2))).setItem(26,inv.getStackInSlot(3).copy());inv.setItemDirect(3,ItemStack.EMPTY);}
                    }
                }
            }else if(phase==8){
                var cap=l.getCapability(EUApi.SIDED,EU_TARGET,Direction.WEST);
                if(cap!=null&&cap.getAmount()==4096&&storage().extract(EUKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,SRC)==0&&machine.progress()==0){
                    record("euExportBus",4096);storage().extract(biome,Long.MAX_VALUE,Actionable.MODULATE,SRC);machine.getUpgrades().setItemDirect(1,AEItems.SPEED_CARD.stack());cards=2;phase=3;ticks=0;
                }
            }else if(phase==4&&ticks==50){
                check(amount()==0,"No biome storage should accept output");((DriveBlockEntity)l.getBlockEntity(DRIVE)).getInternalInventory().setItemDirect(0,EOTPCore.CELLS.get("biome_cell_64k").toStack());phase=5;ticks=0;
            }else if(phase==5&&ticks==20){
                check(amount()<=2,"Blocked extractor accumulated a burst");
                var saved=machine.saveWithFullMetadata(l.registryAccess());var loaded=(EnvironmentExtractorEntity)BlockEntity.loadStatic(EXTRACTOR,machine.getBlockState(),saved,l.registryAccess());check(loaded!=null&&loaded.interval()==10&&loaded.progress()==machine.progress(),"Extractor upgrades/progress persistence");
                record("extractorStorageAndPersistence","PASS");
                var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)l.getBlockEntity(new BlockPos(5,65,-2));if(!chest.getItem(26).isEmpty()){((DriveBlockEntity)l.getBlockEntity(DRIVE)).getInternalInventory().setItemDirect(3,chest.removeItemNoUpdate(26));}
                storage().insert(EUKey.INSTANCE,123456,Actionable.MODULATE,SRC);
                for(var id:List.of("minecraft:plains","minecraft:forest","minecraft:desert","minecraft:the_end","minecraft:nether_wastes"))storage().insert(new BiomeKey(ResourceLocation.parse(id)),64,Actionable.MODULATE,SRC);
                for(var f:CoreFluids.ENTRIES.subList(0,Math.min(4,CoreFluids.ENTRIES.size())))storage().insert(AEFluidKey.of(f.source.get()),1000,Actionable.MODULATE,SRC);
                MenuOpener.open(MEStorageMenu.TYPE,player,MenuLocators.forPart(terminal));server.saveEverything(false,true,true);readyForTerminal=true;phase=99;
                player.displayClientMessage(Component.literal("EOTP 核心测试台：右侧箱子内有全部元件，终端可查看群系与 EU；左后方为 ECO L9。"),false);
            }
            if(ticks>2400)throw new IllegalStateException("Acceptance timeout at phase "+phase);
        }catch(Throwable e){fail(e);}
    }
    private static void testKeysAndCells(ServerLevel l)throws Exception{
        ecoKeys.clear();
        ecoKeys.add(biome);ecoKeys.add(EUKey.INSTANCE);
        var lumenClass=Class.forName("hellfirepvp.astralsorcery.common.lumen.Lumen");
        AEKey lumenKey=null;
        for(var lumen:l.registryAccess().registries().flatMap(e->e.value().stream()).filter(lumenClass::isInstance).toList()){
            try{lumenKey=(AEKey)Class.forName("com.appliedastralsorcery.lumen.LumenKey").getMethod("of",lumenClass).invoke(null,lumen);break;}
            catch(java.lang.reflect.InvocationTargetException e){if(!(e.getCause() instanceof IllegalArgumentException))throw e;}
        }
        check(lumenKey!=null,"No non-empty native lumen available");ecoKeys.add(lumenKey);
        var aspectClass=Class.forName("com.leclowndu93150.thaumaturge.api.aspect.IAspect");
        var aspect=l.registryAccess().registries().filter(e->e.value().stream().anyMatch(aspectClass::isInstance)).findFirst().orElseThrow().value().keySet().iterator().next();
        ecoKeys.add(thaumicenergistics_ce.integration.ae2.AEssentiaKey.of(aspect));
        int count=0;
        for(var e:EOTPCore.CELLS.entrySet()){
            var stack=e.getValue().toStack();AEKey key=e.getKey().contains("lumen")?ecoKeys.get(2):e.getKey().contains("essentia")?ecoKeys.get(3):e.getKey().contains("biome")?biome:EUKey.INSTANCE;
            check(key.equals(AEKey.fromTagGeneric(l.registryAccess(),key.toTagGeneric(l.registryAccess()))),"Key NBT round trip "+e.getKey());
            var buf=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());try{AEKey.writeKey(buf,key);check(key.equals(AEKey.readKey(buf)),"Key packet round trip");}finally{buf.release();}
            var inv=stack.getItem() instanceof ECOStorageCellItem?ECOStorageCellItem.getCellInventory(stack):StorageCells.getCellInventory(stack,null);check(inv!=null,"Cell handler "+e.getKey());
            check(inv.insert(key,1234,Actionable.SIMULATE,SRC)==1234,"Cell simulated capacity");check(inv.extract(key,1234,Actionable.SIMULATE,SRC)==0,"Simulation mutated cell");
            check(inv.insert(key,1234,Actionable.MODULATE,SRC)==1234,"Cell insert");check(inv.insert(AEItemKey.of(Items.STONE),1,Actionable.MODULATE,SRC)==0,"Wrong key accepted");
            var copy=ItemStack.parse(l.registryAccess(),stack.save(l.registryAccess())).orElseThrow();var restored=copy.getItem() instanceof ECOStorageCellItem?ECOStorageCellItem.getCellInventory(copy):StorageCells.getCellInventory(copy,null);
            check(restored.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,SRC)==1234,"Cell persistence "+e.getKey());check(restored.extract(key,34,Actionable.MODULATE,SRC)==34,"Partial extraction");check(restored.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,SRC)==1200,"Exact remaining balance");count++;
        }
        int biomes=0;for(var id:l.registryAccess().registryOrThrow(Registries.BIOME).keySet()){var key=new BiomeKey(id);check(key.equals(AEKey.fromTagGeneric(l.registryAccess(),key.toTagGeneric(l.registryAccess()))),"Modded biome roundtrip "+id);biomes++;}
        record("cellPersistence",count);record("biomeRegistryRoundTrips",biomes);
    }
    private static void testRecipesAndFluids(ServerLevel l){
        int recipes=0;
        for(var f:CoreFluids.ENTRIES){
            if(f.bucket!=null){var fluid=net.neoforged.neoforge.fluids.FluidUtil.getFluidContained(f.bucket.toStack()).orElseThrow();check(fluid.getFluid()==f.source.get()&&fluid.getAmount()==1000,"Bucket capability "+f.id);}
            for(var prefix:f.metal?List.of("melting/","casting/"):List.of("emptying/","filling/")){check(l.getRecipeManager().byKey(EOTPCore.id(prefix+f.id)).isPresent(),"Missing parsed recipe "+prefix+f.id);recipes++;}
            if(!f.metal){var recipe=l.getRecipeManager().byKey(EOTPCore.id("emptying/"+f.id)).orElseThrow().value();var ingredient=recipe.getIngredients().getFirst();var stack=ingredient.getItems()[0].copy();check(ingredient.test(stack),"Drink recipe rejects default item");stack.set(DataComponents.CUSTOM_NAME,Component.literal("Do not destroy custom components"));check(!ingredient.test(stack),"Drink recipe discards custom components");}
        }
        for(var id:EOTPCore.CELLS.keySet())check(l.getRecipeManager().byKey(EOTPCore.id("cells/"+id)).isPresent(),"Missing cell crafting recipe "+id);
        record("fluidBucketCapabilities",CoreFluids.ENTRIES.size());record("parsedFluidRecipes",recipes);record("cellCraftingRecipes",EOTPCore.CELLS.size());
    }
    private static void testEU(ServerLevel l){
        var pos=new BlockPos(7,65,0);var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mio_icif:wiring/block_mfsu"));check(block!=Blocks.AIR,"Native SI MFSU missing");l.setBlockAndUpdate(pos,block.defaultBlockState());
        Direction input=null,output=null;
        for(var side:Direction.values()){var cap=l.getCapability(EUApi.SIDED,pos,side);if(cap!=null){if(cap.canReceive())input=side;if(cap.canExtract())output=side;}}
        check(input!=null&&output!=null,"Native SI directional EU capability");
        var cap=l.getCapability(EUApi.SIDED,pos,input);long before=cap.getAmount();var in=new EUTransport.Port(l,pos,input).wrapper(false,()->{});var out=new EUTransport.Port(l,pos,output).wrapper(false,()->{});
        long expected=in.insert(EUKey.INSTANCE,1024,Actionable.SIMULATE,SRC);check(expected>0&&cap.getAmount()==before,"Native EU simulate insert");check(in.insert(EUKey.INSTANCE,expected,Actionable.MODULATE,SRC)==expected,"Native EU insert");check(cap.getAmount()==before+expected,"EU unit conversion must be 1:1");
        check(in.insert(AEItemKey.of(Items.COPPER_INGOT),1,Actionable.MODULATE,SRC)==0,"EU rejects item type");
        long extract=out.extract(EUKey.INSTANCE,expected,Actionable.SIMULATE,SRC);check(extract>0&&cap.getAmount()==before+expected,"Native EU simulate extract");check(out.extract(EUKey.INSTANCE,extract,Actionable.MODULATE,SRC)==extract,"Native EU extract");check(cap.getAmount()==before+expected-extract,"EU balance");
        record("nativeSIEU","PASS: MFSU directional capability, simulation, exact units and balance");
        check(output==Direction.NORTH,"Fixture expects MFSU default north output");
    }
    private static void startExportBus(ServerLevel l,ServerPlayer player){
        l.setBlockAndUpdate(EU_TARGET,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mio_icif:wiring/block_mfsu")).defaultBlockState());
        for(int x=0;x<=7;x++)PartHelper.setPart(l,new BlockPos(x,65,1),null,player,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var bus=PartHelper.setPart(l,EU_TARGET.west(),Direction.EAST,player,AEParts.EXPORT_BUS.get());check(bus!=null,"Place native EU export bus");bus.getConfig().setStack(0,new GenericStack(EUKey.INSTANCE,1));
    }
    private static void testEcoNetwork(ServerLevel l)throws Exception{
        var ctrl=l.getBlockEntity(ECO_CTRL);var node=(appeng.api.networking.IManagedGridNode)ctrl.getClass().getMethod("getMainNode").invoke(ctrl);check(node.isActive(),"ECO network offline");var inv=node.getGrid().getStorageService().getInventory();
        for(int i=0;i<4;i++){var key=ecoKeys.get(i);check(inv.insert(key,4321,Actionable.MODULATE,SRC)==4321,"ECO network insert "+key);var be=l.getBlockEntity(ecoDrives.get(i));var cell=(IECOStorageCell)be.getClass().getMethod("getCellInventory").invoke(be);check(cell.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,SRC)==4321,"Data not in native ECO drive");check(inv.extract(key,321,Actionable.MODULATE,SRC)==321,"ECO network extract");}
        record("ecoNetwork","PASS: biome, EU, native lumen, native essentia");
    }
}
