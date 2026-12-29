package dev.eotp.core.client;
import dev.eotp.core.*;
import dev.eotp.core.storage.*;
import appeng.api.stacks.*;
import appeng.api.client.AEKeyRendering;
import mezz.jei.api.*;
import mezz.jei.api.ingredients.*;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.*;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;
import java.util.*;
@JeiPlugin
public final class CoreJeiPlugin implements IModPlugin {
 public static final IIngredientType<BiomeKey> BIOMES=()->BiomeKey.class;
 @Override public ResourceLocation getPluginUid(){return EOTPCore.id("jei");}
 @Override public void registerIngredients(IModIngredientRegistration registration){
  var mc=Minecraft.getInstance();var connection=mc.getConnection();var provider=connection!=null?connection.registryAccess():mc.getSingleplayerServer()!=null?mc.getSingleplayerServer().registryAccess():null;
  List<BiomeKey> keys=provider==null?List.of():provider.registryOrThrow(Registries.BIOME).keySet().stream().sorted().map(BiomeKey::new).toList();
  registration.register(BIOMES,keys,new Helper(),new Renderer(),BiomeKey.CODEC.codec());
  tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters.register(new Converter());
 }
 @Override public void registerGuiHandlers(IGuiHandlerRegistration registration){registration.addGhostIngredientHandler(CoreMachineScreen.class,new Ghost());}
 public static AEKey resolve(Object ingredient){
  if(ingredient instanceof AEKey key)return key;
  if(ingredient instanceof GenericStack stack)return stack.what();
  if(ingredient instanceof com.leclowndu93150.thaumaturge.api.aspect.AspectInstance aspect)return thaumicenergistics_ce.integration.ae2.AEssentiaKey.of(aspect.aspect());
  var lumen=com.appliedastralsorcery.integration.jei.GhostIngredientResolver.resolveLumen(ingredient);return lumen==null?null:com.appliedastralsorcery.lumen.LumenKey.of(lumen);
 }
 public static final class Ghost implements IGhostIngredientHandler<CoreMachineScreen> {
  @Override public <I> List<Target<I>> getTargetsTyped(CoreMachineScreen screen,ITypedIngredient<I> typed,boolean start){
   var key=resolve(typed.getIngredient());if(!screen.getMenu().host.supportsMark()||key==null||!screen.getMenu().host.acceptsKey(key))return List.of();
   return List.of(new Target<I>(){
    @Override public Rect2i getArea(){return new Rect2i(screen.getGuiLeft()+8,screen.getGuiTop()+25,16,16);}
    @Override public void accept(I ingredient){var selected=resolve(ingredient);if(selected!=null)screen.getMenu().setMark(selected.toTagGeneric(Minecraft.getInstance().level.registryAccess()).toString());}
   });
  }
  @Override public void onComplete(){}
 }
 private static final class Converter implements tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverter<BiomeKey> {
  @Override public IIngredientType<BiomeKey> getIngredientType(){return BIOMES;}
  @Override public BiomeKey getIngredientFromStack(GenericStack stack){return stack.what() instanceof BiomeKey key?key:null;}
  @Override public GenericStack getStackFromIngredient(BiomeKey key){return new GenericStack(key,1);}
 }
 private static final class Helper implements IIngredientHelper<BiomeKey> {
  @Override public IIngredientType<BiomeKey> getIngredientType(){return BIOMES;}
  @Override public String getDisplayName(BiomeKey k){return k.getDisplayName().getString();}
  @Override public String getUniqueId(BiomeKey k,UidContext c){return "eotp_biome:"+k.getId();}
  @Override public ResourceLocation getResourceLocation(BiomeKey k){return k.getId();}
  @Override public BiomeKey copyIngredient(BiomeKey k){return k;}
  @Override public String getErrorInfo(BiomeKey k){return k==null?"null biome":k.getId().toString();}
  @Override public Iterable<Integer> getColors(BiomeKey k){return List.of(CoreClient.biomeColor(k.getId()));}
 }
 private static final class Renderer implements IIngredientRenderer<BiomeKey> {
  @Override public void render(GuiGraphics g,BiomeKey key){AEKeyRendering.drawInGui(Minecraft.getInstance(),g,0,0,key);}
  @Override public List<Component> getTooltip(BiomeKey key,TooltipFlag flag){return List.of(key.getDisplayName());}
 }
}
